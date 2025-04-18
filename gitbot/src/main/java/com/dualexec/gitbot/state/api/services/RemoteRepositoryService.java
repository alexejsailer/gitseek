package com.dualexec.gitbot.state.api.services;

import com.dualexec.gitbot.state.dto.Repository;
import com.dualexec.gitbot.state.dto.TimeRange;

import java.util.List;

/**
 * Service interface for managing remote repository information.
 * <p>
 * This service is responsible for:
 * - Creating or updating repository records fetched from remote sources (e.g., GitHub).
 * - Retrieving repository records associated with a specific project.
 */
public interface RemoteRepositoryService {

    void updateFetchTime(String projectName, String repositoryName);

    boolean isFetchTimeOlderThan(String projectName, String repositoryName, TimeRange range);

    /**
     * Checks if there are repositories for the given project whose updated_at field is either null or older than
     * the current time minus the specified number of hours.
     *
     * @param projectName the name of the project
     * @param hours       the threshold in hours
     * @return true if there is at least one outdated record, false otherwise
     */
    boolean hasOutdatedRepositories(String projectName, int hours);

    /**
     * Creates new repository records or updates existing ones for a given project
     * using the provided list of remote repository metadata.
     *
     * @param projectName        The name of the project for which the repositories belong.
     * @param remoteRepositories A list of repository objects fetched from a remote source.
     * @return A list of repository objects that have been created or updated.
     */
    List<Repository> createOrUpdateRemoteRepositories(String projectName, List<Repository> remoteRepositories);

    /**
     * Retrieves a list of remote repository records for the specified project.
     *
     * @param projectName The name of the project to retrieve repositories for.
     * @return A list of repository objects associated with the project.
     */
    List<Repository> findRemoteRepositoriesByProjectName(String projectName);


    List<Repository> findRemoteRepositoriesByName(String repositoryName);

    void setCloneSuccessful(String projectName, String repositoryName, boolean cloneSuccessful);

}

