package com.dualexec.gitbot.state.service;

import java.io.*;
import java.net.URI;
import java.nio.file.*;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Repository;
import org.apache.commons.io.FileUtils;
import org.eclipse.jgit.api.FetchCommand;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.ListBranchCommand.ListMode;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.api.errors.NoHeadException;
import org.eclipse.jgit.errors.AmbiguousObjectException;
import org.eclipse.jgit.errors.IncorrectObjectTypeException;
import org.eclipse.jgit.errors.MissingObjectException;
import org.eclipse.jgit.errors.RevisionSyntaxException;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.lib.Ref;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevSort;
import org.eclipse.jgit.revwalk.RevTree;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.revwalk.filter.CommitTimeRevFilter;
import org.eclipse.jgit.revwalk.filter.RevFilter;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.eclipse.jgit.treewalk.AbstractTreeIterator;
import org.eclipse.jgit.treewalk.CanonicalTreeParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import com.dualexec.gitbot.GitStateRepositories;
import com.dualexec.gitbot.state.exception.ResourceCreationException;
import com.dualexec.gitbot.state.exception.ResourceNotFoundException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class RepositoryServiceBean implements RepositoryService {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private static final String GIT_REPOSITORY_MARKER = ".git";

    private final RestTemplate simulatedAgentRestTemplate;

    @Autowired
    public RepositoryServiceBean(@Qualifier("simulatedAgentRestTemplate") RestTemplate simulatedAgentRestTemplate) {
        this.simulatedAgentRestTemplate = simulatedAgentRestTemplate;
    }

    @Autowired
    public TokenDifferenceService tokenDifferenceService;

    @Autowired
    public GitStateRepositories gitStateRepositories;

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
    public void setWatchersFromRemote(Repository repository) {
        try {
            URI targetUrl = UriComponentsBuilder.fromUriString(GitHub.GITHUB_API)
                    .path("repos/" + repository.getProject() + "/" + repository.getName())
                    .build().encode().toUri();
            HubRepositoryDTO remoteRep = simulatedAgentRestTemplate.getForObject(targetUrl,
                    HubRepositoryDTO.class);
            repository.setStars(remoteRep.getWatchers());
        } catch (RestClientException e) {
            logger.error("Could not fetch remote repositories for project: {}", repository.getName());
        }
    }


    @Override
    public List<Repository> getRepositories() {
        Path baseRepositoryPath = gitStateRepositories.getBaseRepositoryPath();
        List<Repository> repositories = new ArrayList<>();
        try {
            Files.walkFileTree(baseRepositoryPath, EnumSet.noneOf(FileVisitOption.class), 3,
                    new SimpleFileVisitor<Path>() {

                        @Override
                        public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                            if (Files.isDirectory(dir) && existsGitRepositoryMarker(dir)) {
                                if (dir.getParent() != null) {
                                    Repository repository = new Repository(dir.getParent().getFileName().toString(),
                                            dir.getFileName().toString(), "");
                                    repositories.add(repository);
                                } else {
                                    Repository repository = new Repository(dir.getFileName().toString(), "");
                                    repositories.add(repository);
                                }
                            } else {

                            }
                            return super.postVisitDirectory(dir, exc);
                        }
                    });
        } catch (IOException e) {
            logger.error("Failed to list all repositories.", e);
            throw new ResourceNotFoundException(0L, "repositories not found");
        }
        return repositories;
    }

    @Override
    public Path getRepositoryPath(String repositoryId) throws IOException {
        Path baseRepositoryPath = gitStateRepositories.getBaseRepositoryPath();
        try {
            try (Stream<Path> list = list(baseRepositoryPath)) {
                Optional<Path> findFirst = list.filter(dir -> dir.toFile().isDirectory())
                        .filter(dir -> existsGitRepositoryMarker(dir))
                        .filter(dir -> dir.getFileName().toString().equals(repositoryId)).findFirst();
                if (findFirst.isPresent()) {
                    Path path = findFirst.get();
                    if (Files.exists(path.resolve(GIT_REPOSITORY_MARKER))) {
                        return path;
                    }
                }
            }

            try (Stream<Path> list = list(baseRepositoryPath)) {
                Optional<Path> findFirst = list.filter(dir -> dir.toFile().isDirectory())
                        .filter(dir -> !existsGitRepositoryMarker(dir))
                        .filter(dir -> existsRepositoryId(dir, repositoryId)).findFirst();
                if (findFirst.isPresent()) {
                    Path path = findFirst.get().resolve(repositoryId);
                    if (Files.exists(path.resolve(GIT_REPOSITORY_MARKER))) {
                        return path;
                    }
                }
            }
        } catch (RuntimeException e) {
            if (e.getCause() instanceof IOException) {
                throw (IOException) e.getCause();
            }
            throw e;
        }
        return null;
    }

    private boolean existsRepositoryId(Path dir, String repositoryId) {
        try (Stream<Path> list = list(dir)) {
            return list.filter(f -> f.getFileName().toString().equals(repositoryId)).findFirst().isPresent();
        }
    }

    private boolean existsGitRepositoryMarker(Path dir) {
        try (Stream<Path> list = list(dir)) {
            return list.filter(f -> Files.isDirectory(f))
                    .anyMatch(f -> f.getFileName().toString().equals(GIT_REPOSITORY_MARKER));
        }
    }

    private Stream<Path> list(Path dir) {
        try {
            return Files.list(dir);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Repository getRepository(String id) {
        try {
            if (getRepositoryPath(id) != null) {
                return new Repository(id, "");
            }
            throw new ResourceNotFoundException(0L, "repository not found");
        } catch (IOException e) {
            throw new ResourceNotFoundException(0L, "repository not found");
        }
    }

    @Override
    public List<Commit> getCommits(String repositoryId) {
        logger.info("Loading commits for: {}", repositoryId);
        return getCommitsDaysAgo(repositoryId, null);
    }

    @Override
    public List<Commit> getCommitsDaysAgo(String repositoryId, Integer daysAgo) {
        RevFilter between = null;
        if (daysAgo != null) {
            long DAY_IN_MS = 1000 * 60 * 60 * 24;
            Date daysAgoDate = new Date(System.currentTimeMillis() - (daysAgo * DAY_IN_MS));
            Date since = daysAgoDate;
            Date until = new Date();
            between = CommitTimeRevFilter.between(since, until);
        }
        List<Commit> commits = getCommits(repositoryId, between, true);
        return commits;
    }

    private List<Commit> getCommits(String repositoryId, RevFilter between, boolean fetch) {
        Map<String, Commit> commits = new HashMap<String, Commit>();
        Path repositoryPath = null;
        try {
            repositoryPath = getRepositoryPath(repositoryId);
            if (repositoryPath != null) {
                repositoryPath = repositoryPath.resolve(GIT_REPOSITORY_MARKER);
            }
        } catch (IOException e) {
            logger.error("Failed to read repository folder.", e);
            throw new ResourceNotFoundException(0L, "Failed to read repository folder.");
        }
        FileRepositoryBuilder builder = new FileRepositoryBuilder();
        try (org.eclipse.jgit.lib.Repository repository = builder.setGitDir(repositoryPath.toFile()).readEnvironment()
                .findGitDir().build()) {
            try (Git git = new Git(repository)) {
                try {
                    if (fetch) {
                        FetchCommand fetchCommand = git.fetch();
                        fetchCommand.call();
                    }
                } catch (Exception e) {
                    // do nothing
                }
                List<Ref> branches = git.branchList().setListMode(ListMode.ALL).call();
                String master = "master";
                for (Ref branch : branches) {
                    if (branch.getName().contains(master)) {
                        extractCommit(between, commits, repository, git, branch, repositoryId);
                    }
                }
                for (Ref branch : branches) {
                    if (!branch.getName().contains(master)) {
                        extractCommit(between, commits, repository, git, branch, repositoryId);
                    }
                }
            } catch (RevisionSyntaxException | GitAPIException e) {
                logger.error("Failed to list all commits.", e);
                throw new ResourceNotFoundException(0L, "failed to load commit");
            }
        } catch (IOException e) {
            logger.error("Failed to list all commits.", e);
            throw new ResourceNotFoundException(0L, "failed to load commit");
        }
        Collection<Commit> values = commits.values();
        return new ArrayList<Commit>(values);
    }


    private void extractCommit(RevFilter between, Map<String, Commit> commits,
                               org.eclipse.jgit.lib.Repository repository, Git git, Ref branch, String repositoryId) throws AmbiguousObjectException,
            IncorrectObjectTypeException, IOException, GitAPIException, NoHeadException, MissingObjectException {
        String branchName = branch.getName();
        ObjectId head = repository.resolve(branchName);
        Iterable<RevCommit> logs = null;
        if (between != null) {
            logs = git.log().add(head).setRevFilter(between).call();
        } else {
            logs = git.log().add(head).setRevFilter(RevFilter.NO_MERGES).call();
        }
        for (RevCommit rev : logs) {
            String hash = rev.getName();
            if (commits.get(hash) == null) {
                int parentCount = rev.getParentCount();
                if (parentCount > 1) {
                    continue;
                }
                Date date = new Date(rev.getCommitTime() * 1000l);
                DateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
                format.setTimeZone(TimeZone.getTimeZone("Etc/UTC"));
                String formatted = format.format(date);
                String message = rev.getFullMessage();
                Commit commit = new Commit(rev.getCommitTime() * 1000l, formatted, hash, rev.getAuthorIdent().getName(),
                        message, branchName);
                commit.setProjectName(repositoryId);
                commit.setMessageTokenList(tokenDifferenceService.extractTokensUnique(message).stream()
                        .filter(e -> !e.matches("\\d+")).filter(e -> e.length() > 4).collect(Collectors.toList()));
                populateWithDiffs(commit, repository, git, hash + "^", hash);
                commits.put(hash, commit);
            }
        }
    }

    public static AbstractTreeIterator prepareTreeParser(org.eclipse.jgit.lib.Repository repository, String objectId)
            throws IOException {
        try (RevWalk walk = new RevWalk(repository)) {
            ObjectId resolve = repository.resolve(objectId);
            if (resolve == null) {
                return null;
            }
            RevCommit commit = walk.parseCommit(resolve);
            RevTree tree = walk.parseTree(commit.getTree().getId());
            CanonicalTreeParser treeParser = new CanonicalTreeParser();
            try (ObjectReader reader = repository.newObjectReader()) {
                treeParser.reset(reader, tree.getId());
            }
            walk.dispose();
            return treeParser;
        }
    }

    private void populateWithDiffs(Commit commit, org.eclipse.jgit.lib.Repository repository, Git git, String oldCommit,
                                   String newCommit) throws GitAPIException, IOException {
        tokenDifferenceService.extractTokensFromDiffEntries(commit, repository, oldCommit, newCommit);
    }

    @Override
    public Commit getCommit(String repositoryId, String commitId) {
        Optional<Commit> findFirst = getCommits(repositoryId).stream().filter(a -> a.getHash().equals(commitId))
                .findFirst();
        try {
            return findFirst.get();
        } catch (NoSuchElementException e) {
            logger.error("Could not find commitId in repository.", e);
            throw new ResourceNotFoundException(0L, "failed to load commit");
        }
    }

    @Override
    public void deleteRepository(Repository repository) throws IOException {
        Path repositoryPath = null;
        Path baseRepositoryPath = gitStateRepositories.getBaseRepositoryPath();
        if (repository.getProject() != null && !repository.getProject().isEmpty()) {
            repositoryPath = baseRepositoryPath.resolve(repository.getProject()).resolve(repository.getName());
        } else {
            repositoryPath = baseRepositoryPath.resolve(repository.getName());
        }
        if (Files.exists(repositoryPath)) {
            FileUtils.deleteDirectory(repositoryPath.toFile());
            logger.info("Repository deleted: {}, path: {}", repository.getUrl(), repositoryPath.toFile());
        }
    }


    @Override
    public void cloneRepository(Repository repository) throws IOException {
        try {
            Path repositoryPath = null;
            Path baseRepositoryPath = gitStateRepositories.getBaseRepositoryPath();
            if (repository.getProject() != null && !repository.getProject().isEmpty()) {
                repositoryPath = baseRepositoryPath.resolve(repository.getProject()).resolve(repository.getName());
            } else {
                repositoryPath = baseRepositoryPath.resolve(repository.getName());
            }
            if (Files.exists(repositoryPath)) {
                logger.info("Repository exist already: {}, path: {}", repository.getUrl(), repositoryPath.toFile());
                return;
            }
            Files.createDirectories(repositoryPath);
            Git call = null;
            try {
                logger.info("Cloning repository: {}, path: {}", repository.getUrl(), repositoryPath.toFile());
                call = Git.cloneRepository().setURI(repository.getUrl()).setDirectory(repositoryPath.toFile()).call();
            } catch (GitAPIException e) {
                logger.error("Could not find commitId in repository.", e);
                throw new ResourceCreationException(0L, "failed to clone repository");
            } finally {
                if (call != null) {
                    call.close();
                }
            }
        } catch (Exception e) {
            deleteRepository(repository);
        }
    }

    @Override
    public List<Commit> getCommitsFromTo(String repositoryId, long since, long until, boolean fetch) {
        RevFilter between = null;
        between = CommitTimeRevFilter.between(since, until);
        List<Commit> commits = getCommits(repositoryId, between, fetch);
        return commits;
    }

    @Override
    public Commit getInitialCommit(String repositoryId) {
        Path repositoryPath = null;
        try {
            repositoryPath = getRepositoryPath(repositoryId);
            if (repositoryPath != null) {
                repositoryPath = repositoryPath.resolve(GIT_REPOSITORY_MARKER);
            }
        } catch (IOException e) {
            logger.error("Failed to read repository folder.", e);
            throw new ResourceNotFoundException(0L, "Failed to read repository folder.");
        }
        FileRepositoryBuilder builder = new FileRepositoryBuilder();
        try (org.eclipse.jgit.lib.Repository repository = builder.setGitDir(repositoryPath.toFile()).readEnvironment()
                .findGitDir().build()) {
            try (Git git = new Git(repository)) {
                try {
                    FetchCommand fetch = git.fetch();
                    fetch.call();
                } catch (Exception e) {
                    // do nothing
                    logger.error("Could not fetch repository " + repositoryId);
                }
                List<Ref> branches = git.branchList().setListMode(ListMode.ALL).call();
                RevCommit current = null;
                RevCommit oldest = null;
                String branchName = "";
                for (Ref branch : branches) {
                    if (branch.getName().contains("master")) {
                        ObjectId commitId = repository.resolve(branch.getName());
                        try (RevWalk rw = new RevWalk(repository)) {
                            RevCommit root = rw.parseCommit(commitId);
                            rw.sort(RevSort.REVERSE);
                            rw.markStart(root);
                            current = rw.next();
                            if (oldest == null) {
                                oldest = current;
                            }
                            if (oldest != null && current.getCommitTime() <= oldest.getCommitTime()) {
                                oldest = current;
                                branchName = branch.getName();
                            }
                        } catch (IOException e) {
                            logger.error("Failed to gather oldest.", e);
                        }
                    }
                }
                Date date = new Date(oldest.getCommitTime() * 1000l);
                DateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
                format.setTimeZone(TimeZone.getTimeZone("Etc/UTC"));
                String formatted = format.format(date);
                String message = oldest.getFullMessage();
                Commit commit = new Commit(oldest.getCommitTime() * 1000l, formatted, oldest.getName(),
                        oldest.getAuthorIdent().getName(), message, branchName);
                return commit;
            } catch (RevisionSyntaxException | GitAPIException e) {
                logger.error("Failed to list all commits.", e);
                throw new ResourceNotFoundException(0L, "failed to load commit");
            }
        } catch (IOException e) {
            logger.error("Failed to list all commits.", e);
            throw new ResourceNotFoundException(0L, "failed to load commit");
        }
    }

    @Override
    public void fetch(String repositoryId) {
        Path repositoryPath = null;
        try {
            repositoryPath = getRepositoryPath(repositoryId);
            if (repositoryPath != null) {
                repositoryPath = repositoryPath.resolve(GIT_REPOSITORY_MARKER);
            }
        } catch (IOException e) {
            logger.error("Failed to read repository folder.", e);
            throw new ResourceNotFoundException(0L, "Failed to read repository folder.");
        }
        FileRepositoryBuilder builder = new FileRepositoryBuilder();
        try (org.eclipse.jgit.lib.Repository repository = builder.setGitDir(repositoryPath.toFile()).readEnvironment()
                .findGitDir().build()) {
            try (Git git = new Git(repository)) {
                try {
                    FetchCommand fetch = git.fetch();
                    fetch.call();
                } catch (Exception e) {
                    // do nothing
                    logger.error("Could not fetch repository " + repositoryId);
                }
            } catch (RevisionSyntaxException e) {
                logger.error("Failed to list all commits.", e);
                throw new ResourceNotFoundException(0L, "failed to load commit");
            }
        } catch (IOException e) {
            logger.error("Failed to list all commits.", e);
            throw new ResourceNotFoundException(0L, "failed to load commit");
        }
    }

    @Override
    public Commit getLatestCommit(String repositoryId) {
        Path repositoryPath = null;
        try {
            repositoryPath = getRepositoryPath(repositoryId);
            if (repositoryPath != null) {
                repositoryPath = repositoryPath.resolve(GIT_REPOSITORY_MARKER);
            }
        } catch (IOException e) {
            logger.error("Failed to read repository folder.", e);
            throw new ResourceNotFoundException(0L, "Failed to read repository folder.");
        }
        FileRepositoryBuilder builder = new FileRepositoryBuilder();
        try (org.eclipse.jgit.lib.Repository repository = builder.setGitDir(repositoryPath.toFile()).readEnvironment()
                .findGitDir().build()) {
            try (Git git = new Git(repository)) {
                try {
                    FetchCommand fetch = git.fetch();
                    fetch.call();
                } catch (Exception e) {
                    // do nothing
                    logger.error("Could not fetch repository " + repositoryId);
                }
                List<Ref> branches = git.branchList().setListMode(ListMode.ALL).call();
                RevCommit current = null;
                RevCommit latest = null;
                String branchName = "";
                for (Ref branch : branches) {
                    ObjectId commitId = repository.resolve(branch.getName());
                    try (RevWalk rw = new RevWalk(repository)) {
                        current = rw.parseCommit(commitId);
                        if (latest == null) {
                            latest = current;
                        }
                        if (latest != null && current.getCommitTime() >= latest.getCommitTime()) {
                            latest = current;
                            branchName = branch.getName();
                        }
                    } catch (IOException e) {
                        logger.error("Failed to gather oldest.", e);
                    }
                }
                Date date = new Date(latest.getCommitTime() * 1000l);
                DateFormat format = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
                format.setTimeZone(TimeZone.getTimeZone("Etc/UTC"));
                String formatted = format.format(date);
                String message = latest.getFullMessage();
                Commit commit = new Commit(latest.getCommitTime() * 1000l, formatted, latest.getName(),
                        latest.getAuthorIdent().getName(), message, branchName);
                return commit;
            } catch (RevisionSyntaxException | GitAPIException e) {
                logger.error("Failed to list all commits.", e);
                throw new ResourceNotFoundException(0L, "failed to load commit");
            }
        } catch (IOException e) {
            logger.error("Failed to list all commits.", e);
            throw new ResourceNotFoundException(0L, "failed to load commit");
        }
    }

}
