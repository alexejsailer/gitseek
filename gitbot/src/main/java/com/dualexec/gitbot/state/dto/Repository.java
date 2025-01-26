package com.dualexec.gitbot.state.dto;

import jakarta.persistence.*;
import org.springframework.hateoas.RepresentationModel;

@Entity
@Table(name = "repositories", schema = "doc")
public class Repository extends RepresentationModel<Repository> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Use IDENTITY for CrateDB
    private volatile String id;

    private volatile String project;

    private volatile String name;

    private volatile String url;

    private volatile int stars;

    private String fullName;

    private String cloneUrl;

    public Repository() {
    }

    public Repository(String project, String name, String url) {
        this.project = project;
        this.name = name;
        this.url = url;
    }

    public Repository(String name, String url) {
        this.name = name;
        this.url = url;
    }

    public String getProject() {
        return project;
    }

    public void setProject(String project) {
        this.project = project;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public int getStars() {
        return stars;
    }

    public void setStars(int stars) {
        this.stars = stars;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getFullName() {
        return fullName;
    }

}
