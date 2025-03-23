package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.GitStateRepositories;
import com.dualexec.gitbot.state.api.services.GitManagementService;
import com.dualexec.gitbot.state.api.services.RepositoryService;
import com.dualexec.gitbot.state.dto.Project;
import com.dualexec.gitbot.state.dto.Repository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * A service that uses CommitServiceBean's JGit logic to clone or fetch local repos,
 * and potentially use another service to gather the list of GH repositories.
 */
@Service
public class GitManagementServiceBean implements GitManagementService {

    private static final Logger LOG = LoggerFactory.getLogger(GitManagementServiceBean.class);

    @Autowired
    private CommitServiceBean commitServiceBean;

    @Autowired
    private RepositoryRegistryBean repositoryGatheringService;

    @Autowired
    public RepositoryService repositoryService;

    @Autowired
    public GitStateRepositories gitStateRepositories;

    @Override
    public void gatherAndClone(Project project, long delayBetweenMs) throws IOException {
        LOG.info("Gather & clone for project: {}", project.getName());

        Path projectRootPath = gitStateRepositories.getBaseRepositoryPath().resolve(project.getName());
        try {
            Files.createDirectories(projectRootPath);
        } catch (Exception e) {
            LOG.error("Cannot create directories for project root: {}", projectRootPath, e);
            return;
        }
        // 1) Gather a list of repos from GH for this project
        //    This step depends on how you do it.
        //    Possibly calling repositoryGatheringService.gatherRepos(project).
        List<Repository> remoteRepos = repositoryGatheringService.gatherGitHubRepositories(project);
        cloneRepos(remoteRepos, delayBetweenMs);
    }

    @Override
    public void cloneRepos(List<Repository> remoteRepos, long delayBetweenMs) throws IOException {
        for (int i = 0; i < remoteRepos.size(); i++) {
            Repository repo = remoteRepos.get(i);
            Path projectRootPath = gitStateRepositories.getBaseRepositoryPath().resolve(repo.getProjectName());
            Path repoPath = projectRootPath.resolve(repo.getRepositoryName());
            // Check if directory exists
            if (Files.exists(repoPath)) {
                LOG.info("Repo {} already exists locally at {}", repo.getRepositoryName(), repoPath);
            } else {
                // 2) Clone using logic from your commitServiceBean.cloneRepository(...)
                LOG.info("Cloning missing repo: {} into path: {}", repo.getRepositoryName(), repoPath);
                commitServiceBean.cloneRepository(repo);
            }
            // Sleep if not the last
            if (i < remoteRepos.size() - 1 && delayBetweenMs > 0) {
                try {
                    Thread.sleep(delayBetweenMs);
                } catch (InterruptedException e) {
                    LOG.warn("Interrupted while delaying between clones", e);
                    Thread.currentThread().interrupt();
                }
            }
        }
    }

    /**
     * For each subfolder (repo) in local project folder, run a fetch,
     * applying a delay between each fetch.
     *
     * @param project        The project name
     * @param delayBetweenMs Delay in milliseconds between each fetch
     */
    public void fetchAll(Project project, long delayBetweenMs) throws IOException {
        LOG.info("Fetching all repos for project: {}", project.getName());

        // The local folder for this project
        Path projectRootPath = gitStateRepositories.getBaseRepositoryPath().resolve(project.getName());
        if (!Files.isDirectory(projectRootPath)) {
            LOG.warn("Project folder {} does not exist, skipping fetchAll", projectRootPath);
            return;
        }

        File[] repoFolders = projectRootPath.toFile().listFiles(File::isDirectory);
        if (repoFolders == null || repoFolders.length == 0) {
            LOG.warn("No local repos found in {}, skipping fetchAll", projectRootPath);
            return;
        }

        for (int i = 0; i < repoFolders.length; i++) {
            File repoFolder = repoFolders[i];
            String repoName = repoFolder.getName();
            LOG.info("Fetching local repo: {} at {}", repoName, repoFolder);

            // Now we must build a repositoryId or a Repository object
            // that 'commitServiceBean.fetch()' can use.
            // Based on commitServiceBean's getPath(...) logic,
            // if the project name is e.g. 'myUser' and the repo name is 'testRepo',
            // the repositoryId might be "myUser/testRepo"
            // or we call a method setProject(...) etc.
            //
            // We can create a minimal Repository object:
            Repository r = new Repository();
            r.setRepositoryName(repoName);
            r.setProjectName(project.getName());
            // commitServiceBean.fetch(...) might accept a 'String repositoryId'
            // or a 'Repository' object. If it only accepts a String, do something like:
            String repositoryId = project.getName() + "/" + repoName;
            try {
                commitServiceBean.fetch(repositoryId);
            } catch (Exception ex) {
                LOG.error("Error fetching repo: {}", repoName, ex);
            }

            // Sleep if not last
            if (i < repoFolders.length - 1 && delayBetweenMs > 0) {
                try {
                    Thread.sleep(delayBetweenMs);
                } catch (InterruptedException e) {
                    LOG.warn("Interrupted while delaying between fetches", e);
                    Thread.currentThread().interrupt();
                }
            }
        }
        LOG.info("Done fetchAll for project: {}", project.getName());
    }


}
