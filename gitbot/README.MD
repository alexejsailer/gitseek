CREATE USER gitbot WITH PASSWORD 'crategitbotdb';

GRANT ALL PRIVILEGES ON SCHEMA doc TO gitbot;

-- 2. Create the commits table
CREATE TABLE doc.commits (
hash VARCHAR(255) PRIMARY KEY,             -- Primary key for commits
project_name VARCHAR(255),                 -- Project name
url VARCHAR(255),                          -- URL associated with the commit
stars INT DEFAULT 0,                       -- Number of stars
time BIGINT NOT NULL,                      -- Commit timestamp
formated_time VARCHAR(255),                -- Formatted time
iso_formatted_date_time TIMESTAMP,
author VARCHAR(255),                       -- Author of the commit
message TEXT,                              -- Commit message
branch VARCHAR(255),                       -- Branch associated with the commit
files_touched INT DEFAULT 0,               -- Number of files touched
main_language_files_touched INT DEFAULT 0, -- Number of files of the main language touched
lines_added INT DEFAULT 0,                 -- Number of lines added
lines_removed INT DEFAULT 0,               -- Number of lines removed
files_added INT DEFAULT 0,                 -- Number of files added
files_modified INT DEFAULT 0,              -- Number of files modified
files_deleted INT DEFAULT 0,               -- Number of files deleted
files_renamed INT DEFAULT 0,               -- Number of files renamed
files_copied INT DEFAULT 0,                -- Number of files copied
message_token_list ARRAY(TEXT),            -- List of tokens from the commit message
diff_added_list ARRAY(TEXT),               -- List of additions in the diff
diff_removed_list ARRAY(TEXT),             -- List of removals in the diff
diff_topic_list ARRAY(TEXT),               -- Topics from the diff
file_names_list ARRAY(TEXT),               -- List of filenames touched in the commit
diff_added_import_list ARRAY(TEXT)         -- List of added imports in the diff
);