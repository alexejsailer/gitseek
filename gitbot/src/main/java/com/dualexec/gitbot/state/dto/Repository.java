package com.dualexec.gitbot.state.dto;

import jakarta.persistence.*;
import org.springframework.hateoas.RepresentationModel;

import java.time.LocalDateTime;

@Entity
@Table(name = "repositories", schema = "doc")
public class Repository extends RepresentationModel<Repository> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY) // Use IDENTITY for CrateDB
    private String id;

    @Column(name = "project_name")
    private String projectName;

    @Column(name = "repository_name")
    private String repositoryName;

    @Column(name = "clone_url")
    private String cloneUrl;

    @Column(name = "html_url")
    private String htmlUrl;

    private int stars;

    private int forks;

    @Column(name = "open_issues")
    private int openIssues;

    private String language;

    private String description;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "clone_successful")
    private Boolean cloneSuccessful;

    @Column(name = "last_fetch_time")
    private LocalDateTime lastFetchTime;

    // Constructors
    public Repository() {
    }

    public Repository(String repositoryName, String cloneUrl) {
        this.repositoryName = repositoryName;
        this.cloneUrl = cloneUrl;
    }

    public Repository(String projectName, String repositoryName, String cloneUrl) {
        this.projectName = projectName;
        this.repositoryName = repositoryName;
        this.cloneUrl = cloneUrl;
    }

    public Repository(String projectName, String repositoryName, String cloneUrl, String htmlUrl) {
        this.projectName = projectName;
        this.repositoryName = repositoryName;
        this.cloneUrl = cloneUrl;
        this.htmlUrl = htmlUrl;
    }

    // Getters and Setters

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getRepositoryName() {
        return repositoryName;
    }

    public void setRepositoryName(String repositoryName) {
        this.repositoryName = repositoryName;
    }

    public String getCloneUrl() {
        return cloneUrl;
    }

    public void setCloneUrl(String cloneUrl) {
        this.cloneUrl = cloneUrl;
    }

    public String getHtmlUrl() {
        return htmlUrl;
    }

    public void setHtmlUrl(String htmlUrl) {
        this.htmlUrl = htmlUrl;
    }

    public int getStars() {
        return stars;
    }

    public void setStars(int stars) {
        this.stars = stars;
    }

    public int getForks() {
        return forks;
    }

    public void setForks(int forks) {
        this.forks = forks;
    }

    public int getOpenIssues() {
        return openIssues;
    }

    public void setOpenIssues(int openIssues) {
        this.openIssues = openIssues;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Boolean isCloneSuccessful() {
        return cloneSuccessful;
    }

    public void setCloneSuccessful(Boolean cloneSuccessful) {
        this.cloneSuccessful = cloneSuccessful;
    }

    public LocalDateTime getLastFetchTime() {
        return lastFetchTime;
    }

    public void setLastFetchTime(LocalDateTime lastFetchTime) {
        this.lastFetchTime = lastFetchTime;
    }

}
