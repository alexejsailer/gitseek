package com.dualexec.gitbot.state.dto;

public enum TimeRange {

    LAST_90_DAYS("90 days"),
    LAST_30_DAYS("30 days"),
    LAST_14_DAYS("14 days"),   // two weeks
    LAST_7_DAYS("7 days"),
    LAST_3_DAYS("3 days"),
    LAST_24_HOURS("24 hours"),
    LAST_12_HOURS("12 hours"),
    LAST_6_HOURS("6 hours"),
    LAST_3_HOURS("3 hours"),
    LAST_1_HOUR("1 hour"),
    LAST_30_MINUTES("30 minutes");

    private final String interval;

    TimeRange(String interval) {
        this.interval = interval;
    }

    public String getInterval() {
        return interval;
    }
}
