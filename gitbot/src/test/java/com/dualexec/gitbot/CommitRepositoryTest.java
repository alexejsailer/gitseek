package com.dualexec.gitbot;

import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.api.services.db.CommitRepository;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class CommitRepositoryTest {

    @Autowired
    private CommitRepository commitRepository;

    @Test
    @Order(1)
    public void testCreateCommit() {
        Commit commit = new Commit();
        commit.setHash("abc123");
        commit.setTime(1625257623000L);
        commit.setFormatedTime("2021-07-02T14:00:23Z");
        commit.setAuthor("author1");
        commit.setMessage("Initial commit");
        commit.setBranch("main");
        commit.setFilesTouched(5);
        commit.setMessageTokenList(Arrays.asList("Initial", "commit"));
        commit.setDiffAddedList(Arrays.asList("added line 1"));

        commitRepository.save(commit);

        Optional<Commit> savedCommit = commitRepository.findById("abc123");
        assertTrue(savedCommit.isPresent());
        assertEquals("Initial commit", savedCommit.get().getMessage());
    }

    @Test
    @Order(2)
    public void testReadCommit() {
        Optional<Commit> commit = commitRepository.findById("abc123");
        assertTrue(commit.isPresent());
        assertEquals("author1", commit.get().getAuthor());
    }

    @Test
    @Order(3)
    public void testUpdateCommit() {
        Optional<Commit> commit = commitRepository.findById("abc123");
        assertTrue(commit.isPresent());

        Commit updatedCommit = commit.get();
        updatedCommit.setMessage("Updated commit message");
        commitRepository.save(updatedCommit);

        Optional<Commit> savedCommit = commitRepository.findById("abc123");
        assertTrue(savedCommit.isPresent());
        assertEquals("Updated commit message", savedCommit.get().getMessage());
    }

    @Test
    @Order(4)
    public void testDeleteCommit() {
        commitRepository.deleteById("abc123");
        Optional<Commit> commit = commitRepository.findById("abc123");
        assertTrue(commit.isEmpty());
    }
}