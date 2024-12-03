package com.dualexec.gitbot.state.api;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.dualexec.gitbot.state.service.PersistenceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.server.mvc.WebMvcLinkBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Repository;
import com.dualexec.gitbot.state.service.RepositoryService;

@RestController
@RequestMapping("/git-state/api/v1")
public class RepositoryController {

	Logger logger = LoggerFactory.getLogger(RepositoryController.class);

	@Autowired
	private RepositoryService repositoryService;
	@Autowired
	private PersistenceService persistenceService;


	@RequestMapping(value = "/repositories", method = RequestMethod.GET)
	public @ResponseBody List<Repository> getRepositories() {
		List<Repository> repositories = repositoryService.getRepositories();
		repositories.stream().forEach(a -> {
			a.add(WebMvcLinkBuilder
					.linkTo(WebMvcLinkBuilder.methodOn(RepositoryController.class).getRepository(a.getName()))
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
	public @ResponseBody List<Commit> getCommitsFor(@PathVariable String repositoryId,
			@RequestParam(value = "daysAgo", required = false) Integer daysAgo,
			@RequestParam(value = "count", required = false) String count,
			@RequestParam(value = "since", required = false) Long since,
			@RequestParam(value = "until", required = false) Long until,
			@RequestParam(value = "fetch", required = false, defaultValue = "false") Boolean fetch) {

		List<Commit> commits;
		if (daysAgo != null) {
			commits = repositoryService.getCommitsDaysAgo(repositoryId, daysAgo);
		} else if (since != null && until != null) {
			commits = repositoryService.getCommitsFromTo(repositoryId, since, until, fetch);
		} else {
			commits = repositoryService.getCommits(repositoryId);
		}
		commits.stream().forEach(a -> {
			a.add(WebMvcLinkBuilder
					.linkTo(WebMvcLinkBuilder.methodOn(RepositoryController.class).getCommit(repositoryId, a.getHash()))
					.withSelfRel());
		});
		return commits;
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
