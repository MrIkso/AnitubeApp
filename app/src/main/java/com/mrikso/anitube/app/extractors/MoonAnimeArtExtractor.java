package com.mrikso.anitube.app.extractors;

import android.util.Base64;
import android.util.Log;

import androidx.core.util.Pair;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.extractors.model.MoonPlayerPageData;
import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.model.VideoLinksModel;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.utils.ParserUtils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import io.lindstrom.m3u8.model.MultivariantPlaylist;
import io.lindstrom.m3u8.model.Resolution;
import io.lindstrom.m3u8.model.Variant;
import io.lindstrom.m3u8.parser.MultivariantPlaylistParser;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;
import okhttp3.Call;
import okhttp3.Headers;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class MoonAnimeArtExtractor extends BaseVideoLinkExtracror {

    private final String TAG = "MoonAnimeArtExtractor";

    private static final String RAW_VIDEO_PATTERN = "(?:var|let|const)\\s+rawVideo\\s*=\\s*[\"']([^\"']+)[\"']";
    private static final String ATOB_PAYLOAD_PATTERN = "atob\\([\"']([A-Za-z0-9+/=]+)[\"']\\)";
    private static final String FUNC_CALL_PATTERN = "([a-zA-Z0-9_$]+)\\([\"']([A-Za-z0-9+/=]+)[\"']\\)";
    private static final String DYNAMIC_KEY_PATTERN = "(?:var|let|const)\\s+\\w+\\s*=\\s*[\"'](.*?)[\"']";
    private static final String OCTET_STREAM_SCRIPT_SELECTOR = "script[type=application/octet-stream]";
    private static final String SLICE_OFFSETS_PATTERN = "\\.slice\\((\\d{2,6}),\\s*(\\d{2,6})\\)";
    private static final String XOR_CONSTANT_PATTERN = "atob\\([\"']([A-Za-z0-9+/=]{40,48})[\"']\\)";
    private static final int AES_KEY_SIZE = 32;
    private static final int GCM_IV_SIZE = 12;
    private static final int GCM_TAG_BITS = 128;

    private final MultivariantPlaylistParser masterPlaylistParser = new MultivariantPlaylistParser();

    private final Map<String, String> HEADERS;

    public MoonAnimeArtExtractor(String url, OkHttpClient client) {
        super(url, client);
        HttpUrl httpUrl = HttpUrl.parse(url);
        String origin = httpUrl != null
                ? httpUrl.scheme() + "://" + httpUrl.host()
                : "https://moonanime.art";
        HEADERS = Map.of("User-Agent", ApiClient.DESKTOP_USER_AGENT,
                "Accept", "*/*",
                "accept-language", "uk;q=0.9,en-US;q=0.8,en;q=0.7",
                "Referer", origin + "/",
                "origin", origin);
    }

    @Override
    public Single<Pair<LoadState, VideoLinksModel>> parse() {
        return downloadManifest()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .map(v -> new Pair<>(LoadState.DONE, getModel(v.first, v.second)))
                .onErrorReturn(v -> new Pair<>(LoadState.ERROR, new VideoLinksModel(getUrl())));
    }

    private VideoLinksModel getModel(String masterU3u8, String rawVideoUrl) throws IOException {
        Map<String, String> qualitiesMap = new HashMap<>();
        VideoLinksModel model = new VideoLinksModel(rawVideoUrl);
        MultivariantPlaylist masterPlayList = masterPlaylistParser.readPlaylist(masterU3u8);
        String highestQuality = "1080p";
        for (Variant variant : masterPlayList.variants()) {
            String newUri = variant.uri();

            Optional<Resolution> resolutionOptional = variant.resolution();
            if (resolutionOptional.isPresent()) {
                String resStr = String.valueOf(resolutionOptional.get().height());
                String stdRes = ParserUtils.standardizeQuality(resStr);
                qualitiesMap.put(stdRes, newUri);
                highestQuality = stdRes;
            } else {
                qualitiesMap.put("AUTO", rawVideoUrl);
            }
        }
        model.setHeaders(HEADERS);
        if (!qualitiesMap.isEmpty()) {
            model.setLinksQuality(qualitiesMap);
            model.setDefaultQuality(highestQuality);
        } else {
            model.setSingleDirectUrl(rawVideoUrl);
        }
        return model;
    }

    private Single<Pair<String, String>> downloadManifest() {
        return Single.create(emitter -> {
            Request request1 = new Request.Builder()
                    .url(getUrl())
                    .headers(Headers.of(HEADERS))
                    .get()
                    .build();
            Call call1 = client.newCall(request1);
            emitter.setCancellable(call1::cancel);

            try (Response pageResponse = call1.execute()) {
                if (!pageResponse.isSuccessful() || pageResponse.body() == null) {
                    if (!emitter.isDisposed()) {
                        emitter.tryOnError(new Exception("moonanime player page isn`t downloaded"));
                    }
                    return;
                }
                String playerPage = pageResponse.body().string();
                // Log.d(TAG, playerPage);

                // whole parsing + decryption pipeline lives here
                MoonPlayerPageData pageData = decryptPage(playerPage);
                String rawVideo = pageData.rawVideoUrl;
                // Log.d(TAG, "aesKey=" + pageData.aesKeyHex + " func=" + pageData.funcName
                //         + " key=" + pageData.dynamicKey);
                // Log.d(TAG, pageData.cleanedScript);

                Request masterPlaylistRequest = new Request.Builder()
                        .url(rawVideo)
                        .headers(Headers.of(HEADERS))
                        .get()
                        .build();
                Call call2 = client.newCall(masterPlaylistRequest);
                emitter.setCancellable(call2::cancel);

                try (Response response = call2.execute()) {
                    if (!response.isSuccessful() || response.body() == null) {
                        if (!emitter.isDisposed()) {
                            emitter.tryOnError(new Throwable("masterPlaylist response is unsuccessful or body is null"));
                        }
                        return;
                    }
                    String masterPlaylist = response.body().string();
                    if (Strings.isNullOrEmpty(masterPlaylist)) {
                        if (!emitter.isDisposed()) {
                            emitter.tryOnError(new Throwable("masterPlaylist is null or empty"));
                        }
                        return;
                    }
                    if (!emitter.isDisposed()) {
                        emitter.onSuccess(new Pair<>(masterPlaylist, rawVideo));
                    }
                }
            } catch (Exception exception) {
                if (!emitter.isDisposed()) {
                    emitter.tryOnError(exception);
                }
            }
        });
    }


    private MoonPlayerPageData decryptPage(String playerPage) throws Exception {
        String html = playerPage;
        String blobBase64 = "";
        int offsetA = 0, offsetB = 0;
        String xorConstantBase64 = "";
        String aesKeyHex = "";

        // AES-GCM self-decrypting page
        Element bodyElement = Jsoup.parse(playerPage).body();
        if (bodyElement != null && !bodyElement.select(OCTET_STREAM_SCRIPT_SELECTOR).isEmpty()) {
            Element octetScript = bodyElement.select(OCTET_STREAM_SCRIPT_SELECTOR).first();
            blobBase64 = octetScript.html().trim();

            // bootstrap script: slice offsets + masking constant
            Matcher sliceMatcher = Pattern.compile(SLICE_OFFSETS_PATTERN).matcher(playerPage);
            if (!sliceMatcher.find()) {
                throw new Exception("Slice offsets for AES key not found in bootstrap script");
            }
            offsetA = Integer.parseInt(sliceMatcher.group(1));
            offsetB = Integer.parseInt(sliceMatcher.group(2));
            Matcher constMatcher = Pattern.compile(XOR_CONSTANT_PATTERN).matcher(playerPage);
            if (!constMatcher.find()) {
                throw new Exception("AES key XOR constant not found in bootstrap script");
            }
            xorConstantBase64 = constMatcher.group(1);

            byte[] htmlBytes = decryptOuterPage(blobBase64, offsetA, offsetB, xorConstantBase64);
            aesKeyHex = bytesToHex(computeAesKey(Base64.decode(blobBase64, Base64.DEFAULT),
                    offsetA, offsetB, Base64.decode(xorConstantBase64, Base64.DEFAULT)));
            html = new String(htmlBytes, StandardCharsets.UTF_8);
            // Log.d(TAG, html);
        }


        Element targetScript = null;
        String jsTextCode = null;
        String scriptBase64 = null;
        Element searchRoot = Jsoup.parse(html).body();
        if (searchRoot == null) {
            throw new Exception("Decrypted player page has no body");
        }
        Pattern payloadPattern = Pattern.compile(ATOB_PAYLOAD_PATTERN);
        for (Element script : searchRoot.getElementsByTag("script")) {
            Matcher m = payloadPattern.matcher(script.html());
            if (m.find()) {
                targetScript = script;
                jsTextCode = script.html();
                scriptBase64 = m.group(1);
                break;
            }
        }
        if (targetScript == null || Strings.isNullOrEmpty(scriptBase64)) {
            throw new Exception("Encrypted PlayerJS script not found");
        }

        // accumulator byte + 32-byte rolling key XOR chain
        String decryptedScript = decryptPlayerJsScript(scriptBase64);
        if (Strings.isNullOrEmpty(decryptedScript)) {
            throw new Exception("Failed to decrypt PlayerJS script");
        }
        // Log.d(TAG, decryptedScript);

        // link-decryption function + dynamic key
        Matcher funcMatcher = Pattern.compile(FUNC_CALL_PATTERN).matcher(decryptedScript);
        if (!funcMatcher.find()) {
            throw new Exception("Decryption link function script not found on PlayerJS script");
        }
        String funcName = funcMatcher.group(1);

        String bodyRegex = "function " + funcName + "\\(e\\)\\{(.*?)\\}";
        String funcBody = ParserUtils.getMatcherResult(bodyRegex, decryptedScript, 1);
        String dynamicKey = ParserUtils.getMatcherResult(DYNAMIC_KEY_PATTERN, funcBody, 1);
        if (Strings.isNullOrEmpty(dynamicKey)) {
            throw new Exception("Dynamic key not found in function " + funcName);
        }

        // inline-decrypt every funcName("base64") call inside the script
        String dynamicCallRegex = funcName + "\\([\"']([A-Za-z0-9+/=]+)[\"']\\)";
        Pattern dataPattern = Pattern.compile(dynamicCallRegex);
        Matcher dataMatcher = dataPattern.matcher(decryptedScript);
        StringBuffer sb = new StringBuffer();

        while (dataMatcher.find()) {
            String encryptedValue = dataMatcher.group(1);
            String decryptedValue = decryptLinks(encryptedValue, dynamicKey);
            dataMatcher.appendReplacement(sb, Matcher.quoteReplacement("\"" + decryptedValue + "\""));
        }
        dataMatcher.appendTail(sb);
        String cleanedScript = sb.toString();

        // extract rawVideo URL from the cleaned script
        String rawVideo = ParserUtils.getMatcherResult(RAW_VIDEO_PATTERN, cleanedScript, 1);
        if (Strings.isNullOrEmpty(rawVideo)) {
            throw new Exception("rawVideo URL not found in script");
        }

        return new MoonPlayerPageData(blobBase64, offsetA, offsetB, xorConstantBase64, aesKeyHex,
                html, scriptBase64, decryptedScript, funcName, dynamicKey, cleanedScript, rawVideo);
    }

    // Layer 1: AES-256-GCM + zlib inflate of the octet-stream blob.
    private byte[] decryptOuterPage(String blobBase64, int offsetA, int offsetB, String xorConstantBase64)
            throws Exception {
        byte[] blob = Base64.decode(blobBase64, Base64.DEFAULT);
        if (blob.length <= offsetB || offsetB - offsetA != AES_KEY_SIZE) {
            throw new Exception("Invalid blob size or slice offsets: len=" + blob.length
                    + " slice=" + offsetA + ".." + offsetB);
        }
        byte[] aesKey = computeAesKey(blob, offsetA, offsetB,
                Base64.decode(xorConstantBase64, Base64.DEFAULT));

        // remove the key bytes from the blob: rest = blob[0:offsetA] + blob[offsetB:]
        byte[] rest = new byte[blob.length - AES_KEY_SIZE];
        System.arraycopy(blob, 0, rest, 0, offsetA);
        System.arraycopy(blob, offsetB, rest, offsetA, blob.length - offsetB);

        if (rest.length <= GCM_IV_SIZE) {
            throw new Exception("Encrypted payload is too short");
        }
        byte[] iv = new byte[GCM_IV_SIZE];
        System.arraycopy(rest, 0, iv, 0, GCM_IV_SIZE);
        byte[] cipherAndTag = new byte[rest.length - GCM_IV_SIZE];
        System.arraycopy(rest, GCM_IV_SIZE, cipherAndTag, 0, cipherAndTag.length);

        // WebCrypto AES-GCM output = ciphertext + 16-byte auth tag; Java verifies the tag itself
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        SecretKey key = new SecretKeySpec(aesKey, "AES");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        byte[] compressed;
        try {
            compressed = cipher.doFinal(cipherAndTag);
        } catch (Exception e) {
            throw new Exception("AES-GCM decryption failed (wrong key or corrupted data)", e);
        }
        return zlibInflate(compressed);
    }

    // AES key = blob[offsetA:offsetB] XOR base64 constant (32 bytes each)
    private byte[] computeAesKey(byte[] blob, int offsetA, int offsetB, byte[] xorConstant) {
        if (xorConstant.length != AES_KEY_SIZE) {
            throw new IllegalArgumentException("XOR constant must be 32 bytes");
        }
        byte[] key = new byte[AES_KEY_SIZE];
        for (int i = 0; i < AES_KEY_SIZE; i++) {
            key[i] = (byte) (blob[offsetA + i] ^ xorConstant[i]);
        }
        return key;
    }

    private byte[] zlibInflate(byte[] data) throws Exception {
        Inflater inflater = new Inflater();
        try {
            inflater.setInput(data);
            ByteArrayOutputStream out = new ByteArrayOutputStream(data.length * 2);
            byte[] buf = new byte[8192];
            while (!inflater.finished()) {
                int n = inflater.inflate(buf);
                if (n == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) {
                        throw new IOException("Truncated or invalid deflate stream");
                    }
                }
                out.write(buf, 0, n);
            }
            return out.toByteArray();
        } finally {
            inflater.end();
        }
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02x", b));
        }
        return sb.toString();
    }

    // Layer 2 decryption: byte[0] = initial accumulator, bytes 1..33 = 32-byte rolling key,
    // then per byte: plain = cipher ^ key[i % 32] ^ acc; acc = (cipher + key[i % 32]) & 0xFF
    private String decryptPlayerJsScript(String base64Input) {
        try {
            byte[] decodeBytes = Base64.decode(base64Input, Base64.DEFAULT);
            if (decodeBytes.length <= 33) {
                return "";
            }

            int accumulator = decodeBytes[0] & 0xFF;

            byte[] keyBytes = new byte[32];
            System.arraycopy(decodeBytes, 1, keyBytes, 0, 32);

            byte[] resultBytes = new byte[decodeBytes.length - 33];

            for (int i = 0; i < resultBytes.length; i++) {
                int cipherByte = decodeBytes[i + 33] & 0xFF;
                int keyByte = keyBytes[i % 32] & 0xFF;
                resultBytes[i] = (byte) (cipherByte ^ keyByte ^ accumulator);
                accumulator = (cipherByte + keyByte) & 0xFF;
            }

            return new String(resultBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            Log.e(TAG, "Error on decrypting dynamic script code", e);
            return "";
        }
    }

    // Layer 3 decryption: plain XOR with dynamic key
    public static String decryptLinks(String base64Input, String key) {
        try {
            byte[] base64Bytes = Base64.decode(base64Input, Base64.DEFAULT);
            byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);
            byte[] resultBytes = new byte[base64Bytes.length];

            for (int i = 0; i < base64Bytes.length; i++) {
                resultBytes[i] = (byte) (base64Bytes[i] ^ keyBytes[i % keyBytes.length]);
            }
            return new String(resultBytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

}
