package com.mrikso.anitube.app.network.response;

public class TodayAnimeItemDto {
    private int id;
    private String title;
    private String dseria;
    private String episode;
    private String alt_name;
    private String type;
    private String poster;
    private String time;
    private String date;
    private String time_ago;
    private String description;

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDseria() {
        return dseria;
    }

    public String getEpisode() {
        return episode;
    }

    public String getAlt_name() {
        return alt_name;
    }

    public String getType() {
        return type;
    }

    public String getPoster() {
        return poster;
    }

    public String getTime() {
        return time;
    }

    public String getDate() {
        return date;
    }

    public String getTimeAgo() {
        return time_ago;
    }

    public String getDescription() {
        return description;
    }
}
