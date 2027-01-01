package com.mrikso.anitube.app.model;

public class AtvOptionItem {
    public final String label;
    public final String value;
    public final boolean selected;

    public AtvOptionItem(String label, String value, boolean selected) {
        this.label = label;
        this.value = value;
        this.selected = selected;
    }
}
