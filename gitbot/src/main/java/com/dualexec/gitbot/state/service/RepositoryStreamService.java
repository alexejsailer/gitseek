package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public interface RepositoryStreamService {

    List<Repository> getRepositories();

    Path getRepositoryPath(String repositoryId) throws IOException;

    Repository getRepository(String id);

    Stream<Commit> streamCommits(String repositoryId);

}
