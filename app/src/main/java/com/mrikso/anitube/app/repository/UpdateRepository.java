package com.mrikso.anitube.app.repository;

import com.blankj.utilcode.util.ConvertUtils;
import com.mrikso.anitube.app.network.GithubApi;
import com.mrikso.anitube.app.network.response.ReleaseResponse;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.MessageDigest;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.core.ObservableEmitter;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.HttpException;
import retrofit2.Response;

public class UpdateRepository {

    private final GithubApi githubApi;

    @Inject
    public UpdateRepository(GithubApi githubApi) {
        this.githubApi = githubApi;
    }

    public Single<ReleaseResponse> getLatestRelease() {
        return githubApi.getLatestRelease().subscribeOn(Schedulers.io());
    }

    /** Emits the progress in percent and completes when the file is saved and checked. */
    public Observable<Integer> download(ReleaseResponse.Asset apk, File target) {
        return Observable.<Integer>create(emitter -> {
            Call<ResponseBody> call = githubApi.downloadFile(apk.getUrl());
            emitter.setCancellable(call::cancel);
            try {
                Response<ResponseBody> response = call.execute();
                if (!response.isSuccessful()) throw new HttpException(response);
                try (ResponseBody body = response.body()) {
                    save(body.byteStream(), apk, target, emitter);
                }
                emitter.onComplete();
            } catch (Exception e) {
                target.delete();
                // onError would crash the app if the download was cancelled
                emitter.tryOnError(e);
            }
        }).subscribeOn(Schedulers.io());
    }

    public Single<Boolean> isValidApk(ReleaseResponse.Asset apk, File file) {
        return Single.fromCallable(() -> {
            if (file == null || !file.isFile() || file.length() <= 0)
                return false;
            if (apk.getSize() > 0 && file.length() != apk.getSize())
                return false;
            String digest = apk.getDigest();
            if (digest != null && digest.startsWith("sha256:")) {
                MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
                try (InputStream input = new java.io.FileInputStream(file)) {
                    byte[] buffer = new byte[64 * 1024];
                    int count;
                    while ((count = input.read(buffer)) != -1) {
                        sha256.update(buffer, 0, count);
                    }
                }
                return digest.equalsIgnoreCase(
                        "sha256:" + ConvertUtils.bytes2HexString(sha256.digest()));
            }
            // No digest in the release: a size match is the best we can verify.
            return apk.getSize() > 0;
        }).subscribeOn(Schedulers.io());
    }

    private void save(InputStream input, ReleaseResponse.Asset apk, File target, ObservableEmitter<Integer> emitter)
            throws Exception {
        MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
        long saved = 0;
        int lastPercent = -1;
        try (OutputStream output = new FileOutputStream(target)) {
            byte[] buffer = new byte[64 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                output.write(buffer, 0, count);
                sha256.update(buffer, 0, count);
                saved += count;
                int percent = (int) (saved * 100 / apk.getSize());
                if (percent != lastPercent) {
                    lastPercent = percent;
                    emitter.onNext(percent);
                }
            }
        }
        if (saved != apk.getSize()) throw new IOException("The file is incomplete");

        String digest = apk.getDigest();
        if (digest != null && digest.startsWith("sha256:")
                && !digest.equalsIgnoreCase("sha256:" + ConvertUtils.bytes2HexString(sha256.digest()))) {
            throw new IOException("The checksum does not match");
        }
    }
}
