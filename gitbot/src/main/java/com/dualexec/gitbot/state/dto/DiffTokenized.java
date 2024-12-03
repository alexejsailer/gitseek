package com.dualexec.gitbot.state.dto;

import java.util.HashMap;
import java.util.Map;

import org.springframework.hateoas.RepresentationModel;

public class DiffTokenized extends RepresentationModel<DiffTokenized> {

	private String newPath;

	private DiffState state;

	private Map<Integer, String> newTokens = new HashMap<>();

	private Map<Integer, String> oldTokens = new HashMap<>();

	private Map<Integer, String> higherDifferenceQuantity = new HashMap<>();

	public String getNewPath() {
		return newPath;
	}

	public void setNewPath(String newPath) {
		this.newPath = newPath;
	}

	public DiffState getState() {
		return state;
	}

	public void setState(DiffState state) {
		this.state = state;
	}

	public Map<Integer, String> getNewTokens() {
		return newTokens;
	}

	public void setNewTokens(Map<Integer, String> newTokens) {
		this.newTokens = newTokens;
	}

	public Map<Integer, String> getOldTokens() {
		return oldTokens;
	}

	public void setOldTokens(Map<Integer, String> oldTokens) {
		this.oldTokens = oldTokens;
	}

	public Map<Integer, String> getHigherDifferenceQuantity() {
		return higherDifferenceQuantity;
	}

	public void setHigherDifferenceQuantity(Map<Integer, String> higherDifferenceQuantity) {
		this.higherDifferenceQuantity = higherDifferenceQuantity;
	}

}
