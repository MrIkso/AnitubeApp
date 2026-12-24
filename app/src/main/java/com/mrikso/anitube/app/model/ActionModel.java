package com.mrikso.anitube.app.model;

import androidx.annotation.ColorInt;
import androidx.annotation.StringRes;

import com.google.common.base.Objects;

public class ActionModel {
    private final int type;

    @StringRes
    private final int name;

    @ColorInt
    private final int colorBg;

    public ActionModel(int type, @StringRes int name, @ColorInt int colorBg) {
        this.type = type;
        this.name = name;
        this.colorBg = colorBg;
    }

    public int getType() {
        return this.type;
    }

    @StringRes
    public int getName() {
        return this.name;
    }

    @ColorInt
    public int getColorBg() {
        return this.colorBg;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ActionModel that = (ActionModel) o;
        return type == that.type && name == that.name && Objects.equal(colorBg, that.colorBg);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(type, name, colorBg);
    }
}
