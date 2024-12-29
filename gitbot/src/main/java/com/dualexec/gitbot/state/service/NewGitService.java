package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.GitStateRepositories;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.eclipse.jgit.lib.Repository;
import org.eclipse.jgit.storage.file.FileRepositoryBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class NewGitService {

    @Autowired
    public GitStateRepositories gitStateRepositories;

    private static final String REPO_FOLDER_NAME = "my-repo";  // Could be parameterized
    private static final String DEFAULT_BRANCH = "main";

    /**
     * Creates or opens a local git repository in <application-root>/my-repo/.git
     */
    public Repository createOrOpenRepository() throws IOException, GitAPIException {
        Path appRoot = gitStateRepositories.getBaseRepositoryPath();
        Path repoFolder = appRoot.resolve(REPO_FOLDER_NAME);

        // The .git directory
        File gitDir = repoFolder.resolve(".git").toFile();

        if (!gitDir.exists()) {
            // Initialize a brand-new repository
            try (Git git = Git.init()
                    .setDirectory(repoFolder.toFile())
                    .setInitialBranch(DEFAULT_BRANCH)
                    .call()) {
                return git.getRepository();
            }
        } else {
            // Open existing repository
            FileRepositoryBuilder builder = new FileRepositoryBuilder();
            return builder.setGitDir(gitDir)
                    .readEnvironment()
                    .findGitDir()
                    .build();
        }
    }

    /**
     * Commit a file (from a string) to the repository under the given filename.
     */
    public void commitFileFromString(String fileContent, String filename, String commitMsg)
            throws IOException, GitAPIException {

        try (Repository repository = createOrOpenRepository()) {
            // The working directory is one level up from the .git folder
            File workTree = repository.getDirectory().getParentFile();
            Path targetFile = workTree.toPath().resolve(filename);

            // Ensure directories exist
            Files.createDirectories(targetFile.getParent());

            // Write content
            Files.writeString(targetFile, fileContent);

            // Stage and commit
            try (Git git = new Git(repository)) {
                git.add().addFilepattern(filename).call();
                git.commit().setMessage(commitMsg).call();
            }
        }
    }

    /**
     * Commit a file (from an InputStream) to the repository under the given filename.
     */
    public void commitFileFromStream(InputStream inputStream, String filename, String commitMsg)
            throws IOException, GitAPIException {

        try (Repository repository = createOrOpenRepository()) {
            File workTree = repository.getDirectory().getParentFile();
            Path targetFile = workTree.toPath().resolve(filename);

            Files.createDirectories(targetFile.getParent());
            // Copy stream to file
            try (OutputStream out = Files.newOutputStream(targetFile)) {
                byte[] buffer = new byte[8192];
                int length;
                while ((length = inputStream.read(buffer)) != -1) {
                    out.write(buffer, 0, length);
                }
            }

            // Stage and commit
            try (Git git = new Git(repository)) {
                git.add().addFilepattern(filename).call();
                git.commit().setMessage(commitMsg).call();
            }
        }
    }

    /**
     * Read file content from the repository's working directory.
     */
    public String readFile(String filename) throws IOException, GitAPIException {
        try (Repository repository = createOrOpenRepository()) {
            File workTree = repository.getDirectory().getParentFile();
            Path filePath = workTree.toPath().resolve(filename);
            if (Files.exists(filePath)) {
                return Files.readString(filePath);
            } else {
                throw new FileNotFoundException("File does not exist in the repository: " + filename);
            }
        }
    }
}
