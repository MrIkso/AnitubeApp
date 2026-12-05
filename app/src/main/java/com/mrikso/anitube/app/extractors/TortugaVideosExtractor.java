package com.mrikso.anitube.app.extractors;

import android.util.Base64;

import androidx.core.util.Pair;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.model.VideoLinksModel;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.utils.ParserUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import io.lindstrom.m3u8.model.MultivariantPlaylist;
import io.lindstrom.m3u8.model.Variant;
import io.lindstrom.m3u8.parser.MultivariantPlaylistParser;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;
import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class TortugaVideosExtractor extends BaseVideoLinkExtracror {
    private final String TAG = "TortugaVideosExtractor";
    private final String PLAYER_JS_PATTERN = "file:\\s*\"([^\"]*|\\d+|\\{[^}]*\\})\"";
    private final MultivariantPlaylistParser masterPlaylistParser = new MultivariantPlaylistParser();

    public TortugaVideosExtractor(String url, OkHttpClient client) {
        super(url, client);
    }

    private VideoLinksModel getModel(String masterU3u8, String masterPlayListUrl) throws IOException {
        Map<String, String> qualitiesMap = new HashMap<>();
        VideoLinksModel model = new VideoLinksModel(masterPlayListUrl);
        MultivariantPlaylist masterPlayList = masterPlaylistParser.readPlaylist(masterU3u8);
        //Log.i(TAG, "start parse playlist");
        //Log.i(TAG, masterPlayList.toString());
        for (Variant variant : masterPlayList.variants()) {
            String uri = variant.uri();

            Pattern pattern = Pattern.compile("/(\\d+)/");
            Matcher matcher = pattern.matcher(uri);

            if (matcher.find()) {
                String resolution = matcher.group(1);
                if (!uri.startsWith("https://")) {
                    uri = model.getIfRameUrl().replaceAll("playlist.m3u8|index.m3u8", variant.uri().replaceFirst("./", ""));
                }
                //Log.i(TAG, " " + resolution + "=>" + uri);
                qualitiesMap.put(ParserUtils.standardizeQuality(resolution), uri);
            } else {
                qualitiesMap.put("AUTO", model.getIfRameUrl());
            }

            /*if(uri.startsWith("./")) {
                 newUri = playerJs.getFile().replace("playlist.m3u8", variant.uri().replaceFirst("./", ""));
            }
            else {
                newUri = uri;
            }
            Optional<Resolution> resolutionOptional =  variant.resolution();
            if(resolutionOptional.isPresent()){
                qualitiesMap.put(ParserUtils.standardizeQuality(String.valueOf(resolutionOptional.get().height())), newUri);
            }
            else {
                qualitiesMap.put("AUTO", newUri);
            }*/

        }
        model.setHeaders(Collections.singletonMap("User-Agent", ApiClient.DESKTOP_USER_AGENT));
        model.setLinksQuality(qualitiesMap);
        if (!qualitiesMap.isEmpty()) {
            model.setDefaultQuality(qualitiesMap.keySet().stream().findFirst().get());
        }
        //model.setSubtileUrl(playerJs.getSubtitle());
        return model;
    }

    private Single<Pair<String, String>> downloadManifest() {
        return Single.create(emitter -> {
            String newPlayerUrl = getUrl().replaceAll("https://tortuga\\.[a-z]{2,3}/vod/(\\d+\\w*)", "https://tortuga.tw/vod/$1");
            Request request1 = new Request.Builder().url(newPlayerUrl).get().build();
            Call call1 = client.newCall(request1);
            emitter.setCancellable(call1::cancel);

            try {
                try (Response resp1 = call1.execute()) {
                    if (!resp1.isSuccessful() || resp1.body() == null) {
                        if (!emitter.isDisposed()) {
                            emitter.tryOnError(new IOException("Failed to download tortuga page"));
                        }
                        return;
                    }
                    String page = resp1.body().string();
                    String masterPlaylistUrlEnc = ParserUtils.getMatcherResult(PLAYER_JS_PATTERN, page, 1);
                    String masterPlaylistUrl = decryptUrl(masterPlaylistUrlEnc);

                    Request request2 = new Request.Builder().url(masterPlaylistUrl).get().build();
                    Call call2 = client.newCall(request2);
                    emitter.setCancellable(call2::cancel);

                    try (Response resp2 = call2.execute()) {
                        if (!resp2.isSuccessful() || resp2.body() == null) {
                            if (!emitter.isDisposed()) {
                                emitter.tryOnError(new IOException("Failed to download master playlist"));
                            }
                            return;
                        }
                        String masterPlaylist = resp2.body().string();
                        if (!emitter.isDisposed()) {
                            emitter.onSuccess(new Pair<>(masterPlaylist, masterPlaylistUrl));
                        }
                    }
                }
            } catch (Exception ex) {
                if (!emitter.isDisposed()) {
                    emitter.tryOnError(ex);
                }
            }
        });
    }

    @Override
    public Single<Pair<LoadState, VideoLinksModel>> parse() {
        return downloadManifest()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .map(v -> new Pair<>(LoadState.DONE, getModel(v.first, v.second)));
    }

    private static String decryptUrl(String base64Input) {
        if (Strings.isNullOrEmpty(base64Input))
            return "";

        if (base64Input.endsWith("==")) {
            base64Input = base64Input.replaceAll("==", "");
        }
        byte[] bytes;
        try {
            bytes = Base64.decode(base64Input, Base64.NO_WRAP | Base64.NO_PADDING);
        } catch (Exception e) {
            return base64Input;
        }

        if (bytes.length < 2)
            return base64Input;

        // xor decoder
        // first byte a seed, alg out[i-1] = in[i] ^ ((seed + 7*(i-1) + 13) % 256)
        int seed = bytes[0] & 0xFF;
        byte[] out = new byte[bytes.length - 1];
        for (int i = 1; i < bytes.length; i++) {
            int key = (seed + 7 * (i - 1) + 13) % 256;
            out[i - 1] = (byte) ((bytes[i] & 0xFF) ^ key);
        }
        return new String(out, StandardCharsets.UTF_8);
    }
}
