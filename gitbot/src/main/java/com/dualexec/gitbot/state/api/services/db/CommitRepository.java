package com.dualexec.gitbot.state.api.services.db;

import com.dualexec.gitbot.state.dto.Commit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommitRepository extends JpaRepository<Commit, String> {

    // Find commits by exact project name
    List<Commit> findByProjectName(String projectName);

    // If you want a case-insensitive search
    List<Commit> findByProjectNameIgnoreCase(String projectName);

    // If you want to find commits where the project name contains a substring
    List<Commit> findByProjectNameContaining(String partialName);

    // For case-insensitive containing
    List<Commit> findByProjectNameContainingIgnoreCase(String partialName);
}


