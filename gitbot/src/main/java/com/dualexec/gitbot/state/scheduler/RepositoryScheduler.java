package com.dualexec.gitbot.state.scheduler;

import com.dualexec.gitbot.state.api.services.*;
import com.dualexec.gitbot.state.api.services.db.PersistenceService;
import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Project;
import com.dualexec.gitbot.state.dto.Repository;
import com.dualexec.gitbot.state.service.ProjectLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.List;

@Component
public class RepositoryScheduler {

    private static final Logger logger = LoggerFactory.getLogger(RepositoryScheduler.class);

    @Autowired
    public RemoteRepositoryService remoteRepositoryService;

    @Autowired
    public RepositoryRegistryService repositoryRegistryService;

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private PersistenceService persistenceService;

    @Autowired
    private CommitService commitService;

    @Autowired
    private GitManagementService gitManagementService;

    /**
     * This method runs once every 60 seconds (60000 milliseconds).
     * It fetches all repositories and can perform any further logic (logging, updates, etc.).
     */
    @Scheduled(initialDelay = 1, fixedDelay = 6000000)
    public void checkRepositories() {
        long startTime = System.currentTimeMillis();
        try {
//            updateAllRemoteRepositories();
//            cloneAllRemoteRepositories();
            List<Repository> allRepos = repositoryService.getRepositories();
            logger.info("Found {} repositories to fetch.", allRepos.size());

            for (Repository repository : allRepos) {
                String repositoryId = repository.getRepositoryName();
                long repoFetchStart = System.currentTimeMillis();
                repositoryService.fetch(repositoryId);

                List<Commit> commits = commitService.getCommits(repositoryId);
                persistenceService.saveCommits(commits);

                long repoFetchEnd = System.currentTimeMillis();

                logger.info("Fetched repository '{}'. Time spent: {} ms",
                        repositoryId, (repoFetchEnd - repoFetchStart));
                try {
                    Thread.sleep(10000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        } catch (Exception e) {
            logger.error("Exception occurred while fetching repositories: {}", e.getMessage(), e);
        } finally {
            long endTime = System.currentTimeMillis();
            logger.info("Scheduled fetch completed in {} ms", (endTime - startTime));
        }
    }

    private void updateAllRemoteRepositories() throws IOException {
        ProjectLoader projectLoader = new ProjectLoader();
        List<Project> projects = projectLoader.loadProjects();
        for (Project project : projects) {
            if (remoteRepositoryService.hasOutdatedRepositories(project.getName(), 60)) {
                List<Repository> repositories = repositoryRegistryService.gatherGitHubRepositories(project);
                remoteRepositoryService.createOrUpdateRemoteRepositories(project.getName(), repositories);
            }
        }
    }


    private void cloneAllRemoteRepositories() throws IOException {
        ProjectLoader projectLoader = new ProjectLoader();
        List<Project> projects = projectLoader.loadProjects();
        for (Project project : projects) {
            List<Repository> remoteRepositories = remoteRepositoryService.findRemoteRepositoriesByProjectName(project.getName());
            for (Repository remoteRepository : remoteRepositories) {
                if (!remoteRepository.isCloneSuccessful()) {
                    gitManagementService.cloneRepos(List.of(remoteRepository), 100000);
                    remoteRepositoryService.setCloneSuccessful(remoteRepository.getProjectName(), remoteRepository.getRepositoryName(), true);
                    try {
                        Thread.sleep(100000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }
    }

}
