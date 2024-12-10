package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.GitStateRepositories;
import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Repository;
import com.dualexec.gitbot.state.exception.ResourceNotFoundException;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

@Service
public class RepositoryStreamServiceBean implements RepositoryStreamService {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    private static final String GIT_REPOSITORY_MARKER = ".git";

    @Autowired
    public TokenDifferenceService tokenDifferenceService;

    @Autowired
    public GitStateRepositories gitStateRepositories;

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
    public Stream<Commit> streamCommits(String repositoryId) {
        Path repositoryPath;
        try {
            repositoryPath = getRepositoryPath(repositoryId);
            if (repositoryPath != null) {
                repositoryPath = repositoryPath.resolve(GIT_REPOSITORY_MARKER);
            }
        } catch (IOException e) {
            logger.error("Failed to read repository folder for streaming.", e);
            throw new ResourceNotFoundException(0L, "Failed to read repository folder.");
        }

        FileRepositoryBuilder builder = new FileRepositoryBuilder();
        try {
            org.eclipse.jgit.lib.Repository repository = builder.setGitDir(repositoryPath.toFile())
                    .readEnvironment()
                    .findGitDir()
                    .build();

            Git git = new Git(repository);

            Iterable<RevCommit> log = git.log().all().call();
            return StreamSupport.stream(log.spliterator(), false)
                    .map(revCommit -> {
                        Commit commit = new Commit();
                        try {
                            extractCommit(revCommit, commit, repository, git, "master", repositoryId);
                        } catch (IOException | GitAPIException e) {
                            logger.error("Failed to extract commit details for commit: {}", revCommit.getName(), e);
                            throw new RuntimeException("Failed to process commit: " + revCommit.getName(), e);
                        }
                        return commit;
                    })
                    .onClose(() -> {
                        git.close();
                        repository.close();
                    });

        } catch (IOException | GitAPIException e) {
            logger.error("Error streaming commits for repository: {}", repositoryId, e);
            throw new ResourceNotFoundException(0L, "Failed to load commits.");
        }
    }


    private void extractCommit(
            RevCommit rev,
            Commit commit,
            org.eclipse.jgit.lib.Repository repository,
            Git git,
            String branchName,
            String repositoryId) throws IOException, GitAPIException {

        // Set commit time and formatted time
        long commitTimeMillis = rev.getCommitTime() * 1000L; // Convert seconds to milliseconds
        Date commitDate = new Date(commitTimeMillis);

        DateFormat formattedTimeFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        formattedTimeFormat.setTimeZone(TimeZone.getTimeZone("Etc/UTC"));
        String formattedTime = formattedTimeFormat.format(commitDate);

        DateFormat isoFormat = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");
        isoFormat.setTimeZone(TimeZone.getTimeZone("Etc/UTC"));
        String isoFormattedDateTime = isoFormat.format(commitDate);

        // Populate commit fields
        String hash = rev.getName();
        String message = rev.getFullMessage();

        commit.setTime(commitTimeMillis);
        commit.setFormatedTime(formattedTime);
        commit.setIsoFormattedDateTime(isoFormattedDateTime);
        commit.setHash(hash);
        commit.setAuthor(rev.getAuthorIdent().getName());
        commit.setMessage(message);
        commit.setBranch(branchName);
        commit.setProjectName(repositoryId);

        // Extract message tokens
        List<String> messageTokens = tokenDifferenceService.extractTokensUnique(message).stream()
                .filter(e -> !e.matches("\\d+")) // Exclude numeric tokens
                .filter(e -> e.length() > 4) // Exclude short tokens
                .collect(Collectors.toList());
        commit.setMessageTokenList(messageTokens);

        // Populate with diffs
        populateWithDiffs(commit, repository, git, hash + "^", hash);
    }


    private void populateWithDiffs(Commit commit, org.eclipse.jgit.lib.Repository repository, Git git, String oldCommit,
                                   String newCommit) throws GitAPIException, IOException {
        tokenDifferenceService.extractTokensFromDiffEntries(commit, repository, oldCommit, newCommit);
    }


}

