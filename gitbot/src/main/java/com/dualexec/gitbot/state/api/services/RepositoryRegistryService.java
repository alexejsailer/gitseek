package com.dualexec.gitbot.state.api.services;

import com.dualexec.gitbot.state.dto.Project;
import com.dualexec.gitbot.state.dto.Repository;

import java.util.List;

public interface RepositoryRegistryService {


    List<Repository> gatherGitHubRepositories(Project project);

    void registerRepositories(Project project);

    // e.g.,
    boolean removeRepository(String projectId, String repositoryName);
}
