package com.dualexec.gitbot.state.service;

import com.dualexec.gitbot.state.dto.Commit;

import java.io.IOException;
import java.util.stream.Stream;

public interface GitService {

    Stream<Commit> getCommitsDaysAgo(String repositoryId, Integer daysAgo, boolean fetch, String branch) throws IOException;

}
