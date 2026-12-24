package com.mrikso.anitube.app.network.response;

import java.util.List;
import java.util.Map;

public class TodayAnimesResponse {
    private String period;
    private String from_date;
    private String to_date;
    private int total;
    private Map<String, Map<String, List<TodayAnimeItemDto>>> releases_by_date;
    private String server_date;
    private String cache_generated;

    public String getPeriod() {
        return period;
    }

    public String getFromDate() {
        return from_date;
    }

    public String getToDate() {
        return to_date;
    }

    public int getTotal() {
        return total;
    }

    public Map<String, Map<String, List<TodayAnimeItemDto>>> getReleasesByDate() {
        return releases_by_date;
    }

    public String getServerDate() {
        return server_date;
    }

    public String getCacheGenerated() {
        return cache_generated;
    }
}
