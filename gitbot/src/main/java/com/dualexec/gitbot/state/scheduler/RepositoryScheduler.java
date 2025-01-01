package com.dualexec.gitbot.state.scheduler;

import com.dualexec.gitbot.state.api.services.CommitService;
import com.dualexec.gitbot.state.api.services.RepositoryService;
import com.dualexec.gitbot.state.api.services.db.PersistenceService;
import com.dualexec.gitbot.state.dto.Commit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RepositoryScheduler {

    private static final Logger logger = LoggerFactory.getLogger(RepositoryScheduler.class);

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private PersistenceService persistenceService;

    @Autowired
    private CommitService commitService;

    /**
     * This method runs once every 60 seconds (60000 milliseconds).
     * It fetches all repositories and can perform any further logic (logging, updates, etc.).
     */
//    @Scheduled(initialDelay = 60000, fixedDelay = 60000)
    public void checkRepositories() {
        long startTime = System.currentTimeMillis();
        try {
            List<String> allRepos = repositoryService.getAllRepositories();
            logger.info("Found {} repositories to fetch.", allRepos.size());

            for (String repositoryId : allRepos) {
                long repoFetchStart = System.currentTimeMillis();
                repositoryService.fetch(repositoryId);

                List<Commit> commits = commitService.getCommits(repositoryId);
                persistenceService.saveCommits(commits);

                long repoFetchEnd = System.currentTimeMillis();

                logger.info("Fetched repository '{}'. Time spent: {} ms",
                        repositoryId, (repoFetchEnd - repoFetchStart));
            }
        } catch (Exception e) {
            logger.error("Exception occurred while fetching repositories: {}", e.getMessage(), e);
        } finally {
            long endTime = System.currentTimeMillis();
            logger.info("Scheduled fetch completed in {} ms", (endTime - startTime));
        }
    }
}
