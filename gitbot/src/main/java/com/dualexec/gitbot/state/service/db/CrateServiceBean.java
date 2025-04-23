package com.dualexec.gitbot.state.service.db;

import com.dualexec.gitbot.state.api.services.db.CrateDbService;
import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.TimeRange;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CrateServiceBean implements CrateDbService {

    private final JdbcTemplate jdbcTemplate;

    public CrateServiceBean(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }


    @Override
    public List<Commit> getCommitsForTimeRangeAndProjects(TimeRange timeRange, List<String> projectNames) {
        // For safety, we only use an enum-supplied interval (no user input).
        // e.g., "30 days", "24 hours", etc.
        String interval = timeRange.getInterval();

        // Build the SQL query with a basic time range filter.
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT hash, author, message, branch, time, formated_time, iso_formatted_date_time, ")
                .append("       lines_added, lines_removed, project_name, stars, url, ")
                .append("       diff_added_list, diff_removed_list, diff_topic_list, message_token_list, ")
                .append("       files_added, files_modified, files_deleted ")
                .append("FROM doc.commits ")
                .append("WHERE iso_formatted_date_time >= CURRENT_TIMESTAMP - INTERVAL '")
                .append(interval)
                .append("' ");

        // Append the project names filter if a non-empty list is provided.
        if (projectNames != null && !projectNames.isEmpty()) {
            sql.append("AND project_name IN (");
            // Add a placeholder for each project name in the list
            for (int i = 0; i < projectNames.size(); i++) {
                sql.append("?");
                if (i < projectNames.size() - 1) {
                    sql.append(", ");
                }
            }
            sql.append(") ");
        }

        sql.append("ORDER BY iso_formatted_date_time DESC");

        // Convert the project names list to an array for the prepared statement parameters.
        Object[] params = projectNames != null && !projectNames.isEmpty()
                ? projectNames.toArray()
                : new Object[]{};

        return jdbcTemplate.query(sql.toString(), params, new RowMapper<Commit>() {
            @Override
            public Commit mapRow(ResultSet rs, int rowNum) throws SQLException {
                Commit commit = new Commit();
                commit.setHash(rs.getString("hash"));
                commit.setAuthor(rs.getString("author"));
                commit.setMessage(rs.getString("message"));
                commit.setBranch(rs.getString("branch"));
                commit.setTime(rs.getLong("time"));
                commit.setFormatedTime(rs.getString("formated_time"));
                commit.setIsoFormattedDateTime(rs.getString("iso_formatted_date_time"));
                commit.setLinesAdded(rs.getInt("lines_added"));
                commit.setLinesRemoved(rs.getInt("lines_removed"));
                commit.setProjectName(rs.getString("project_name"));
                commit.setStars(rs.getInt("stars"));
                commit.setUrl(rs.getString("url"));
                commit.setDiffAddedList(mapList(rs.getArray("diff_added_list")));
                commit.setDiffRemovedList(mapList(rs.getArray("diff_removed_list")));
                commit.setDiffTopicList(mapList(rs.getArray("diff_topic_list")));
                commit.setMessageTokenList(mapList(rs.getArray("message_token_list")));
                commit.setFilesAdded(rs.getInt("files_added"));
                commit.setFilesModified(rs.getInt("files_modified"));
                commit.setFilesDeleted(rs.getInt("files_deleted"));
                return commit;
            }
        });
    }



    @Override
    public List<Commit> getCommitsForTimeRange(TimeRange timeRange) {
        // For safety, we only use an enum-supplied interval (no user input).
        // e.g., "30 days", "24 hours", etc.
        String interval = timeRange.getInterval();

        // Example SQL (CrateDB syntax).
        // The key part is "CURRENT_TIMESTAMP - INTERVAL '<interval>'"
        String sql = "SELECT hash, author, message, branch, time, formated_time, iso_formatted_date_time, " +
                "       lines_added, lines_removed, project_name, stars, url, " +
                "       diff_added_list, diff_removed_list, message_token_list, " +
                "       files_added, files_modified, files_deleted " +
                "FROM doc.commits " +
                "WHERE iso_formatted_date_time >= CURRENT_TIMESTAMP - INTERVAL '" + interval + "' " +
                "ORDER BY iso_formatted_date_time DESC";

        return jdbcTemplate.query(sql, new RowMapper<Commit>() {
            @Override
            public Commit mapRow(ResultSet rs, int rowNum) throws SQLException {
                Commit commit = new Commit();
                commit.setHash(rs.getString("hash"));
                commit.setAuthor(rs.getString("author"));
                commit.setMessage(rs.getString("message"));
                commit.setBranch(rs.getString("branch"));
                commit.setTime(rs.getLong("time"));
                commit.setFormatedTime(rs.getString("formated_time"));
                commit.setIsoFormattedDateTime(rs.getString("iso_formatted_date_time"));
                commit.setLinesAdded(rs.getInt("lines_added"));
                commit.setLinesRemoved(rs.getInt("lines_removed"));
                commit.setProjectName(rs.getString("project_name"));
                commit.setStars(rs.getInt("stars"));
                commit.setUrl(rs.getString("url"));
                commit.setDiffAddedList(mapList(rs.getArray("diff_added_list")));
                commit.setDiffRemovedList(mapList(rs.getArray("diff_removed_list")));
                commit.setMessageTokenList(mapList(rs.getArray("message_token_list")));
                commit.setFilesAdded(rs.getInt("files_added"));
                commit.setFilesModified(rs.getInt("files_modified"));
                commit.setFilesDeleted(rs.getInt("files_deleted"));
                return commit;
            }
        });
    }

    @Override
    public Map<String, List<Commit>> getCommitsGroupedByDay(String month) {
        String sql = "SELECT iso_formatted_date_time, hash, author, branch, time, formated_time, " +
                "lines_added, lines_removed, project_name, stars, url, " +
                "diff_added_list, diff_removed_list, message_token_list, " +
                "files_added, files_modified, files_deleted " +
                "FROM doc.commits " +
                "WHERE date_trunc('month', iso_formatted_date_time) = ? " +
                "ORDER BY iso_formatted_date_time";

        return jdbcTemplate.query(sql, new Object[]{month}, rs -> {
            Map<String, List<Commit>> groupedCommits = new LinkedHashMap<>();

            while (rs.next()) {
                // Map each row to a Commit object
                Commit commit = new Commit();
                commit.setHash(rs.getString("hash"));
                commit.setAuthor(rs.getString("author"));
                commit.setBranch(rs.getString("branch"));
                commit.setTime(rs.getLong("time"));
                commit.setFormatedTime(rs.getString("formated_time"));
                commit.setIsoFormattedDateTime(rs.getString("iso_formatted_date_time"));
                commit.setLinesAdded(rs.getInt("lines_added"));
                commit.setLinesRemoved(rs.getInt("lines_removed"));
                commit.setProjectName(rs.getString("project_name"));
                commit.setStars(rs.getInt("stars"));
                commit.setUrl(rs.getString("url"));
                commit.setDiffAddedList(mapList(rs.getArray("diff_added_list")));
                commit.setDiffRemovedList(mapList(rs.getArray("diff_removed_list")));
                commit.setMessageTokenList(mapList(rs.getArray("message_token_list")));
                commit.setFilesAdded(rs.getInt("files_added"));
                commit.setFilesModified(rs.getInt("files_modified"));
                commit.setFilesDeleted(rs.getInt("files_deleted"));

                // Extract the day from iso_formatted_date_time
                String day = rs.getString("iso_formatted_date_time").substring(0, 10); // "yyyy-MM-dd"

                // Add commit to the correct day group
                groupedCommits.computeIfAbsent(day, k -> new ArrayList<>()).add(commit);
            }

            return groupedCommits;
        });
    }


    @Override
    public Map<String, Integer> getCommitsCountGroupedByDay(String month) {
        String sql = "SELECT date_trunc('day', iso_formatted_date_time) AS day, COUNT(*) AS commit_count " +
                "FROM doc.commits " +
                "WHERE date_trunc('month', iso_formatted_date_time) = ? " +
                "GROUP BY date_trunc('day', iso_formatted_date_time) " +
                "ORDER BY day";

        return jdbcTemplate.query(sql, new Object[]{month}, rs -> {
            Map<String, Integer> groupedCommits = new LinkedHashMap<>();
            while (rs.next()) {
                String day = rs.getString("day");
                int count = rs.getInt("commit_count");
                groupedCommits.put(day, count);
            }
            return groupedCommits;
        });
    }


    @Override
    public List<Commit> getAllCommits() {
        String sql = "SELECT hash, author, branch, time, formated_time, iso_formatted_date_time, " +
                "lines_added, lines_removed, project_name, stars, url, " +
                "diff_added_list, diff_removed_list, message_token_list, " +
                "files_added, files_modified, files_deleted " +
                "FROM doc.commits";

        return jdbcTemplate.query(sql, new RowMapper<Commit>() {
            @Override
            public Commit mapRow(ResultSet rs, int rowNum) throws SQLException {
                Commit commit = new Commit();
                commit.setHash(rs.getString("hash")); // Maps to 'hash'
                commit.setProjectName(rs.getString("project_name")); // Maps to 'project_name'
                commit.setUrl(rs.getString("url")); // Maps to 'url'
                commit.setStars(rs.getInt("stars")); // Maps to 'stars'
                commit.setTime(rs.getLong("time")); // Maps to 'time'
                commit.setFormatedTime(rs.getString("formated_time")); // Maps to 'formated_time'
                commit.setIsoFormattedDateTime(rs.getString("iso_formatted_date_time")); // Maps to 'iso_formatted_date_time'
                commit.setAuthor(rs.getString("author")); // Maps to 'author'
                commit.setBranch(rs.getString("branch")); // Maps to 'branch'
                commit.setLinesAdded(rs.getInt("lines_added")); // Maps to 'lines_added'
                commit.setLinesRemoved(rs.getInt("lines_removed")); // Maps to 'lines_removed'
                commit.setFilesAdded(rs.getInt("files_added")); // Maps to 'files_added'
                commit.setFilesModified(rs.getInt("files_modified")); // Maps to 'files_modified'
                commit.setFilesDeleted(rs.getInt("files_deleted")); // Maps to 'files_deleted'
                commit.setDiffAddedList(mapList(rs.getArray("diff_added_list"))); // Maps to 'diff_added_list'
                commit.setDiffRemovedList(mapList(rs.getArray("diff_removed_list"))); // Maps to 'diff_removed_list'
                commit.setMessageTokenList(mapList(rs.getArray("message_token_list"))); // Maps to 'message_token_list'
                return commit;
            }
        });
    }

    private List<String> mapList(java.sql.Array sqlArray) throws SQLException {
        if (sqlArray == null) {
            return null;
        }
        return List.of((String[]) sqlArray.getArray());
    }
}
