package com.dualexec.gitbot.state.dto;

import java.util.ArrayList;
import java.util.List;

import org.springframework.hateoas.RepresentationModel;

public class Diff extends RepresentationModel<Diff> {

	private List<DiffTokenized> diffTokenizedList = new ArrayList<DiffTokenized>();

	public List<DiffTokenized> getDiffTokenizedList() {
		return diffTokenizedList;
	}

	public void setDiffTokenizedList(List<DiffTokenized> diffTokenizedList) {
		this.diffTokenizedList = diffTokenizedList;
	}

}
