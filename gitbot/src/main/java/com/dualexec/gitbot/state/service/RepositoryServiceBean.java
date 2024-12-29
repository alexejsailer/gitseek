package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.GitStateRepositories;
import com.dualexec.gitbot.state.api.services.RepositoryService;
import com.dualexec.gitbot.state.api.services.TokenDifferenceService;
import com.dualexec.gitbot.state.dto.Repository;
import com.dualexec.gitbot.state.exception.ResourceCreationException;
import com.dualexec.gitbot.state.exception.ResourceNotFoundException;
import org.apache.commons.io.FileUtils;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.net.URI;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Stream;

@Service
public class RepositoryServiceBean implements RepositoryService {

    private final Logger logger = LoggerFactory.getLogger(this.getClass());

    static final String GIT_REPOSITORY_MARKER = ".git";

    private final RestTemplate simulatedAgentRestTemplate;

    @Autowired
    public RepositoryServiceBean(@Qualifier("simulatedAgentRestTemplate") RestTemplate simulatedAgentRestTemplate) {
        this.simulatedAgentRestTemplate = simulatedAgentRestTemplate;
    }

    @Autowired
    public TokenDifferenceService tokenDifferenceService;

    @Autowired
    public GitStateRepositories gitStateRepositories;

    @FunctionalInterface
    public interface ThrowingConsumer<T, E extends Exception> {
        void accept(T t) throws E;
    }

    static <T> Consumer<T> throwingConsumerWrapper(ThrowingConsumer<T, Exception> throwingConsumer) {

        return i -> {
            try {
                throwingConsumer.accept(i);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        };
    }


    @Override
    public void setWatchersFromRemote(Repository repository) {
        try {
            URI targetUrl = UriComponentsBuilder.fromUriString(GitHub.GITHUB_API)
                    .path("repos/" + repository.getProject() + "/" + repository.getName())
                    .build().encode().toUri();
            HubRepositoryDTO remoteRep = simulatedAgentRestTemplate.getForObject(targetUrl,
                    HubRepositoryDTO.class);
            repository.setStars(remoteRep.getWatchers());
        } catch (RestClientException e) {
            logger.error("Could not fetch remote repositories for project: {}", repository.getName());
        }
    }


    @Override
    public List<Repository> getRepositories() {
        Path baseRepositoryPath = gitStateRepositories.getBaseRepositoryPath();
        List<Repository> repositories = new ArrayList<>();
        try {
            Files.walkFileTree(baseRepositoryPath, EnumSet.noneOf(FileVisitOption.class), 3,
                    new SimpleFileVisitor<Path>() {

                        @Override
                        public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                            if (Files.isDirectory(dir) && existsGitRepositoryMarker(dir)) {
                                if (dir.getParent() != null) {
                                    Repository repository = new Repository(dir.getParent().getFileName().toString(),
                                            dir.getFileName().toString(), "");
                                    repositories.add(repository);
                                } else {
                                    Repository repository = new Repository(dir.getFileName().toString(), "");
                                    repositories.add(repository);
                                }
                            } else {

                            }
                            return super.postVisitDirectory(dir, exc);
                        }
                    });
        } catch (IOException e) {
            logger.error("Failed to list all repositories.", e);
            throw new ResourceNotFoundException(0L, "repositories not found");
        }
        return repositories;
    }

    @Override
    public Path getRepositoryPath(String repositoryId) throws IOException {
        Path baseRepositoryPath = gitStateRepositories.getBaseRepositoryPath();
        try {
            try (Stream<Path> list = list(baseRepositoryPath)) {
                Optional<Path> findFirst = list.filter(dir -> dir.toFile().isDirectory())
                        .filter(dir -> existsGitRepositoryMarker(dir))
                        .filter(dir -> dir.getFileName().toString().equals(repositoryId)).findFirst();
                if (findFirst.isPresent()) {
                    Path path = findFirst.get();
                    if (Files.exists(path.resolve(GIT_REPOSITORY_MARKER))) {
                        return path;
                    }
                }
            }

            try (Stream<Path> list = list(baseRepositoryPath)) {
                Optional<Path> findFirst = list.filter(dir -> dir.toFile().isDirectory())
                        .filter(dir -> !existsGitRepositoryMarker(dir))
                        .filter(dir -> existsRepositoryId(dir, repositoryId)).findFirst();
                if (findFirst.isPresent()) {
                    Path path = findFirst.get().resolve(repositoryId);
                    if (Files.exists(path.resolve(GIT_REPOSITORY_MARKER))) {
                        return path;
                    }
                }
            }
        } catch (RuntimeException e) {
            if (e.getCause() instanceof IOException) {
                throw (IOException) e.getCause();
            }
            throw e;
        }
        return null;
    }

    private boolean existsRepositoryId(Path dir, String repositoryId) {
        try (Stream<Path> list = list(dir)) {
            return list.filter(f -> f.getFileName().toString().equals(repositoryId)).findFirst().isPresent();
        }
    }

    private boolean existsGitRepositoryMarker(Path dir) {
        try (Stream<Path> list = list(dir)) {
            return list.filter(f -> Files.isDirectory(f))
                    .anyMatch(f -> f.getFileName().toString().equals(GIT_REPOSITORY_MARKER));
        }
    }

    private Stream<Path> list(Path dir) {
        try {
            return Files.list(dir);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Repository getRepository(String id) {
        try {
            if (getRepositoryPath(id) != null) {
                return new Repository(id, "");
            }
            throw new ResourceNotFoundException(0L, "repository not found");
        } catch (IOException e) {
            throw new ResourceNotFoundException(0L, "repository not found");
        }
    }


    @Override
    public void deleteRepository(Repository repository) throws IOException {
        Path repositoryPath = null;
        Path baseRepositoryPath = gitStateRepositories.getBaseRepositoryPath();
        if (repository.getProject() != null && !repository.getProject().isEmpty()) {
            repositoryPath = baseRepositoryPath.resolve(repository.getProject()).resolve(repository.getName());
        } else {
            repositoryPath = baseRepositoryPath.resolve(repository.getName());
        }
        if (Files.exists(repositoryPath)) {
            FileUtils.deleteDirectory(repositoryPath.toFile());
            logger.info("Repository deleted: {}, path: {}", repository.getUrl(), repositoryPath.toFile());
        }
    }


    @Override
    public void cloneRepository(Repository repository) throws IOException {
        try {
            Path repositoryPath = null;
            Path baseRepositoryPath = gitStateRepositories.getBaseRepositoryPath();
            if (repository.getProject() != null && !repository.getProject().isEmpty()) {
                repositoryPath = baseRepositoryPath.resolve(repository.getProject()).resolve(repository.getName());
            } else {
                repositoryPath = baseRepositoryPath.resolve(repository.getName());
            }
            if (Files.exists(repositoryPath)) {
                logger.info("Repository exist already: {}, path: {}", repository.getUrl(), repositoryPath.toFile());
                return;
            }
            Files.createDirectories(repositoryPath);
            Git call = null;
            try {
                logger.info("Cloning repository: {}, path: {}", repository.getUrl(), repositoryPath.toFile());
                call = Git.cloneRepository().setURI(repository.getUrl()).setDirectory(repositoryPath.toFile()).call();
            } catch (GitAPIException e) {
                logger.error("Could not find commitId in repository.", e);
                throw new ResourceCreationException(0L, "failed to clone repository");
            } finally {
                if (call != null) {
                    call.close();
                }
            }
        } catch (Exception e) {
            deleteRepository(repository);
        }
    }

}
