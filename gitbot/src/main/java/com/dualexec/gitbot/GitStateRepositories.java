package com.dualexec.gitbot;

import java.nio.file.Path;
import java.nio.file.Paths;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("repositories")
public class GitStateRepositories {

    private String home = "/home/cryptocoin/git-state/repositories";

    public Path getBaseRepositoryPath() {
        return Paths.get(home);
    }

    public String getHome() {
        return home;
    }

    public void setHome(String home) {
        this.home = home;
    }

}
