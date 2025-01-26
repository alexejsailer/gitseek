package com.dualexec.gitbot.state.api;

import com.dualexec.gitbot.state.api.services.db.CommitRepository;
import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.CommitMapper;
import com.dualexec.gitbot.state.api.services.db.PersistenceService;
import com.dualexec.gitbot.state.api.services.CommitService;
import com.dualexec.gitbot.state.dto.CommitMapperImpl;
import com.dualexec.gitbot.state.dto.CommitSlim;
import com.dualexec.gitbot.state.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/git-state/api/v1/db/repositories/{repositoryId}/")
public class DatabaseController {

    Logger logger = LoggerFactory.getLogger(DatabaseController.class);

    @Autowired
    private PersistenceService persistenceService;

    @Autowired
    private CommitService commitService;

    @Autowired
    private CommitRepository commitRepository;    @Autowired

    private final CommitMapper commitMapper = new CommitMapperImpl();


    // Existing endpoint to get all CommitSlims
    @GetMapping("/commits-slim")
    public ResponseEntity<List<CommitSlim>> getAllCommitsSlim(@PathVariable String repositoryId) {
        List<CommitSlim> slimCommits = fetchCommitSlims(repositoryId);
        return ResponseEntity.ok(slimCommits);
    }

    @GetMapping("/commits-slim/diff-added-words")
    public ResponseEntity<List<String>> getUniqueDiffTopicWords(@PathVariable String repositoryId) {
        List<CommitSlim> slimCommits = fetchCommitSlims(repositoryId);

        List<String> uniqueDiffTopicWords = slimCommits.stream()
                .map(CommitSlim::getDiffAddedList) // Ensure this is the correct field
                .filter(Objects::nonNull)
                .flatMap(List::stream)
                .map(String::toLowerCase) // Optional: Normalize case
                .distinct()               // Remove duplicates
                .collect(Collectors.toList());

        return ResponseEntity.ok(uniqueDiffTopicWords);
    }


    // New endpoint to get frequency analysis of diffAddedList words as a list of strings
    @GetMapping("/commits-slim/diff-added-words-frequency")
    public ResponseEntity<List<String>> getDiffAddedWordsFrequency(@PathVariable String repositoryId) {
        logger.info("Fetching diff added words frequency for repository ID: {}", repositoryId);

        try {
            List<CommitSlim> slimCommits = fetchCommitSlims(repositoryId);

            if (slimCommits.isEmpty()) {
                logger.warn("No commits found for repository ID: {}", repositoryId);
                return ResponseEntity.status(HttpStatus.NO_CONTENT)
                        .body(Collections.emptyList());
            }

            // Extract words from diffAddedList, normalize case, and count frequencies
            Map<String, Long> wordFrequencyMap = slimCommits.stream()
                    .map(CommitSlim::getDiffAddedList)          // Extract diffAddedList
                    .filter(Objects::nonNull)                   // Filter out null lists
                    .flatMap(List::stream)                      // Flatten to Stream<String>
                    .map(String::toLowerCase)                    // Normalize to lowercase (optional)
                    .collect(Collectors.groupingBy(Function.identity(), Collectors.counting())); // Count frequencies

            if (wordFrequencyMap.isEmpty()) {
                logger.warn("No words found in diffAddedList for repository ID: {}", repositoryId);
                return ResponseEntity.status(HttpStatus.NO_CONTENT)
                        .body(Collections.emptyList());
            }

            // Convert the map to a list of "word count" strings, sorted by frequency descending
            List<String> wordFrequencies = wordFrequencyMap.entrySet().stream()
                    .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                    .map(entry -> entry.getKey() + " " + entry.getValue())
                    .collect(Collectors.toList());

            return ResponseEntity.ok(wordFrequencies);
        } catch (ResourceNotFoundException ex) {
            logger.error("Repository ID not found: {}", repositoryId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Collections.emptyList());
        } catch (Exception e) {
            logger.error("Error fetching diff added words frequency for repository ID: {}", repositoryId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Collections.emptyList());
        }
    }

    // Private method to fetch and map commits to CommitSlims
    private List<CommitSlim> fetchCommitSlims(String repositoryId) {
        // Adjust the method to utilize repositoryId if necessary
        Map<String, List<Commit>> allCommits = persistenceService.getCommitsGroupedByDay( "2019-11-01");
        if (allCommits == null || allCommits.isEmpty()) {
            throw new ResourceNotFoundException(1L, "No commits found for repository ID: " + repositoryId);
        }

        List<Commit> flattenedCommits = allCommits.values().stream()
                .flatMap(List::stream) // Flatten nested lists
                .collect(Collectors.toList());

        return flattenedCommits.stream()
                .map(commitMapper::commitToCommitSlim) // Map to CommitSlim
                .collect(Collectors.toList());
    }

    @GetMapping("/commits/save")
    public ResponseEntity<?> saveCommitsToDB(@PathVariable String repositoryId) {
        try {
            // Fetch commits from the repository
            List<Commit> commits = commitService.getCommits(repositoryId);
            persistenceService.saveCommits(commits);

            return ResponseEntity.status(HttpStatus.CREATED).body("Commits saved successfully.");
        } catch (Exception e) {
            logger.error("Error saving commits to DB for repository: {}", repositoryId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Collections.singletonMap("error", "Error: " + e.getMessage()));
        }
    }

    @GetMapping("/commits")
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

    @GetMapping("/commits/grouped")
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


    @RequestMapping(value = "/commits/executeCommitToDB", method = RequestMethod.GET)
    public ResponseEntity<?> executeCommitToDB(@PathVariable String repositoryId) {
        try {
            // Fetch commits from the repository
            List<Commit> commits = commitService.getCommits(repositoryId);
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
