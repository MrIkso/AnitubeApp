package com.mrikso.anitube.app.network.response;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.util.List;

public class ReleaseResponse {

    @SerializedName("tag_name")
    private String version;

    @SerializedName("body")
    private String notes;

    @SerializedName("assets")
    private List<Asset> assets;

    public String getVersion() {
        return version;
    }

    public String getNotes() {
        return notes == null ? "" : notes;
    }

    @Nullable
    public Asset getApk() {
        if (assets == null) return null;
        for (Asset asset : assets) {
            if (asset.name.endsWith(".apk")) return asset;
        }
        return null;
    }

    public static class Asset {

        @SerializedName("name")
        private String name;

        @SerializedName("browser_download_url")
        private String url;

        @SerializedName("size")
        private long size;

        // "sha256:<hex>", null for old releases
        @SerializedName("digest")
        private String digest;

        public String getUrl() {
            return url;
        }

        public long getSize() {
            return size;
        }

        @Nullable
        public String getDigest() {
            return digest;
        }
    }
}
