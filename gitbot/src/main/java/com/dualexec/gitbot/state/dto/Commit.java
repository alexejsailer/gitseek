package com.dualexec.gitbot.state.dto;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import jakarta.persistence.*;
import org.springframework.hateoas.RepresentationModel;

@Entity
@Table(name = "commits", schema = "doc")
public class Commit extends RepresentationModel<Commit> {

    @Id
    private String hash;

    private volatile String projectName;
    private volatile String url;
    private volatile int stars;

    private long time;
    private String formatedTime;
    private String isoFormattedDateTime;

    private String author;
    private String message;
    private String branch;
    private Integer filesTouched = 0;
    private Integer mainLanguageFilesTouched = 0;
    private Integer linesAdded = 0;
    private Integer linesRemoved = 0;
    private Integer filesAdded = 0;
    private Integer filesModified = 0;
    private Integer filesDeleted = 0;
    private Integer filesRenamed = 0;
    private Integer filesCopied = 0;
    private List<String> messageTokenList;
    private List<String> diffAddedList;
    private List<String> diffRemovedList;
    private List<String> diffTopicList;
    private List<String> fileNamesList;
    private List<String> diffAddedImportList;

    public Commit() {
        // TODO Auto-generated constructor stub
    }

    public Commit(long time, String formatedTime, String hash, String author, String message, String branch) {
        super();

        Instant commitInstant = Instant.ofEpochMilli(time); // Ensure time is in milliseconds
        ZonedDateTime utcDateTime = commitInstant.atZone(ZoneId.of("UTC"));
        DateTimeFormatter crateDbFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        this.isoFormattedDateTime = crateDbFormatter.format(utcDateTime);

        this.time = time;
        this.formatedTime = formatedTime;
        this.hash = hash;
        this.author = author;
        this.message = message;
        this.branch = branch;
    }

    public List<String> getMessageTokenList() {
        return messageTokenList;
    }

    public void setMessageTokenList(List<String> messageTokenList) {
        this.messageTokenList = messageTokenList;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public long getTime() {
        return time;
    }

    public void setTime(long time) {
        this.time = time;
    }

    public String getFormatedTime() {
        return formatedTime;
    }

    public void setFormatedTime(String formatedTime) {
        this.formatedTime = formatedTime;
    }

    public String getHash() {
        return hash;
    }

    public void setHash(String hash) {
        this.hash = hash;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getBranch() {
        return branch;
    }

    public void setBranch(String branch) {
        this.branch = branch;
    }

    public Integer getLinesAdded() {
        return linesAdded;
    }

    public void setLinesAdded(Integer linesAdded) {
        this.linesAdded = linesAdded;
    }

    public Integer getLinesRemoved() {
        return linesRemoved;
    }

    public void setLinesRemoved(Integer linesRemoved) {
        this.linesRemoved = linesRemoved;
    }

    public Integer getMainLanguageFilesTouched() {
        return mainLanguageFilesTouched;
    }

    public void setMainLanguageFilesTouched(Integer mainLanguageFilesTouched) {
        this.mainLanguageFilesTouched = mainLanguageFilesTouched;
    }

    public Integer getFilesTouched() {
        return filesTouched;
    }

    public void setFilesTouched(Integer filesTouched) {
        this.filesTouched = filesTouched;
    }

    public Integer getFilesAdded() {
        return filesAdded;
    }

    public void setFilesAdded(Integer filesAdded) {
        this.filesAdded = filesAdded;
    }

    public Integer getFilesModified() {
        return filesModified;
    }

    public void setFilesModified(Integer filesModified) {
        this.filesModified = filesModified;
    }

    public Integer getFilesDeleted() {
        return filesDeleted;
    }

    public void setFilesDeleted(Integer filesDeleted) {
        this.filesDeleted = filesDeleted;
    }

    public Integer getFilesRenamed() {
        return filesRenamed;
    }

    public void setFilesRenamed(Integer filesRenamed) {
        this.filesRenamed = filesRenamed;
    }

    public Integer getFilesCopied() {
        return filesCopied;
    }

    public void setFilesCopied(Integer filesCopied) {
        this.filesCopied = filesCopied;
    }

    public List<String> getDiffAddedList() {
        return diffAddedList;
    }

    public void setDiffAddedList(List<String> diffAddedList) {
        this.diffAddedList = diffAddedList;
    }

    public List<String> getDiffRemovedList() {
        return diffRemovedList;
    }

    public void setDiffRemovedList(List<String> diffRemovedList) {
        this.diffRemovedList = diffRemovedList;
    }

    public List<String> getDiffTopicList() {
        return diffTopicList;
    }

    public void setDiffTopicList(List<String> diffTopicList) {
        this.diffTopicList = diffTopicList;
    }

    public List<String> getFileNamesList() {
        return fileNamesList;
    }

    public void setFileNamesList(List<String> fileNamesList) {
        this.fileNamesList = fileNamesList;
    }

    public void setDiffAddedImportList(List<String> diffAddedImportList) {
        this.diffAddedImportList = diffAddedImportList;
    }

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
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

    public List<String> getDiffAddedImportList() {
        return diffAddedImportList;
    }

    public String getIsoFormattedDateTime() {
        return isoFormattedDateTime;
    }

    public void setIsoFormattedDateTime(String isoFormattedDateTime) {
        this.isoFormattedDateTime = isoFormattedDateTime;
    }
}
