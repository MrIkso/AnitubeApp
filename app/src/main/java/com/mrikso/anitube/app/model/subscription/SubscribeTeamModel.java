package com.mrikso.anitube.app.model.subscription;

import com.google.common.base.Objects;

import java.util.List;

public class SubscribeTeamModel {
    private final String teamName;
    private final List<TeamSegment> segments;

    public SubscribeTeamModel(String teamName, List<TeamSegment> segments) {
        this.teamName = teamName;
        this.segments = segments;
    }

    public String getTeamName() {
        return teamName;
    }

    public List<TeamSegment> getSegments() {
        return segments;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SubscribeTeamModel that = (SubscribeTeamModel) o;
        return Objects.equal(teamName, that.teamName) && Objects.equal(segments, that.segments);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(teamName, segments);
    }

}
