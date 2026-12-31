package com.mrikso.anitube.app.model;

import com.google.common.base.Objects;

public class FranchiseModel extends BaseAnimeModel {
    private boolean isCurrent;
    private String type;
    private String episodes;
    private String releaseYear;
    private String duration;

    public FranchiseModel(int animeId, String title, String posterUrl, String animeUrl, boolean isCurrent) {
        super(animeId, title, posterUrl, animeUrl);
        this.isCurrent = isCurrent;
    }

    public boolean isCurrent() {
        return this.isCurrent;
    }

    public void setIsCurrent(boolean isCurrent) {
        this.isCurrent = isCurrent;
    }

    public String getEpisodes() {
        return this.episodes;
    }

    public void setEpisodes(String episodes) {
        this.episodes = episodes;
    }

    public String getReleaseYear() {
        return this.releaseYear;
    }

    public void setReleaseYear(String releaseYear) {
        this.releaseYear = releaseYear;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        FranchiseModel that = (FranchiseModel) o;
        return isCurrent == that.isCurrent && Objects.equal(type, that.type) && Objects.equal(episodes, that.episodes) && Objects.equal(releaseYear, that.releaseYear) && Objects.equal(duration, that.duration);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(super.hashCode(), isCurrent, type, episodes, releaseYear, duration);
    }
}
