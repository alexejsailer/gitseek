package com.dualexec.gitbot.state.api;

import com.dualexec.gitbot.state.api.services.RepositoryRegistryService;
import com.dualexec.gitbot.state.dto.Project;
import com.dualexec.gitbot.state.dto.Repository;
import com.dualexec.gitbot.state.service.GitManagementServiceBean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

/**
 * REST controller exposing endpoints to gather/clone GitHub repos for a project
 * and fetch all local repos with a specified delay between each repository action.
 */
@RestController
@RequestMapping("/git-state/api/v1")
public class GitController {

    private static final Logger LOG = LoggerFactory.getLogger(GitController.class);

    @Autowired
    public RepositoryRegistryService repositoryRegistryService;
    @Autowired
    private GitManagementServiceBean localGitManagementServiceBean;

    @GetMapping("/gather/{userOrOrg}")
    public ResponseEntity<List<Repository>> gatherRepositories(@PathVariable String userOrOrg) {
        Project project = new Project(userOrOrg);
        List<Repository> repos = repositoryRegistryService.gatherGitHubRepositories(project);
        return ResponseEntity.ok(repos);
    }

    /**
     * POST endpoint to gather and clone repos from GitHub for a given project,
     * applying a delay (in milliseconds) between each clone operation.
     *
     * @param projectName  The project name (GitHub user/org)
     * @param delayMs      The delay between clones in milliseconds
     * @throws IOException If file operations fail
     */
    @PostMapping("/gather-and-clone")
    public void gatherAndClone(
            @RequestParam String projectName,
            @RequestParam(defaultValue = "1000") long delayMs
    ) throws IOException {
        LOG.info("Request to gatherAndClone for project: {}, delayMs: {}", projectName, delayMs);

        Project project = new Project();
        project.setName(projectName);

        localGitManagementServiceBean.gatherAndClone(project, delayMs);

        LOG.info("gatherAndClone completed for project: {}", projectName);
    }

    /**
     * POST endpoint to fetch from each locally cloned repository for a given project,
     * applying a delay (in milliseconds) between each fetch operation.
     *
     * @param projectName The project name (GitHub user/org)
     * @param delayMs     The delay between fetches in milliseconds
     * @throws IOException If file operations fail
     */
    @PostMapping("/fetch-all")
    public void fetchAll(
            @RequestParam String projectName,
            @RequestParam(defaultValue = "1000") long delayMs
    ) throws IOException {
        LOG.info("Request to fetchAll for project: {}, delayMs: {}", projectName, delayMs);

        Project project = new Project();
        project.setName(projectName);

        localGitManagementServiceBean.fetchAll(project, delayMs);

        LOG.info("fetchAll completed for project: {}", projectName);
    }

}
