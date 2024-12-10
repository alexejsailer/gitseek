package com.dualexec.gitbot.state.api;

import com.dualexec.gitbot.CommitStreamClient;
import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Repository;
import com.dualexec.gitbot.state.service.PersistenceService;
import com.dualexec.gitbot.state.service.RepositoryService;
import com.dualexec.gitbot.state.service.RepositoryStreamService;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.server.mvc.WebMvcLinkBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RestController
@RequestMapping("/git-state/api/v2")
public class RepositoryStreamController {

    Logger logger = LoggerFactory.getLogger(RepositoryStreamController.class);

    @Autowired
    private RepositoryService repositoryService;
    @Autowired
    private RepositoryStreamService repositoryStreamService;
    @Autowired
    private PersistenceService persistenceService;


    @Autowired
    private CommitStreamClient client;



    @RequestMapping(value = "/restream/{repositoryId:.+}", method = RequestMethod.GET)
    public @ResponseBody List<Commit> getC(@PathVariable String repositoryId) {
        Flux<Commit> commitFlux = client.consumeCommitStream(repositoryId);
        commitFlux.subscribe(commit -> {
            System.out.println("Commit Hash: " + commit.getHash());
            System.out.println("Author: " + commit.getAuthor());
        });
        List<Commit> block = commitFlux.collectList().block();
        return block;
    }


    @RequestMapping(value = "/repositories", method = RequestMethod.GET)
    public @ResponseBody List<Repository> getRepositories() {
        List<Repository> repositories = repositoryService.getRepositories();
        repositories.stream().forEach(a -> {
            a.add(WebMvcLinkBuilder
                    .linkTo(WebMvcLinkBuilder.methodOn(RepositoryStreamController.class).getRepository(a.getName()))
                    .withSelfRel());
        });
        return repositories;
    }

    @RequestMapping(value = "/repositories", method = RequestMethod.POST)
    public ResponseEntity<String> addRepository(@RequestBody Repository repository) {
        logger.info(" name: {}, project: {}, url: {}, ", repository.getName(), repository.getProject(),
                repository.getUrl());
        try {
            repositoryService.cloneRepository(repository);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.EXPECTATION_FAILED).contentType(MediaType.TEXT_PLAIN)
                    .body("Could not create repository directory.");
        }
        return ResponseEntity.status(HttpStatus.CREATED).contentType(MediaType.TEXT_PLAIN).body("Created");
    }

    @RequestMapping(value = "/repositories/{repositoryId:.+}", method = RequestMethod.GET)
    public @ResponseBody Repository getRepository(@PathVariable String repositoryId) {
        Repository repository = repositoryService.getRepository(repositoryId);
        repository.add(WebMvcLinkBuilder.linkTo(WebMvcLinkBuilder.methodOn(RepositoryController.class)
                .getCommitsFor(repository.getName(), null, "", null, null, null)).withSelfRel());
        return repository;
    }


    @RequestMapping(value = "/repositories/{repositoryId}/commits", method = RequestMethod.GET)
    public void getCommitsFor(
            @PathVariable String repositoryId,
            HttpServletResponse response) {

        // Set response headers for streaming
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Transfer-Encoding", "chunked");
        response.setHeader("Cache-Control", "no-store");

        JsonGenerator jsonGenerator = null;

        try {
            // Initialize JSON generator
            jsonGenerator = new ObjectMapper().getFactory().createGenerator(response.getOutputStream());
            jsonGenerator.writeStartArray();

            // Stream commits
            try (Stream<Commit> commitStream = repositoryStreamService.streamCommits(repositoryId)) {
                JsonGenerator finalJsonGenerator = jsonGenerator;
                commitStream.forEach(commit -> {
                    try {
                        // Add HATEOAS link
                        commit.add(WebMvcLinkBuilder
                                .linkTo(WebMvcLinkBuilder.methodOn(RepositoryController.class)
                                        .getCommit(repositoryId, commit.getHash()))
                                .withSelfRel());

                        // Write commit as JSON
                        finalJsonGenerator.writeObject(commit);
                        finalJsonGenerator.flush(); // Ensure data is sent immediately
                        logger.info("Flushed commit: {}", commit.getHash());
                    } catch (IOException e) {
                        logger.error("Error writing commit to JSON stream: {}", commit.getHash(), e);
                    }
                });
            }

            jsonGenerator.writeEndArray();
            jsonGenerator.flush();

        } catch (Exception ex) {
            // Log the error
            logger.error("Error during commit streaming for repository: {}", repositoryId, ex);

            // Write error directly to the response stream
            if (jsonGenerator != null) {
                try {
                    jsonGenerator.writeStartObject();
                    jsonGenerator.writeStringField("status", "error");
                    jsonGenerator.writeStringField("message", ex.getMessage());
                    jsonGenerator.writeEndObject();
                    jsonGenerator.flush();
                } catch (IOException ioEx) {
                    logger.error("Failed to write error message to response stream", ioEx);
                }
            }
        } finally {
            if (jsonGenerator != null) {
                try {
                    jsonGenerator.close();
                } catch (IOException e) {
                    logger.error("Error closing JSON generator", e);
                }
            }
        }
    }


    @RequestMapping(value = "/repositories/{repositoryId}/commits/{commitId}", method = RequestMethod.GET)
    public @ResponseBody Commit getCommit(@PathVariable String repositoryId, @PathVariable String commitId) {
        return repositoryService.getCommit(repositoryId, commitId);
    }

    @RequestMapping(value = "/repositories/{repositoryId}/commits/fetch", method = RequestMethod.GET)
    public @ResponseBody void fetch(@PathVariable String repositoryId) {
        repositoryService.fetch(repositoryId);
    }

    @RequestMapping(value = "/repositories/{repositoryId}/commits/latest", method = RequestMethod.GET)
    public @ResponseBody Commit getLatestCommit(@PathVariable String repositoryId) {
        return repositoryService.getLatestCommit(repositoryId);
    }

    @RequestMapping(value = "/repositories/{repositoryId}/commits/initial", method = RequestMethod.GET)
    public @ResponseBody Commit getInititalCommit(@PathVariable String repositoryId) {
        return repositoryService.getInitialCommit(repositoryId);
    }


}
