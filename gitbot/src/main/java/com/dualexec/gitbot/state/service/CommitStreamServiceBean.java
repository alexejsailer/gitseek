package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.GitStateRepositories;
import com.dualexec.gitbot.state.api.services.CommitStreamService;
import com.dualexec.gitbot.state.api.services.RepositoryService;
import com.dualexec.gitbot.state.api.services.TokenDifferenceService;
import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.exception.ResourceNotFoundException;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

@Service
public class CommitStreamServiceBean implements CommitStreamService {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    @Autowired
    public TokenDifferenceService tokenDifferenceService;

    @Autowired
    public GitStateRepositories gitStateRepositories;

    @Autowired
    public RepositoryService repositoryService;

    /**
     * Streams only the commit IDs (SHA-1) of a given repository.
     * This approach uses RevWalk directly to minimize overhead.
     *
     * @param repositoryId The ID of the repository
     * @return A Stream of commit SHA-1 strings
     */
    @Override
    public Stream<String> streamCommitIds(String repositoryId) {
        Path repositoryPath;
        try {
            // Reuse existing method to find the .git folder path
            repositoryPath = repositoryService.getRepositoryPath(repositoryId);
            if (repositoryPath != null) {
                repositoryPath = repositoryPath.resolve(RepositoryServiceBean.GIT_REPOSITORY_MARKER);
            } else {
                throw new ResourceNotFoundException(0L, "Repository not found");
            }
        } catch (IOException e) {
            logger.error("Failed to read repository folder for streaming commit IDs.", e);
            throw new ResourceNotFoundException(0L, "Failed to read repository folder.");
        }

        // Build a JGit repository
        FileRepositoryBuilder builder = new FileRepositoryBuilder();
        org.eclipse.jgit.lib.Repository jgitRepository;
        try {
            jgitRepository = builder
                    .setGitDir(repositoryPath.toFile())
                    .readEnvironment()
                    .findGitDir()
                    .build();
        } catch (IOException e) {
            logger.error("Error building JGit repository for: {}", repositoryId, e);
            throw new ResourceNotFoundException(0L, "Failed to load repository.");
        }

        // Return a stream of commit IDs
        try {
            return streamCommitIds(jgitRepository)
                    // Close both the stream AND the JGit repository when done
                    .onClose(() -> {
                        try {
                            jgitRepository.close();
                        } catch (Exception ex) {
                            logger.warn("Failed to close JGit repository: {}", repositoryId, ex);
                        }
                    });
        } catch (IOException e) {
            logger.error("Error streaming commit IDs for repository: {}", repositoryId, e);
            jgitRepository.close();
            throw new ResourceNotFoundException(0L, "Failed to load commit IDs.");
        }
    }

    /**
     * Internal helper to build a minimal commit ID stream from a JGit repository
     */
    private Stream<String> streamCommitIds(org.eclipse.jgit.lib.Repository jgitRepository) throws IOException {
        RevWalk revWalk = new RevWalk(jgitRepository);

        // Resolve HEAD (or another branch ref)
        ObjectId head = jgitRepository.resolve("HEAD");
        if (head == null) {
            revWalk.close();
            return Stream.empty();
        }

        revWalk.markStart(revWalk.parseCommit(head));

        Spliterator<RevCommit> spliterator =
                Spliterators.spliteratorUnknownSize(revWalk.iterator(), Spliterator.ORDERED);

        return StreamSupport.stream(spliterator, false)
                .map(RevCommit::getName)  // or .map(c -> c.getId().abbreviate(7).name())
                .onClose(revWalk::close);
    }

    @Override
    public Stream<Commit> streamCommits(String repositoryId) {
        Path repositoryPath;
        try {
            repositoryPath = repositoryService.getRepositoryPath(repositoryId);
            if (repositoryPath != null) {
                repositoryPath = repositoryPath.resolve(RepositoryServiceBean.GIT_REPOSITORY_MARKER);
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
        commit.setIsoFormattedDateTime(isoFormattedDateTime);

        // Populate commit fields
        String hash = rev.getName();
        String message = rev.getFullMessage();

        commit.setTime(commitTimeMillis);
        commit.setFormatedTime(formattedTime);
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

