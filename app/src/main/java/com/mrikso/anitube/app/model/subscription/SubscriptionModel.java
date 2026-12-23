package com.mrikso.anitube.app.model.subscription;

import com.google.common.base.Objects;

import java.util.List;

public class SubscriptionModel {
    private final int newsId;
    private final String title;
    private final String url;
    private final String posterUrl;
    private final List<SubscriptionBadge> badges;

    public SubscriptionModel(int newsId, String title, String url, String posterUrl, List<SubscriptionBadge> badges) {
        this.newsId = newsId;
        this.title = title;
        this.url = url;
        this.posterUrl = posterUrl;
        this.badges = badges;
    }

    public int getNewsId() {
        return newsId;
    }

    public String getTitle() {
        return title;
    }

    public String getAnimeUrl() {
        return url;
    }

    public String getPosterUrl() {
        return posterUrl;
    }

    public List<SubscriptionBadge> getBadges() {
        return badges;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SubscriptionModel that = (SubscriptionModel) o;
        return newsId == that.newsId &&
                Objects.equal(title, that.title) &&
                Objects.equal(url, that.url) &&
                Objects.equal(posterUrl, that.posterUrl) &&
                Objects.equal(badges, that.badges);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(newsId, title, url, posterUrl, badges);
    }

}
