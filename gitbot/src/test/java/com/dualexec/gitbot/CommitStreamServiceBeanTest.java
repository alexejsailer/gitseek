package com.dualexec.gitbot;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.dualexec.gitbot.state.api.services.CommitStreamService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;


@SpringBootTest
@ActiveProfiles("dev-test")
class CommitStreamServiceBeanTest {

    @Autowired
    private CommitStreamService commitStreamService;

    @Test
    void testStreamCommitIds() {
        // Assuming there's a repository folder in /Users/alexejsailer/Developer
        // named "my-repo" (or adjust to match an actual repo on your machine).
        String repositoryId = "gitbot";

        // The service returns a Stream<String> of commit IDs (SHA-1).
        try (Stream<String> commitIdStream = commitStreamService.streamCommitIds(repositoryId)) {
            // Collect the IDs into a List for easier assertions
            List<String> commitIds = commitIdStream.collect(Collectors.toList());

            // Perform assertions: adapt the checks to your expectations
            assertThat(commitIds).isNotNull();
            assertThat(commitIds.size()).isGreaterThan(0); // e.g., we expect at least one commit

            // Optionally, inspect the first few commits
            commitIds.stream()
                    .limit(5)
                    .forEach(commitId -> System.out.println("Found commit ID: " + commitId));
        }
    }
}
