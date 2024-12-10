package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public interface RepositoryService {

    void setWatchersFromRemote(Repository repository);

    List<Repository> getRepositories();

    Path getRepositoryPath(String repositoryId) throws IOException;

    Repository getRepository(String repositoryId);

    List<Commit> getCommits(String repositoryId);

    Commit getCommit(String repositoryId, String commitId);

    void deleteRepository(Repository repository) throws IOException;

    void cloneRepository(Repository repository) throws IOException;

    List<Commit> getCommitsDaysAgo(String repositoryId, Integer daysAgo);

    List<Commit> getCommitsFromTo(String repositoryId, long since, long until, boolean fetch);

    Commit getInitialCommit(String repositoryId);

    Commit getLatestCommit(String repositoryId);

    void fetch(String repositoryId);

}
