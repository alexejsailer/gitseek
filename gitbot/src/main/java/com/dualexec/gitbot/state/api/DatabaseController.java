package com.dualexec.gitbot.state.api;

import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.service.PersistenceService;
import com.dualexec.gitbot.state.service.RepositoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/git-state/api/v1/db")
public class DatabaseController {

    Logger logger = LoggerFactory.getLogger(DatabaseController.class);

    @Autowired
    private PersistenceService persistenceService;

    @Autowired
    private RepositoryService repositoryService;

    @GetMapping("/repositories/{repositoryId}/commits/save")
    public ResponseEntity<?> saveCommitsToDB(@PathVariable String repositoryId) {
        try {
            // Fetch commits from the repository
            List<Commit> commits = repositoryService.getCommits(repositoryId);
            persistenceService.saveCommits(commits);

            return ResponseEntity.status(HttpStatus.CREATED).body("Commits saved successfully.");
        } catch (Exception e) {
            logger.error("Error saving commits to DB for repository: {}", repositoryId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Collections.singletonMap("error", "Error: " + e.getMessage()));
        }
    }

    @GetMapping("/repositories/{repositoryId}/commits")
    public ResponseEntity<?> getCommitsFromDB(@PathVariable String repositoryId) {
        try {
            // Query the persisted commits
            List<Commit> result = persistenceService.getCommitsByRepositoryId(repositoryId);
            if (result.isEmpty()) {
                logger.warn("No commits found in the database for repository: {}", repositoryId);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No commits found for repository: " + repositoryId);
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            logger.error("Error fetching commits from DB for repository: {}", repositoryId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Collections.singletonMap("error", "Error: " + e.getMessage()));
        }
    }

    @GetMapping("/repositories/{repositoryId}/commits/grouped")
    public ResponseEntity<?> getCommitsGroupedByDay(@PathVariable String repositoryId,
                                                    @RequestParam(value = "fromDate", required = false) String fromDate) {
        try {
            Map<String, List<Commit>> allCommits = persistenceService.getCommitsGroupedByDay(fromDate);
            List<List<Commit>> listOfLists = new ArrayList<>(allCommits.values());

            return ResponseEntity.ok(listOfLists);
        } catch (Exception e) {
            logger.error("Error fetching grouped commits for repository: {}", repositoryId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Collections.singletonMap("error", "Error: " + e.getMessage()));
        }
    }


    @RequestMapping(value = "/repositories/{repositoryId}/commits/executeCommitToDB", method = RequestMethod.GET)
    public ResponseEntity<?> executeCommitToDB(@PathVariable String repositoryId) {
        try {
            // Fetch commits from the repository
            List<Commit> commits = repositoryService.getCommits(repositoryId);
            persistenceService.saveCommits(commits);

            // Query the persisted commits
            List<Commit> result = persistenceService.getCommitsByRepositoryId(repositoryId);
            if (result.isEmpty()) {
                logger.warn("No commits found in the database for repository: {}", repositoryId);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("No commits found for repository: " + repositoryId);
            }


            Map<String, List<Commit>> allCommits = persistenceService.getCommitsGroupedByDay("2019-11-01");
            List<List<Commit>> listOfLists = new ArrayList<>(allCommits.values());


            // Return the persisted commits
            return ResponseEntity.ok(listOfLists);
        } catch (Exception e) {
            logger.error("Error during commit execution to DB for repository: {}", repositoryId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Collections.singletonMap("error", "Error: " + e.getMessage()));
        }
    }

}
