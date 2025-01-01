package com.dualexec.gitbot.state.api;

import com.dualexec.gitbot.state.api.dto.FileRequest;
import com.dualexec.gitbot.state.service.NewGitService;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/git-state/api/v1")
public class NewGitController {

    @Autowired
    private NewGitService newGitService;

    /**
     * (Optional) Endpoint to explicitly initialize/open the repository.
     * In practice, NewGitService automatically creates/opens the repo
     * when calling commit or read methods. But you can expose this for testing.
     */
    @PostMapping("/init")
    public ResponseEntity<String> initRepo() {
        try {
            newGitService.createOrOpenRepository();
            return ResponseEntity.ok("Repository created or opened successfully!");
        } catch (IOException | GitAPIException e) {
            return ResponseEntity.badRequest().body("Error initializing repository: " + e.getMessage());
        }
    }

    /**
     * Commit a file using a string as the file content.
     * Example request:
     *
     * POST /api/git/commitString
     * {
     *   "filename": "docs/readme.md",
     *   "fileContent": "# Welcome\nSome content here...",
     *   "commitMsg": "Add readme"
     * }
     */
    @PostMapping("/commitString")
    public ResponseEntity<String> commitFileFromString(@RequestBody FileRequest fileRequest) {
        try {
            newGitService.commitFileFromString(
                    fileRequest.getFileContent(),
                    fileRequest.getFilename(),
                    fileRequest.getCommitMsg()
            );
            return ResponseEntity.ok("File committed successfully!");
        } catch (IOException | GitAPIException e) {
            return ResponseEntity.badRequest().body("Error committing file: " + e.getMessage());
        }
    }

    /**
     * Commit a file using an InputStream (the content might be Base64-encoded or
     * just a raw string you convert on the client side).
     * The example below receives a simple text in the request, but you could
     * adapt this to handle multipart files, etc.
     *
     * Example request:
     * POST /api/git/commitStream
     * {
     *   "filename": "docs/tutorial.txt",
     *   "fileContent": "Hello from an input stream...",
     *   "commitMsg": "Add tutorial"
     * }
     */
    @PostMapping("/commitStream")
    public ResponseEntity<String> commitFileFromStream(@RequestBody FileRequest fileRequest) {
        try {
            // Convert the fileContent (String) into an InputStream
            byte[] data = fileRequest.getFileContent().getBytes(StandardCharsets.UTF_8);
            ByteArrayInputStream inputStream = new ByteArrayInputStream(data);

            newGitService.commitFileFromStream(
                    inputStream,
                    fileRequest.getFilename(),
                    fileRequest.getCommitMsg()
            );

            return ResponseEntity.ok("File committed successfully (from stream)!");
        } catch (IOException | GitAPIException e) {
            return ResponseEntity.badRequest().body("Error committing file: " + e.getMessage());
        }
    }

    /**
     * Read (retrieve) the contents of a file from the repository working directory.
     * Example usage:
     * GET /api/git/file?filename=docs/readme.md
     */
    @GetMapping("/file")
    public ResponseEntity<String> readFile(@RequestParam("filename") String filename) {
        try {
            String content = newGitService.readFile(filename);
            return ResponseEntity.ok(content);
        } catch (IOException | GitAPIException e) {
            return ResponseEntity.badRequest().body("Error reading file: " + e.getMessage());
        }
    }
}
