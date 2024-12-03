package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.jpa.CommitRepository;
import com.dualexec.gitbot.state.jpa.CrateDbService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class PersistenceServiceBean implements PersistenceService {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    @Autowired
    private CommitRepository commitRepository;

    @Autowired
    private CrateDbService crateDbService;

    @Override
    public Map<String, List<Commit>> getCommitsGroupedByDay(String month) {
        return crateDbService.getCommitsGroupedByDay(month);
    }

    @Override
    public List<Commit> getAllCommits() {
        return crateDbService.getAllCommits();
    }


    @Override
    public List<Commit> getCommitsByRepositoryId(String repositoryId) {
        if (repositoryId == null || repositoryId.isEmpty()) {
            throw new IllegalArgumentException("Repository ID cannot be null or empty");
        }

        List<Commit> commits = commitRepository.findByProjectName(repositoryId);
        if (commits.isEmpty()) {
            logger.warn("No commits found for repository ID: {}", repositoryId);
        }
        return commits;
    }


    @Override
    public void saveCommit(Commit commit) {
        if (commit == null || commit.getHash() == null) {
            throw new IllegalArgumentException("Commit or Commit hash cannot be null");
        }

        try {
            commitRepository.save(commit);
            logger.info("Commit saved successfully: {}", commit.getHash());
        } catch (Exception e) {
            logger.error("Error saving commit to the database: {}", commit.getHash(), e);
            throw new PersistenceException("Failed to save commit", e);
        }
    }

    @Override
    public void saveCommits(List<Commit> commits) {
        if (commits == null || commits.isEmpty()) {
            throw new IllegalArgumentException("Commits list cannot be null or empty");
        }

        try {
            commitRepository.saveAll(commits);
            logger.info("Commits saved successfully: {}", commits.size());
        } catch (Exception e) {
            logger.error("Error saving commits to the database", e);
            throw new PersistenceException("Failed to save commits", e);
        }
    }
}
