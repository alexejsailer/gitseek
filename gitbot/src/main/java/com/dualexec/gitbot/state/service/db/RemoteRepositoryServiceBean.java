package com.dualexec.gitbot.state.service.db;

import com.dualexec.gitbot.state.api.services.RemoteRepositoryService;
import com.dualexec.gitbot.state.dto.Repository;
import com.dualexec.gitbot.state.dto.TimeRange;
import com.dualexec.gitbot.state.scheduler.RepositoryScheduler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class RemoteRepositoryServiceBean implements RemoteRepositoryService {

    private static final Logger logger = LoggerFactory.getLogger(RemoteRepositoryServiceBean.class);

    private final JdbcTemplate jdbcTemplate;

    public RemoteRepositoryServiceBean(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }


    @Override
    public void updateFetchTime(String projectName, String repositoryName) {
        String updateSql = "UPDATE doc.repositories SET last_fetch_time = ? WHERE project_name = ? AND repository_name = ?";
        jdbcTemplate.update(updateSql, Timestamp.from(Instant.now()), projectName, repositoryName);
    }

    @Override
    public boolean isFetchTimeOlderThan(String projectName, String repositoryName, TimeRange range) {
        logger.info("ProjectName: " + projectName + " RepositoryName: " + repositoryName);
        if (projectName == null || projectName.isEmpty()) {
            return true;
        }
        if (repositoryName == null || repositoryName.isEmpty()) {
            return true;
        }
        try {
            String sql = "SELECT last_fetch_time FROM doc.repositories WHERE project_name = ? AND repository_name = ?";
            Timestamp lastFetchTime = jdbcTemplate.queryForObject(sql, new Object[]{projectName, repositoryName}, Timestamp.class);

            if (lastFetchTime == null) return true;

            Instant threshold = Instant.now().minus(Duration.parse("PT" + parseToIsoDuration(range.getInterval())));
            return lastFetchTime.toInstant().isBefore(threshold);
        } catch (EmptyResultDataAccessException e) {
            return true;
        }
    }


    private String parseToIsoDuration(String interval) {
        String[] parts = interval.split(" ");
        int amount = Integer.parseInt(parts[0]);
        String unit = parts[1];

        switch (unit) {
            case "minutes":
                return amount + "M";
            case "minute":
                return amount + "M";
            case "hours":
                return amount + "H";
            case "hour":
                return amount + "H";
            case "days":
                return amount + "D";
            case "day":
                return amount + "D";
            default:
                throw new IllegalArgumentException("Unsupported time unit: " + unit);
        }
    }


    @Override
    public boolean hasOutdatedRepositories(String projectName, int hours) {
        // First, check if any repositories exist for the project.
        String countAllSql = "SELECT count(*) FROM doc.repositories WHERE project_name = ?";
        Integer totalCount = jdbcTemplate.queryForObject(countAllSql, new Object[]{projectName}, Integer.class);

        if (totalCount == null || totalCount == 0) {
            // No repositories found for the project.
            return true;
        }

        // Calculate the threshold time: current time minus the specified number of hours.
        LocalDateTime thresholdTime = LocalDateTime.now().minusHours(hours);

        // Check for outdated repositories.
        String outdatedSql = "SELECT count(*) FROM doc.repositories " +
                "WHERE project_name = ? " +
                "AND (updated_at IS NULL OR updated_at < ?)";
        Integer outdatedCount = jdbcTemplate.queryForObject(
                outdatedSql,
                new Object[]{projectName, Timestamp.valueOf(thresholdTime)},
                Integer.class
        );
        return outdatedCount != null && outdatedCount > 0;
    }

    @Override
    public List<Repository> createOrUpdateRemoteRepositories(String projectName, List<Repository> remoteRepositories) {
        for (Repository repo : remoteRepositories) {
            // Associate the repository with the project
            repo.setProjectName(projectName);

            // Generate a unique hash based on project name and repository name
            String uniqueKey = repo.getProjectName() + ":" + repo.getRepositoryName();
            repo.setId(generateHash(uniqueKey));

            // Check if a repository with this ID already exists
            String checkSql = "SELECT count(*) FROM doc.repositories WHERE id = ?";
            String checkSql1 = "SELECT created_at FROM doc.repositories WHERE id = ?";
            Integer count = jdbcTemplate.queryForObject(checkSql, new Object[]{repo.getId()}, Integer.class);

            Instant now = Instant.now();
            if (count != null && count > 0) {
                Timestamp ts = jdbcTemplate.queryForObject(checkSql1, new Object[]{repo.getId()}, Timestamp.class);
                // Record exists: update it
                String updateSql = "UPDATE doc.repositories SET " +
                        "project_name = ?, " +
                        "repository_name = ?, " +
                        "clone_url = ?, " +
                        "html_url = ?, " +
                        "stars = ?, " +
                        "forks = ?, " +
                        "open_issues = ?, " +
                        "language = ?, " +
                        "description = ?, " +
                        "updated_at = ?, " +
                        "clone_successful = ?, " +
                        "last_fetch_time = ? " +
                        "WHERE id = ?";
                jdbcTemplate.update(updateSql,
                        repo.getProjectName(),
                        repo.getRepositoryName(),
                        repo.getCloneUrl(),
                        repo.getHtmlUrl(),
                        repo.getStars(),
                        repo.getForks(),
                        repo.getOpenIssues(),
                        repo.getLanguage(),
                        repo.getDescription(),
                        Timestamp.from(now),
                        repo.isCloneSuccessful(),
                        repo.getLastFetchTime() != null ? Timestamp.valueOf(repo.getLastFetchTime()) : null,
                        repo.getId());
            } else {
                // Record does not exist: insert it
                String insertSql = "INSERT INTO doc.repositories " +
                        "(id, project_name, repository_name, clone_url, html_url, stars, forks, open_issues, language, description, created_at, updated_at, clone_successful, last_fetch_time) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
                jdbcTemplate.update(insertSql,
                        repo.getId(),
                        repo.getProjectName(),
                        repo.getRepositoryName(),
                        repo.getCloneUrl(),
                        repo.getHtmlUrl(),
                        repo.getStars(),
                        repo.getForks(),
                        repo.getOpenIssues(),
                        repo.getLanguage(),
                        repo.getDescription(),
                        Timestamp.from(now),
                        Timestamp.from(now),
                        repo.isCloneSuccessful(),
                        repo.getLastFetchTime() != null ? Timestamp.valueOf(repo.getLastFetchTime()) : null
                );
            }
        }
        return findRemoteRepositoriesByProjectName(projectName);
    }

    @Override
    public List<Repository> findRemoteRepositoriesByProjectName(String projectName) {
        String sql = "SELECT id, project_name, repository_name, clone_url, html_url, stars, forks, open_issues, language, description, " +
                "created_at, updated_at, clone_successful, last_fetch_time " +
                "FROM doc.repositories WHERE project_name = ?";
        return jdbcTemplate.query(sql, new Object[]{projectName}, new RowMapper<Repository>() {
            @Override
            public Repository mapRow(ResultSet rs, int rowNum) throws SQLException {
                Repository repo = new Repository();
                repo.setId(rs.getString("id"));
                repo.setProjectName(rs.getString("project_name"));
                repo.setRepositoryName(rs.getString("repository_name"));
                repo.setCloneUrl(rs.getString("clone_url"));
                repo.setHtmlUrl(rs.getString("html_url"));
                repo.setStars(rs.getInt("stars"));
                repo.setForks(rs.getInt("forks"));
                repo.setOpenIssues(rs.getInt("open_issues"));
                repo.setLanguage(rs.getString("language"));
                repo.setDescription(rs.getString("description"));
                repo.setCreatedAt(rs.getTimestamp("created_at") != null ? LocalDateTime.parse(rs.getTimestamp("created_at").toLocalDateTime().toString()) : null);
                repo.setUpdatedAt(rs.getTimestamp("updated_at") != null ? LocalDateTime.parse(rs.getTimestamp("updated_at").toLocalDateTime().toString()) : null);
                repo.setCloneSuccessful(rs.getBoolean("clone_successful"));
                repo.setLastFetchTime(rs.getTimestamp("last_fetch_time") != null ? LocalDateTime.parse(rs.getTimestamp("last_fetch_time").toLocalDateTime().toString()) : null);
                return repo;
            }
        });
    }

    @Override
    public List<Repository> findRemoteRepositoriesByName(String repositoryName) {
        String sql = "SELECT id, project_name, repository_name, clone_url, html_url, stars, forks, open_issues, language, description, " +
                "created_at, updated_at, clone_successful, last_fetch_time " +
                "FROM doc.repositories WHERE repository_name = ?";
        return jdbcTemplate.query(sql, new Object[]{repositoryName}, new RowMapper<Repository>() {
            @Override
            public Repository mapRow(ResultSet rs, int rowNum) throws SQLException {
                Repository repo = new Repository();
                repo.setId(rs.getString("id"));
                repo.setProjectName(rs.getString("project_name"));
                repo.setRepositoryName(rs.getString("repository_name"));
                repo.setCloneUrl(rs.getString("clone_url"));
                repo.setHtmlUrl(rs.getString("html_url"));
                repo.setStars(rs.getInt("stars"));
                repo.setForks(rs.getInt("forks"));
                repo.setOpenIssues(rs.getInt("open_issues"));
                repo.setLanguage(rs.getString("language"));
                repo.setDescription(rs.getString("description"));
                repo.setCreatedAt(rs.getTimestamp("created_at") != null ? LocalDateTime.parse(rs.getTimestamp("created_at").toLocalDateTime().toString()) : null);
                repo.setUpdatedAt(rs.getTimestamp("updated_at") != null ? LocalDateTime.parse(rs.getTimestamp("updated_at").toLocalDateTime().toString()) : null);
                repo.setCloneSuccessful(rs.getBoolean("clone_successful"));
                repo.setLastFetchTime(rs.getTimestamp("last_fetch_time") != null ? LocalDateTime.parse(rs.getTimestamp("last_fetch_time").toLocalDateTime().toString()) : null);
                return repo;
            }
        });
    }

    @Override
    public void setCloneSuccessful(String projectName, String repositoryName, boolean cloneSuccessful) {
        String sql = "UPDATE doc.repositories " +
                "SET clone_successful = ? " +
                "WHERE project_name = ? AND repository_name = ?";
        jdbcTemplate.update(sql, cloneSuccessful, projectName, repositoryName);
    }


    private String generateHash(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hashBytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

}
