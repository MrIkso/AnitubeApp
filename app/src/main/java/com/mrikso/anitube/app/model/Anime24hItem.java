package com.mrikso.anitube.app.model;

import com.google.common.base.Objects;

public class Anime24hItem {
    public static final int TYPE_HEADER = 0;
    public static final int TYPE_ANIME = 1;

    private final int type;
    private String headerTitle;
    private TodayAnimeModel animeModel;

    public Anime24hItem(String headerTitle) {
        this.type = TYPE_HEADER;
        this.headerTitle = headerTitle;
    }

    public Anime24hItem(TodayAnimeModel animeModel) {
        this.type = TYPE_ANIME;
        this.animeModel = animeModel;
    }

    public int getType() {
        return type;
    }

    public String getHeaderTitle() {
        return headerTitle;
    }

    public TodayAnimeModel getAnimeModel() {
        return animeModel;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Anime24hItem that = (Anime24hItem) o;
        if (type != that.type) return false;
        if (type == TYPE_HEADER) {
            return Objects.equal(headerTitle, that.headerTitle);
        } else {
            return Objects.equal(animeModel, that.animeModel);
        }
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(type, headerTitle, animeModel);
    }
}
