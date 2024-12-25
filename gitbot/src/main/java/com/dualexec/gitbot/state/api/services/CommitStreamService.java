package com.dualexec.gitbot.state.api.services;

import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.Repository;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

public interface CommitStreamService {

    Stream<String> streamCommitIds(String repositoryId);

    Stream<Commit> streamCommits(String repositoryId);

}
