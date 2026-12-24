package com.mrikso.anitube.app.network.response;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class NotificationResponse {

    @SerializedName("status")
    private Object status;

    @SerializedName("notice_count")
    private Integer noticeCount;

    @SerializedName("notice_list")
    private String noticeList;

    @SerializedName("error")
    private String error;

    @SerializedName("removed")
    private List<RemovedItem> removed;

    @SerializedName("team")
    private String team;

    @SerializedName("value")
    private String value;

    @SerializedName("html")
    private String html;

    public boolean isStatus() {
        return status != null && status instanceof Boolean;
    }

    @Nullable
    public String getStatus() {
        if (status != null) {
            if (status instanceof String) {
                return (String) status;
            }
        }
        return null;
    }

    public int getNoticeCount() {
        return noticeCount != null ? noticeCount : 0;
    }

    public String getNoticeList() {
        return noticeList;
    }

    public String getError() {
        return error;
    }

    public List<RemovedItem> getRemoved() {
        return removed;
    }

    public String getTeam() {
        return team;
    }

    public String getValue() {
        return value;
    }

    public String getHtml() {
        return html;
    }
}
