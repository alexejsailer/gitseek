package com.dualexec.gitbot.state.api.services;

import com.dualexec.gitbot.state.dto.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

public interface RepositoryService {

    void setWatchersFromRemote(Repository repository);

    List<Repository> getRepositories();

    Path getRepositoryPath(String repositoryId) throws IOException;

    Repository getRepository(String repositoryId);

    void deleteRepository(Repository repository) throws IOException;

    void cloneRepository(Repository repository) throws IOException;

    void fetch(String repositoryId);

    void fetchAllRepositories() throws IOException;

    List<String> getAllRepositories() throws IOException;
}
