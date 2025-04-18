package com.dualexec.gitbot.state.api.services.db;

import com.dualexec.gitbot.state.dto.Commit;
import com.dualexec.gitbot.state.dto.TimeRange;

import java.util.List;
import java.util.Map;

public interface CrateDbService {

    Map<String, List<Commit>> getCommitsGroupedByDay(String month);

    Map<String, Integer> getCommitsCountGroupedByDay(String month);

    List<Commit> getAllCommits();

    List<Commit> getCommitsForTimeRangeAndProjects(TimeRange timeRange, List<String> projectNames);

    List<Commit> getCommitsForTimeRange(TimeRange timeRange);
}
