package com.mrikso.anitube.app.model;

import com.google.common.base.Objects;

public class NotificationModel {
    private final String id;
    private final String title;
    private final String message;
    private final String date;
    private final String targetUrl;
    private final String avatarUrl;
    private boolean isRead;

    public NotificationModel(String id, String title, String message, String date, String targetUrl, String avatarUrl, boolean isRead) {
        this.id = id;
        this.title = title;
        this.message = message;
        this.date = date;
        this.targetUrl = targetUrl;
        this.avatarUrl = avatarUrl;
        this.isRead = isRead;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getMessage() {
        return message;
    }

    public String getDate() {
        return date;
    }

    public String getAnimeUrl() {
        return targetUrl;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotificationModel that = (NotificationModel) o;
        return isRead == that.isRead &&
                Objects.equal(id, that.id) &&
                Objects.equal(title, that.title) &&
                Objects.equal(message, that.message) &&
                Objects.equal(date, that.date) &&
                Objects.equal(targetUrl, that.targetUrl) &&
                Objects.equal(avatarUrl, that.avatarUrl);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id, title, message, date, targetUrl, avatarUrl, isRead);
    }
}
