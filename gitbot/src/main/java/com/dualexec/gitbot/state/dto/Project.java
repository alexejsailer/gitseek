package com.dualexec.gitbot.state.dto;

import java.util.ArrayList;
import java.util.List;

public class Project {

	private String name;

	private List<Repository> repositories = new ArrayList<Repository>();

	public Project() {
	}

	public Project(String name) {
		this.name = name;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public List<Repository> getRepositories() {
		return repositories;
	}

	public void setRepositories(List<Repository> repositories) {
		this.repositories = repositories;
	}

}