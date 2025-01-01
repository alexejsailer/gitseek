package com.dualexec.gitbot.state.api;

import com.dualexec.gitbot.CommitStreamClient;
import com.dualexec.gitbot.state.api.services.CommitService;
import com.dualexec.gitbot.state.api.services.CommitStreamService;
import com.dualexec.gitbot.state.api.services.RepositoryService;
import com.dualexec.gitbot.state.api.services.db.CrateDbService;
import com.dualexec.gitbot.state.api.services.db.PersistenceService;
import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.TimeRange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/git-state/api/v1")
public class AggregateController {

    Logger logger = LoggerFactory.getLogger(AggregateController.class);

    @Autowired
    public RepositoryService repositoryService;

    @Autowired
    private CommitService commitService;

    @Autowired
    private CommitStreamService commitStreamService;

    @Autowired
    private PersistenceService persistenceService;

    @Autowired
    private CommitStreamClient client;

    @Autowired
    private CrateDbService crateDbService;

    @GetMapping("/commits/time-range")
    public ResponseEntity<?> getCommitsForTimeRange(@RequestParam("timeRange") String timeRangeStr) {
        try {
            // Convert the string to the enum (case-sensitive)
            TimeRange timeRange = TimeRange.valueOf(timeRangeStr.toUpperCase());

            // Fetch commits from the service
            List<Commit> commits = crateDbService.getCommitsForTimeRange(timeRange);

            return ResponseEntity.ok(commits);
        } catch (IllegalArgumentException e) {
            // Thrown if timeRangeStr doesn't match any enum constant
            logger.error("Invalid timeRange parameter: {}", timeRangeStr);
            return ResponseEntity.badRequest().body("Invalid timeRange parameter.");
        } catch (Exception e) {
            logger.error("Error fetching commits for timeRange {}: {}", timeRangeStr, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("An error occurred while fetching commits.");
        }
    }

}

