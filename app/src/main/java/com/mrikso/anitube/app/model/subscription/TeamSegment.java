package com.mrikso.anitube.app.model.subscription;

import com.google.common.base.Objects;

public class TeamSegment {
    private final String value;
    private final String label;
    private boolean active;

    public TeamSegment(String value, String label, boolean active) {
        this.value = value;
        this.label = label;
        this.active = active;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TeamSegment that = (TeamSegment) o;
        return active == that.active && Objects.equal(value, that.value) && Objects.equal(label, that.label);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(value, label, active);
    }
}
