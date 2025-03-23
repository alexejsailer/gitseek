package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.state.dto.Project;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

public class ProjectLoader {

    public List<Project> loadProjects() throws IOException {
        List<Project> projects = new ArrayList<>();

        // getResourceAsStream looks under your classpath.
        // If “projects.txt” is in src/main/resources, it should be found here.
        try (InputStream inputStream = getClass().getResourceAsStream("/projects.txt");
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {

            String line;
            while ((line = reader.readLine()) != null) {
                // Create a new project for each line in the file
                Project project = new Project();
                project.setName(line.trim());
                projects.add(project);
            }
            return projects;
        }
    }
}