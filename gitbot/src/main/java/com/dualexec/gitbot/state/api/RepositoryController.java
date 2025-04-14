package com.dualexec.gitbot.state.api;

import com.dualexec.gitbot.state.api.services.RepositoryRegistryService;
import com.dualexec.gitbot.state.api.services.RepositoryService;
import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Project;
import com.dualexec.gitbot.state.dto.Repository;
import com.dualexec.gitbot.state.api.services.db.PersistenceService;
import com.dualexec.gitbot.state.api.services.CommitService;
import com.dualexec.gitbot.state.api.services.CommitStreamService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.hateoas.server.mvc.WebMvcLinkBuilder;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/git-state/api/v1")
public class RepositoryController {

	Logger logger = LoggerFactory.getLogger(RepositoryController.class);

	@Autowired
	public RepositoryService repositoryService;
	@Autowired
	private CommitService commitService;
	@Autowired
	private CommitStreamService commitStreamService;
	@Autowired
	private PersistenceService persistenceService;


	@RequestMapping(value = "/repositories", method = RequestMethod.GET)
	public @ResponseBody List<Repository> getRepositories() {
		List<Repository> repositories = repositoryService.getRepositories();
		repositories.stream().forEach(a -> {
			a.add(WebMvcLinkBuilder
					.linkTo(WebMvcLinkBuilder.methodOn(RepositoryController.class).getRepository(a.getRepositoryName()))
					.withSelfRel());
		});
		return repositories;
	}

	@RequestMapping(value = "/repositories", method = RequestMethod.POST)
	public ResponseEntity<String> addRepository(@RequestBody Repository repository) {
		logger.info(" name: {}, project: {}, url: {}, ", repository.getRepositoryName(), repository.getProjectName(),
				repository.getCloneUrl());
		try {
			commitService.cloneRepository(repository);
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
				.getCommitsFor(repository.getRepositoryName(), null, "", null, null, null)).withSelfRel());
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
			commits = commitService.getCommitsDaysAgo(repositoryId, daysAgo);
		} else if (since != null && until != null) {
			commits = commitService.getCommitsFromTo(repositoryId, since, until, fetch);
		} else {
			commits = commitService.getCommits(repositoryId);
		}
		commits.stream().forEach(a -> {
			a.add(WebMvcLinkBuilder
					.linkTo(WebMvcLinkBuilder.methodOn(RepositoryController.class).getCommit(repositoryId, a.getHash()))
					.withSelfRel());
		});
		return commits;
	}

	@RequestMapping(value = "/repositories/{repositoryId}/fetch", method = RequestMethod.GET)
	public @ResponseBody void fetch(@PathVariable String repositoryId) {
		commitService.fetch(repositoryId);
	}

	@RequestMapping(value = "/repositories/{repositoryId}/commits/{commitId}", method = RequestMethod.GET)
	public @ResponseBody Commit getCommit(@PathVariable String repositoryId, @PathVariable String commitId) {
		return commitService.getCommit(repositoryId, commitId);
	}

	@RequestMapping(value = "/repositories/{repositoryId}/commits/latest", method = RequestMethod.GET)
	public @ResponseBody Commit getLatestCommit(@PathVariable String repositoryId) {
		return commitService.getLatestCommit(repositoryId);
	}

	@RequestMapping(value = "/repositories/{repositoryId}/commits/initial", method = RequestMethod.GET)
	public @ResponseBody Commit getInititalCommit(@PathVariable String repositoryId) {
		return commitService.getInitialCommit(repositoryId);
	}


}
