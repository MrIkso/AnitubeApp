package com.mrikso.anitube.app.network.response;

import com.google.gson.annotations.SerializedName;

public class RemovedItem {

    @SerializedName("team")
    private String team;

    @SerializedName("type")
    private String type;

    public String getTeam() {
        return team;
    }

    public String getType() {
        return type;
    }
}