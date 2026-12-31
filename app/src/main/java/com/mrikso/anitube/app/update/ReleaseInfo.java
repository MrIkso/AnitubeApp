package com.mrikso.anitube.app.update;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** A published release with an APK. */
public class ReleaseInfo {
    private final String version;
    private final String notes;
    private final String apkUrl;
    private final long apkSize;
    private final String apkSha256;

    public ReleaseInfo(@NonNull String version, @NonNull String notes, @NonNull String apkUrl, long apkSize, @Nullable String apkSha256) {
        this.version = version;
        this.notes = notes;
        this.apkUrl = apkUrl;
        this.apkSize = apkSize;
        this.apkSha256 = apkSha256;
    }

    @NonNull
    public String getVersion() {
        return version;
    }

    @NonNull
    public String getNotes() {
        return notes;
    }

    @NonNull
    public String getApkUrl() {
        return apkUrl;
    }

    public long getApkSize() {
        return apkSize;
    }

    /** GitHub does not give a digest for old releases. */
    @Nullable
    public String getApkSha256() {
        return apkSha256;
    }
}