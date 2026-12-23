package com.mrikso.anitube.app.model.subscription;

import com.google.common.base.Objects;

public class SubscriptionBadge {
    private final String team;
    private final String type;
    private final String label;

    public SubscriptionBadge(String team, String type, String label) {
        this.team = team;
        this.type = type;
        this.label = label;
    }

    public String getTeam() {
        return team;
    }

    public String getType() {
        return type;
    }

    public String getLabel() {
        return label;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SubscriptionBadge that = (SubscriptionBadge) o;
        return Objects.equal(team, that.team) &&
                Objects.equal(type, that.type) &&
                Objects.equal(label, that.label);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(team, type, label);
    }
}
