package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.GitHub; // Contains GITHUB_API = "https://api.github.com/"
import com.dualexec.gitbot.state.api.services.RepositoryRegistryService;
import com.dualexec.gitbot.state.dto.HubRepositoryDTO;
import com.dualexec.gitbot.state.dto.Project;
import com.dualexec.gitbot.state.dto.Repository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service class that gathers GitHub repositories for a given user/org
 * using WebClient, ignoring forked repos.
 */
@Service
public class RepositoryRegistryBean implements RepositoryRegistryService {

    private static final Logger LOG = LoggerFactory.getLogger(RepositoryRegistryBean.class);

    private final WebClient webClient;

    /**
     * Constructor that initializes WebClient with GitHub.GITHUB_API as the base URL.
     *
     * @param webClientBuilder The injected WebClient.Builder
     */
    public RepositoryRegistryBean(WebClient.Builder webClientBuilder) {
        // baseUrl is set to https://api.github.com
        this.webClient = webClientBuilder
                .baseUrl(GitHub.GITHUB_API)
                .build();
    }

    /**
     * Gathers all non-fork GitHub repositories for the specified project,
     * looping page-by-page until no more data is returned.
     *
     * TODO: Somehow the repositories are duplicated.
     *
     * @param project The project containing the GitHub user/org name
     * @return A list of Repository objects (ignoring forks)
     */
    @Override
    public List<Repository> gatherGitHubRepositories(Project project) {
        LOG.info("Gathering GitHub repositories for user/org: {}", project.getName());

        List<HubRepositoryDTO> allHubRepositories = new ArrayList<>();
        int page = 0;           // start from page=0 so we can increment before each request
        int currentLength = 0;  // track how many repos returned on each page

        try {
            do {
                // increment page for this iteration
                final int scopedPage = page++;

                // Request this page of repos
                HubRepositoryDTO[] repos = webClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/users/{user}/repos")  // leading slash ensures correct path
                                .queryParam("page", scopedPage)
                                .build(project.getName()))
                        .accept(MediaType.APPLICATION_JSON)
                        .retrieve()
                        .bodyToMono(HubRepositoryDTO[].class)
                        // block for a synchronous approach, specify a short timeout
                        .block(Duration.ofSeconds(10));

                if (repos != null && repos.length > 0) {
                    currentLength = repos.length;

                    // Filter out forks
                    List<HubRepositoryDTO> nonForked = Arrays.stream(repos)
                            .filter(r -> !r.isFork())
                            .collect(Collectors.toList());
                    allHubRepositories.addAll(nonForked);

                } else {
                    currentLength = 0; // no more repos
                }

                // Optional courtesy delay to avoid rate limits or be polite
                if (currentLength > 0) {
                    Thread.sleep(1500L);
                }
            } while (currentLength > 0);

        } catch (Exception e) {
            LOG.error("Could not fetch remote repositories for user/org: {}", project.getName(), e);
        }

        // Convert HubRepositoryDTO -> Repository
        List<Repository> finalRepos = new ArrayList<>();
        for (HubRepositoryDTO hubRepo : allHubRepositories) {
            Repository repo = new Repository();
            repo.setProjectName(project.getName());
            repo.setRepositoryName(hubRepo.getName());
            repo.setDescription(hubRepo.getFull_name());
            repo.setCloneUrl(hubRepo.getClone_url());
            repo.setUpdatedAt(LocalDateTime.now());
            finalRepos.add(repo);
        }

        LOG.info("Found {} non-fork repositories for user/org {}", finalRepos.size(), project.getName());
        return finalRepos;
    }

    /**
     * Example usage method. You can decide how to store, merge, or clone the repos.
     */
    @Override
    public void registerRepositories(Project project) {
        LOG.info("Registering repositories for project: {}", project.getName());
        List<Repository> repos = gatherGitHubRepositories(project);
        // do something with them, e.g. store or clone
    }

    /**
     * Additional interface methods can be no-ops or adapted as needed
     */

    @Override
    public boolean removeRepository(String projectId, String repositoryName) {
        return false;
    }

    // other methods from the interface ...
}
