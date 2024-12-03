package com.dualexec.gitbot;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.util.List;
import java.util.Map;

@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class CommitTableCrudTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final String INSERT_SQL = "INSERT INTO doc.commits (time, formated_time, hash, author, message, branch, " +
            "files_touched, main_language_files_touched, lines_added, lines_removed, files_added, files_modified, " +
            "files_deleted, files_renamed, files_copied, message_token_list, diff_added_list, diff_removed_list, " +
            "diff_topic_list, file_names_list, diff_added_import_list) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private static final String SELECT_SQL = "SELECT * FROM doc.commits WHERE hash = ?";
    private static final String UPDATE_SQL = "UPDATE doc.commits SET message = ?, lines_added = ? WHERE hash = ?";
    private static final String DELETE_SQL = "DELETE FROM doc.commits WHERE hash = ?";

    @Test
    @Order(1)
    public void testCreateCommit() {
        jdbcTemplate.update(INSERT_SQL, 1625257623000L, "2021-07-02T14:00:23Z", "abc123", "author1", "Initial commit",
                "main", 5, 2, 100, 50, 1, 1, 0, 0, 0,
                new String[]{"Initial", "commit"}, // Converted List<String> to String[]
                new String[]{"added line 1"},      // Converted List<String> to String[]
                new String[]{"removed line 1"},    // Converted List<String> to String[]
                new String[]{"feature", "initialization"}, // Converted List<String> to String[]
                new String[]{"file1.java"},       // Converted List<String> to String[]
                new String[]{"import java.util.*"}); // Converted List<String> to String[]

        Map<String, Object> result = jdbcTemplate.queryForMap(SELECT_SQL, "abc123");
        Assertions.assertEquals("abc123", result.get("hash"));
        Assertions.assertEquals("author1", result.get("author"));
    }

    @Test
    @Order(2)
    public void testReadCommit() {
        Map<String, Object> result = jdbcTemplate.queryForMap(SELECT_SQL, "abc123");
        Assertions.assertEquals("Initial commit", result.get("message"));
        Assertions.assertEquals("main", result.get("branch"));
    }

    @Test
    @Order(3)
    public void testUpdateCommit() {
        jdbcTemplate.update(UPDATE_SQL, "Updated commit message", 120, "abc123");
        Map<String, Object> result = jdbcTemplate.queryForMap(SELECT_SQL, "abc123");
        Assertions.assertEquals("Updated commit message", result.get("message"));
        Assertions.assertEquals(120, result.get("lines_added"));
    }

    @Test
    @Order(4)
    public void testDeleteCommit() {
        jdbcTemplate.update(DELETE_SQL, "abc123");
        List<Map<String, Object>> result = jdbcTemplate.query(SELECT_SQL, new Object[]{"abc123"}, (RowMapper<Map<String, Object>>) (rs, rowNum) -> Map.of(
                "hash", rs.getString("hash"),
                "author", rs.getString("author")
        ));
        Assertions.assertTrue(result.isEmpty(), "Commit with hash 'abc123' should have been deleted.");
    }
}
