package com.mrikso.anitube.app.update;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;
import java.util.concurrent.TimeUnit;

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.ObservableEmitter;
import io.reactivex.rxjava3.core.Single;
import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/** Reads the latest release from GitHub and downloads its APK. */
class UpdateRepository {
    private static final String LATEST_RELEASE_URL = "https://api.github.com/repos/MrIkso/AnitubeApp/releases/latest";
    private static final String DIGEST_PREFIX = "sha256:";

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build();

    Single<ReleaseInfo> getLatestRelease() {
        return Single.create(emitter -> {
            Call call = client.newCall(new Request.Builder().url(LATEST_RELEASE_URL).build());
            emitter.setCancellable(call::cancel);
            try (Response response = call.execute()) {
                if (!response.isSuccessful()) throw new IOException("HTTP " + response.code());
                emitter.onSuccess(parseRelease(response.body().string()));
            } catch (Exception e) {
                // The error is expected if the screen was closed during the request.
                emitter.tryOnError(e);
            }
        });
    }

    static ReleaseInfo parseRelease(String json) throws JSONException, IOException {
        JSONObject release = new JSONObject(json);
        JSONArray assets = release.getJSONArray("assets");
        for (int i = 0; i < assets.length(); i++) {
            JSONObject asset = assets.getJSONObject(i);
            if (!asset.getString("name").endsWith(".apk")) continue;

            String digest = asset.isNull("digest") ? "" : asset.getString("digest");
            return new ReleaseInfo(
                    release.getString("tag_name"),
                    release.isNull("body") ? "" : release.getString("body"),
                    asset.getString("browser_download_url"),
                    asset.getLong("size"),
                    digest.startsWith(DIGEST_PREFIX) ? digest.substring(DIGEST_PREFIX.length()) : null);
        }
        throw new IOException("The latest release has no APK");
    }

    /** Emits the progress in percent and completes when the file is saved and checked. */
    Observable<Integer> download(ReleaseInfo release, File target) {
        return Observable.create(emitter -> {
            Call call = client.newCall(new Request.Builder().url(release.getApkUrl()).build());
            emitter.setCancellable(call::cancel);
            try (Response response = call.execute()) {
                if (!response.isSuccessful()) throw new IOException("HTTP " + response.code());
                save(response.body().byteStream(), release, target, emitter);
                emitter.onComplete();
            } catch (Exception e) {
                target.delete();
                // The error is expected if the download was cancelled.
                emitter.tryOnError(e);
            }
        });
    }

    private static void save(InputStream input, ReleaseInfo release, File target, ObservableEmitter<Integer> emitter)
            throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        long saved = 0;
        int lastPercent = -1;
        try (OutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            for (int count = input.read(buffer); count != -1; count = input.read(buffer)) {
                output.write(buffer, 0, count);
                digest.update(buffer, 0, count);
                saved += count;
                int percent = (int) (saved * 100 / release.getApkSize());
                if (percent != lastPercent) {
                    lastPercent = percent;
                    emitter.onNext(percent);
                }
            }
        }
        if (saved != release.getApkSize()) throw new IOException("The file is incomplete");
        if (release.getApkSha256() != null && !release.getApkSha256().equalsIgnoreCase(toHex(digest.digest()))) {
            throw new IOException("The checksum does not match");
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder hex = new StringBuilder();
        for (byte value : bytes) {
            hex.append(String.format("%02x", value));
        }
        return hex.toString();
    }
}