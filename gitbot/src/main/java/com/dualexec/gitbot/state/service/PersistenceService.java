package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.state.dto.Commit;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

public interface PersistenceService {

    Map<String, List<Commit>> getCommitsGroupedByDay(String month);

    List<Commit> getAllCommits();

    List<Commit> getCommitsByRepositoryId(String repositoryId);

    @Transactional
    void saveCommit(Commit commit);

    void saveCommits(List<Commit> commits);


}
