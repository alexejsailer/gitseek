package com.dualexec.gitbot.state.api.services;

import com.dualexec.gitbot.state.dto.Project;
import com.dualexec.gitbot.state.dto.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * Manages local repositories for a given project (i.e. folder) by gathering them
 * from GitHub, cloning, and fetching updates.
 */
public interface GitManagementService {

    /**
     * Gathers GitHub repos for the given project name, ensures each repo is cloned
     * if missing, optionally fetches/updates them, storing them under localRepoRoot/projectName.
     *
     * @param project          The project containing the GitHub user/org name
     * @param delayBetweenMs   The delay in milliseconds between cloning each repository
     *                         (to avoid rate-limiting or courtesy).
     */
    void gatherAndClone(Project project, long delayBetweenMs) throws IOException;

    void cloneRepos(List<Repository> remoteRepos, long delayBetweenMs) throws IOException;

    /**
     * For all already-cloned repositories in localRepoRoot/projectName,
     * runs a git fetch (or pull) with a delay between each fetch.
     *
     * @param project       The project with the GitHub user/org name
     * @param delayBetweenMs The delay in milliseconds between fetches for each repository
     */
    void fetchAll(Project project, long delayBetweenMs) throws IOException;


}