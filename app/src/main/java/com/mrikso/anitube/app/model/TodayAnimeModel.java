package com.mrikso.anitube.app.model;

import com.google.common.base.Objects;

public class TodayAnimeModel extends BaseAnimeModel {
    private String descriptionSeria;
    private String episode;
    private String type;
    private String time;
    private String date;
    private String timeAgo;
    private String description;

    public TodayAnimeModel(int animeId, String title, String posterUrl, String animeUrl) {
        super(animeId, title, posterUrl, animeUrl);
    }

    public String getDescriptionSeria() {
        return descriptionSeria;
    }

    public void setDescriptionSeria(String descriptionSeria) {
        this.descriptionSeria = descriptionSeria;
    }

    public String getEpisode() {
        return episode;
    }

    public void setEpisode(String episode) {
        this.episode = episode;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getTime() {
        return time;
    }

    public void setTime(String time) {
        this.time = time;
    }

    public String getDate() {
        return date;
    }

    public void setDate(String date) {
        this.date = date;
    }

    public String getTimeAgo() {
        return timeAgo;
    }

    public void setTimeAgo(String timeAgo) {
        this.timeAgo = timeAgo;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        TodayAnimeModel that = (TodayAnimeModel) o;
        return Objects.equal(descriptionSeria, that.descriptionSeria) && Objects.equal(episode, that.episode) && Objects.equal(type, that.type) && Objects.equal(time, that.time) && Objects.equal(date, that.date) && Objects.equal(timeAgo, that.timeAgo) && Objects.equal(description, that.description);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(super.hashCode(), descriptionSeria, episode, type, time, date, timeAgo, description);
    }
}
