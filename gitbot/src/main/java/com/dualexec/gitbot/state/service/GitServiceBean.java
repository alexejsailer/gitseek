package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.state.api.services.CommitService;
import com.dualexec.gitbot.state.api.services.GitService;
import com.dualexec.gitbot.state.api.services.RepositoryService;
import com.dualexec.gitbot.state.api.services.TokenDifferenceService;
import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.MyCustomAnalyzer;
import com.dualexec.gitbot.state.exception.ResourceNotFoundException;
import org.apache.lucene.analysis.TokenStream;
import org.apache.lucene.analysis.tokenattributes.CharTermAttribute;
import org.apache.lucene.util.IOUtils;
import org.eclipse.jgit.api.FetchCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.ListBranchCommand;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.diff.RawTextComparator;
import org.eclipse.jgit.errors.AmbiguousObjectException;
import org.eclipse.jgit.errors.CorruptObjectException;
import org.eclipse.jgit.errors.IncorrectObjectTypeException;
import org.eclipse.jgit.errors.MissingObjectException;
import org.eclipse.jgit.lib.Constants;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.revwalk.filter.CommitTimeRevFilter;
import org.eclipse.jgit.revwalk.filter.RevFilter;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

@Service
public class GitServiceBean implements GitService {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private static final String GIT_REPOSITORY_MARKER = ".git";
    private static final String LINE_ENDING = "\n";
    private static final char LINE_ADDED_CHAR_PREFIX = '+';
    private static final String LINE_ADDED_PREFIX = "+";
    private static final char LINE_REMOVED_CHAR_PREFIX = '-';
    private static final String LINE_REMOVED_PREFIX = "-";

    @Autowired
    public RepositoryService repositoryService;

    @Autowired
    public TokenDifferenceService tokenDifferenceService;

    @Autowired
    public CommitService commitService;

    @FunctionalInterface
    public interface ThrowingConsumer<T, E extends Exception> {
        void accept(T t) throws E;
    }

    static <T> Consumer<T> throwingConsumerWrapper(ThrowingConsumer<T, Exception> throwingConsumer) {
        return i -> {
            try {
                throwingConsumer.accept(i);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        };
    }


    @Override
    public Stream<Commit> getCommitsDaysAgo(String repositoryId, Integer daysAgo, boolean fetch, String branch) throws IOException {
        RevFilter between = null;
        if (daysAgo != null) {
            long DAY_IN_MS = 1000 * 60 * 60 * 24;
            Date since = new Date(System.currentTimeMillis() - (daysAgo * DAY_IN_MS));
            Date until = new Date();
            between = CommitTimeRevFilter.between(since, until);
        }
        return getCommits(repositoryId, between, fetch, branch);
    }


    private Stream<Commit> getCommits(String repositoryId, RevFilter between, boolean fetch, String branch) throws IOException {
        Path repositoryGitFolder = getRepositoryGitFolder(repositoryId);
        if (repositoryGitFolder == null) {
            return new ArrayList<Commit>().stream();
        }
        FileRepositoryBuilder builder = new FileRepositoryBuilder();
        Repository repository = builder.setGitDir(repositoryGitFolder.toFile()).readEnvironment().findGitDir().build();
        Git git = new Git(repository);
        fetchIfNecessary(fetch, git);
        try {
            List<Ref> branches = git.branchList().setListMode(ListBranchCommand.ListMode.ALL).call();
            for (Ref branchRef : branches) {
                if (branchRef.getName().contains(branch)) {
                    Stream<Commit> commitsStream = getCommits(git, repository, between, branchRef);
                    commitsStream.onClose(() -> {
                        repository.close();
                        git.close();
                    });
                    return commitsStream;
                }
            }
        } catch (GitAPIException e) {
            throw new IOException(e);
        }
        // if not match
        repository.close();
        git.close();
        return new ArrayList<Commit>().stream();
    }

    private Stream<Commit> getCommits(Git git, Repository repository, RevFilter between, Ref branch) throws IOException, GitAPIException {
        Iterable<RevCommit> logs = getLogs(git, repository, between, branch);
        Spliterator<RevCommit> spliterator = logs.spliterator();
        return StreamSupport.stream(spliterator, false).map(revCommit -> getCommit(repository, revCommit, branch.getName()));
    }

    private Commit getCommit(Repository repository, RevCommit revCommit, String branchName) {
        String hash = revCommit.getName();
        String previousHash = hash + "^";
        RevCommit previousRevCommit = null;
        try (RevWalk walk = new RevWalk(repository)) {
            ObjectId resolve = repository.resolve(previousHash);
            if (resolve != null) {
                previousRevCommit = walk.parseCommit(resolve);
            }
        } catch (IncorrectObjectTypeException e) {
            e.printStackTrace();
        } catch (AmbiguousObjectException e) {
            e.printStackTrace();
        } catch (MissingObjectException e) {
            e.printStackTrace();
        } catch (IOException e) {
            e.printStackTrace();
        }
        Date date = new Date(revCommit.getCommitTime() * 1000l);
        DateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        format.setTimeZone(TimeZone.getTimeZone("Etc/UTC"));
        String formatted = format.format(date);
        String message = revCommit.getFullMessage();
        Commit commit = new Commit(revCommit.getCommitTime() * 1000l,
                formatted, hash, revCommit.getAuthorIdent().getName(), message, branchName);
        try {
            extendWithDiffs(repository, revCommit, previousRevCommit, commit);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return commit;
    }


    private Iterable<RevCommit> getLogs(Git git, Repository repository, RevFilter between, Ref branch) throws IOException, GitAPIException {
        String branchName = branch.getName();
        ObjectId head = repository.resolve(branchName);
        Iterable<RevCommit> logs = null;
        if (between != null) {
            logs = git.log().add(head).setRevFilter(between).setRevFilter(RevFilter.NO_MERGES).call();
        } else {
            logs = git.log().add(head).setRevFilter(RevFilter.NO_MERGES).call();
        }
        return logs;
    }

    private void fetchIfNecessary(boolean fetch, Git git) {
        try {
            if (fetch) {
                FetchCommand fetchCommand = git.fetch();
                fetchCommand.call();
            }
        } catch (Exception e) {
            // do nothing
        }
    }

    private Path getRepositoryGitFolder(String repositoryId) {
        Path repositoryPath = null;
        try {
            repositoryPath = repositoryService.getRepositoryPath(repositoryId);
            if (repositoryPath != null) {
                repositoryPath = repositoryPath.resolve(GIT_REPOSITORY_MARKER);
            }
        } catch (IOException e) {
            logger.error("Failed to read repository folder.", e);
            throw new ResourceNotFoundException(0L, "Failed to read repository folder.");
        }
        return repositoryPath;
    }


    private void extendWithDiffs(Repository repository, RevCommit current, RevCommit previous, Commit commit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (DiffFormatter diffFormatter = new DiffFormatter(out)) {
            diffFormatter.setRepository(repository);
            diffFormatter.setDiffComparator(RawTextComparator.DEFAULT);
            diffFormatter.setDetectRenames(true);
            List<DiffEntry> diffs = diffFormatter.scan(previous, current);
            Map<String, List<String>> removedLines = new HashMap<>();
            Map<String, List<String>> addedLines = new HashMap<>();
            Set<String> diffTopicSet = new HashSet<>();
            Set<String> fileNames = new HashSet<>();
            commit.setFilesTouched(diffs.size());
            for (DiffEntry diff : diffs) {
                String newPath = diff.getNewPath();
                String oldPath = diff.getOldPath();
                switch (diff.getChangeType()) {
                    case ADD:
                        fileNames.add(newPath);
                        commit.setFilesAdded(commit.getFilesAdded() == null ? 1 : commit.getFilesAdded() + 1);
                        try {
                            if (!newPath.equals("/dev/null")) {
                                List<String> newPathTokens = extractTokens(repository, newPath, current);
                                diffTopicSet.addAll(newPathTokens);
                            }
                        } catch (MissingObjectException e) {
                        } catch (MalformedInputException e) {
                        }
                        break;
                    case MODIFY:
                        fileNames.add(newPath);
                        commit.setFilesModified(commit.getFilesModified() == null ? 1 : commit.getFilesModified() + 1);
                        List<String> newPathTokensModify = null;
                        try {
                            if (!newPath.equals("/dev/null")) {
                                newPathTokensModify = extractTokens(repository, newPath, current);
                                diffTopicSet.addAll(newPathTokensModify);
                            }
                        } catch (MissingObjectException e) {
                        } catch (MalformedInputException e) {
                        }
                        break;
                    case DELETE:
                        fileNames.add(oldPath);
                        commit.setFilesDeleted(commit.getFilesDeleted() == null ? 1 : commit.getFilesDeleted() + 1);
                        break;
                    case RENAME:
                        fileNames.add(newPath);
                        commit.setFilesRenamed(commit.getFilesRenamed() == null ? 1 : commit.getFilesRenamed() + 1);
                        break;
                    case COPY:
                        fileNames.add(newPath);
                        commit.setFilesCopied(commit.getFilesCopied() == null ? 1 : commit.getFilesCopied() + 1);
                        break;
                }

                if (isMainLanguageFile(diff)) {
                    commit.setMainLanguageFilesTouched(
                            commit.getMainLanguageFilesTouched() == null ? 1 : commit.getMainLanguageFilesTouched() + 1);
                }

                if (diff.getChangeType() != DiffEntry.ChangeType.RENAME && diff.getChangeType() != DiffEntry.ChangeType.COPY) {
                    diffFormatter.format(diffFormatter.toFileHeader(diff));
                    Iterator<String> lines = Arrays.stream(out.toString().split(LINE_ENDING)).iterator();
                    List<String> linesRemoved = new ArrayList<>();
                    List<String> linesAdded = new ArrayList<>();
                    while (lines.hasNext()) {
                        String currentLine = lines.next();
                        try {
                            if (currentLine.startsWith(LINE_REMOVED_PREFIX)
                                    && currentLine.charAt(1) != LINE_REMOVED_CHAR_PREFIX) {
                                linesRemoved.add(currentLine.substring(1).trim());
                            }
                            if (currentLine.startsWith(LINE_ADDED_PREFIX)
                                    && currentLine.charAt(1) != LINE_ADDED_CHAR_PREFIX) {
                                linesAdded.add(currentLine.substring(1).trim());
                            }
                        } catch (StringIndexOutOfBoundsException e) {
                        }
                    }
                    removedLines.put(diff.getNewPath(), linesRemoved);
                    addedLines.put(diff.getNewPath(), linesAdded);
                }
                out.reset();
            }
            Set<String> diffAddedSet = new HashSet<>();
            Set<String> diffRemovedSet = new HashSet<>();
            Set<String> addedImportSet = new HashSet<>();
            removedLines.entrySet().removeIf(file -> file.getValue().isEmpty());
            removedLines.entrySet().stream().forEach(k -> {
                try {
                    diffRemovedSet.addAll(extractTokens(k.getValue()));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });

            addedLines.entrySet().removeIf(file -> file.getValue().isEmpty());
            addedLines.entrySet().stream().forEach(k -> {
                try {
                    if (isFromMainLanguageType(k.getKey())) {
                        List<String> value = k.getValue();
                        List<String> anImport = value.stream().filter(v -> v.contains("import")).collect(Collectors.toList());
                        List<String> tokens = extractTokens(anImport);
                        addedImportSet.addAll(tokens);
                    }
                    diffAddedSet.addAll(extractTokens(k.getValue()));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            });
            commit.setDiffAddedImportList(new ArrayList<>(addedImportSet));
            commit.setFileNamesList(new ArrayList<>(fileNames));
            commit.setDiffTopicList(diffTopicSet.stream().filter(e -> !e.matches("\\d+")).filter(e -> e.length() > 4)
                    .limit(1000).collect(Collectors.toList()));
            commit.setDiffAddedList(diffAddedSet.stream().filter(e -> !e.matches("\\d+")).filter(e -> e.length() > 4)
                    .limit(1000).collect(Collectors.toList()));
            commit.setDiffRemovedList(diffRemovedSet.stream().filter(e -> !e.matches("\\d+")).filter(e -> e.length() > 4)
                    .limit(1000).collect(Collectors.toList()));
        }
    }

    private boolean isMainLanguageFile(DiffEntry diff) {
        String newPath = diff.getNewPath();
        String oldPath = diff.getOldPath();
        return isFromMainLanguageType(newPath) || isFromMainLanguageType(oldPath);
    }

    private boolean isFromMainLanguageType(String name) {
        return name.endsWith("java")
                || name.endsWith("cs")
                || name.endsWith("py")
                || name.endsWith("h")
                || name.endsWith("ipynb")
                || name.endsWith("hpp");
    }


    public List<String> extractTokens(Repository repository, String path, RevCommit previousRefCommit)
            throws MissingObjectException, IncorrectObjectTypeException, CorruptObjectException, IOException {
        List<String> newPathTokens = null;
        if (path != null && !path.isEmpty()) {
            TreeWalk treeWalk = TreeWalk.forPath(repository, path, previousRefCommit.getTree());
            try (InputStream inputStream = repository.open(treeWalk.getObjectId(0), Constants.OBJ_BLOB).openStream()) {
                newPathTokens = extractTokens(inputStream);
            } finally {
                treeWalk.close();
            }
        }
        return newPathTokens;
    }


    public List<String> getDifference(InputStream current, InputStream previous) throws IOException {
        List<String> tokensFromCurrent = extractTokens(current);
        List<String> tokensFromPrevious = extractTokens(previous);
        tokensFromCurrent.removeAll(tokensFromPrevious);
        return tokensFromCurrent;
    }

    public List<String> extractTokens(List<String> sentenceList) throws IOException {
        String sentence = sentenceList.stream().map(Object::toString).collect(Collectors.joining(" "));
        return extractTokens(sentence);
    }

    public List<String> extractTokens(String sentence) throws IOException {
        List<String> result = new ArrayList<String>();
        try (MyCustomAnalyzer myCustomAnalyzer = new MyCustomAnalyzer()) {
            TokenStream tokenStream = myCustomAnalyzer.tokenStream("", IOUtils.getDecodingReader(
                    new ByteArrayInputStream(sentence.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8));
            CharTermAttribute attr = tokenStream.addAttribute(CharTermAttribute.class);
            tokenStream.reset();
            while (tokenStream.incrementToken()) {
                result.add(attr.toString());
            }
        }
        return result;
    }

    public Set<String> extractTokensUnique(String sentence) throws IOException {
        Set<String> result = new HashSet<String>();
        try (MyCustomAnalyzer myCustomAnalyzer = new MyCustomAnalyzer()) {
            TokenStream tokenStream = myCustomAnalyzer.tokenStream("", IOUtils.getDecodingReader(
                    new ByteArrayInputStream(sentence.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8));
            CharTermAttribute attr = tokenStream.addAttribute(CharTermAttribute.class);
            tokenStream.reset();
            while (tokenStream.incrementToken()) {
                result.add(attr.toString());
            }
        }
        return result;
    }


    public List<String> extractTokens(InputStream current) throws IOException {
        List<String> result = new ArrayList<String>();
        try (MyCustomAnalyzer myCustomAnalyzer = new MyCustomAnalyzer()) {
            TokenStream tokenStream = myCustomAnalyzer.tokenStream("",
                    IOUtils.getDecodingReader(current, StandardCharsets.UTF_8));
            CharTermAttribute attr = tokenStream.addAttribute(CharTermAttribute.class);
            tokenStream.reset();
            while (tokenStream.incrementToken()) {
                result.add(attr.toString());
            }
        }
        return result;
    }


}
