package com.dualexec.gitbot.state.scheduler;

import com.dualexec.gitbot.state.api.services.*;
import com.dualexec.gitbot.state.api.services.db.CrateDbService;
import com.dualexec.gitbot.state.api.services.db.PersistenceService;
import com.dualexec.gitbot.state.dto.*;
import com.dualexec.gitbot.state.service.EnhancedStructuredCommitPromptBuilder;
import com.dualexec.gitbot.state.service.LlmService;
import com.dualexec.gitbot.state.service.ProjectLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;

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

    @Autowired
    private CrateDbService crateDbService;


    @Autowired
    private LlmService llmService;


    @Autowired
    private TaskExecutorService taskExecutorService;

    @Scheduled(initialDelay = 1, fixedDelay = 600000)
    public void checkRepositories() {
        List<Future<?>> futures = new ArrayList<>();
        long startTime = System.currentTimeMillis();
        try {
              getCommitsMergeAndLLMThem();
//            updateAllRemoteRepositories();
//            cloneAllRemoteRepositories();
            List<Repository> allRepos = repositoryService.getRepositories();
            logger.info("Found {} repositories to fetch.", allRepos.size());
            for (Repository repository : allRepos) {
                if (remoteRepositoryService.isFetchTimeOlderThan(repository.getProjectName(), repository.getRepositoryName(), TimeRange.LAST_3_HOURS)) {
                    futures.add(taskExecutorService.submitTask(() ->
                    {
                        fetchAndProcessAndStoreCommits(repository);
                        remoteRepositoryService.updateFetchTime(repository.getProjectName(), repository.getRepositoryName());
                    }, repository.getRepositoryName()));
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        } catch (Exception e) {
            logger.error("Exception occurred while fetching repositories: {}", e.getMessage(), e);
        } finally {

            for (Future<?> future : futures) {
                try {
                    future.get(); // blocks until the task is done
                } catch (Exception e) {
                    logger.error("Exception occurred while collection futures: {}", e.getMessage(), e);
                }
            }
            long endTime = System.currentTimeMillis();
            logger.info("Scheduled fetch completed in {} ms", (endTime - startTime));
        }
    }

    private void fetchAndProcessAndStoreCommits(Repository repository) {
        String repositoryId = repository.getRepositoryName();
        long repoFetchStart = System.currentTimeMillis();
        repositoryService.fetch(repositoryId);
        List<Commit> commits = commitService.getCommitsDaysAgo(repositoryId, 7);
        if (commits != null && !commits.isEmpty()) {
            persistenceService.saveCommits(commits);
//                for (Commit commit : commits) {
//                    String prompt = EnhancedStructuredCommitPromptBuilder.buildPrompt(commit);
//                    String reult = llmService.generateText(prompt);
//                    String json = CommitAnalysis.extractJson(reult);
//                    CommitAnalysis commitAnalysis = CommitAnalysis.fromJson(json);
//                    System.out.println(commitAnalysis.getIntention());
//                    System.out.println(commitAnalysis.getCategories());
//                }
        }
        long repoFetchEnd = System.currentTimeMillis();
        logger.info("Fetched repository '{}'. Time spent: {} ms",
                repositoryId, (repoFetchEnd - repoFetchStart));
    }

    private void getCommitsMergeAndLLMThem() {
        List<Commit> commitsForTimeRange = crateDbService.getCommitsForTimeRangeAndProjects(TimeRange.LAST_90_DAYS, List.of("gitbot"));
        if (!commitsForTimeRange.isEmpty())
        {
            Commit merge = CommitMerger.merge(commitsForTimeRange, TimeRange.LAST_7_DAYS);
            String prompt = EnhancedStructuredCommitPromptBuilder.buildPrompt(merge);
            String reult = llmService.generateText(prompt);
            String json = CommitAnalysis.extractJson(reult);
            CommitAnalysis commitAnalysis = CommitAnalysis.fromJson(json);
            System.out.println(commitAnalysis.getIntention());
            System.out.println(commitAnalysis.getCategories());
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
        for (Project project : projects) { // TODO: do not iterate, instead do a matching SQL
            List<Repository> remoteRepositories = remoteRepositoryService.findRemoteRepositoriesByProjectName(project.getName());
            for (Repository remoteRepository : remoteRepositories) {
                if (!remoteRepository.isCloneSuccessful()) {
                    gitManagementService.cloneRepos(List.of(remoteRepository), 10000);
                    remoteRepositoryService.setCloneSuccessful(remoteRepository.getProjectName(), remoteRepository.getRepositoryName(), true);
                    try {
                        Thread.sleep(10000);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }
        }
    }

}
