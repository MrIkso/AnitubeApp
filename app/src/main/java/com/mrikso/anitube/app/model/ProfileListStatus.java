package com.mrikso.anitube.app.model;

import java.util.Objects;

public class ProfileListStatus {
    public static final String TYPE_WATCH = "watch";
    public static final String TYPE_WILL = "will";
    public static final String TYPE_SEEN = "seen";
    public static final String TYPE_PONED = "poned";
    public static final String TYPE_ABAND = "aband";

    private final String key;
    private final String title;
    private final int count;
    private final int percent;
    private final String url;

    public ProfileListStatus(String key, String title, int count, int percent, String url) {
        this.key = key;
        this.title = title;
        this.count = count;
        this.percent = percent;
        this.url = url;
    }

    public String getKey() {
        return key;
    }

    public String getTitle() {
        return title;
    }

    public int getCount() {
        return count;
    }

    public int getPercent() {
        return percent;
    }

    public String getUrl() {
        return url;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ProfileListStatus)) return false;
        ProfileListStatus that = (ProfileListStatus) o;
        return count == that.count
                && percent == that.percent
                && Objects.equals(key, that.key)
                && Objects.equals(title, that.title)
                && Objects.equals(url, that.url);
    }

    @Override
    public int hashCode() {
        return Objects.hash(key, title, count, percent, url);
    }
}
