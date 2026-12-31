package com.mrikso.anitube.app.ui.splash;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.mrikso.anitube.app.BuildConfig;
import com.mrikso.anitube.app.databinding.ActivitySplashBinding;
import com.mrikso.anitube.app.network.AddCookiesInterceptor;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.network.UserAgentInterceptor;
import com.mrikso.anitube.app.ui.main.MainActivity;
import com.mrikso.anitube.app.utils.InternetConnection;
import com.mrikso.anitube.app.utils.PreferencesHelper;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class SplashActivity extends AppCompatActivity {

    private static final String TAG = "SplashActivity";
    ActivitySplashBinding binding;
    private boolean isProceeded = false;
    private boolean keepSplash = true;
    private boolean challengeShown = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);

        splashScreen.setKeepOnScreenCondition(() -> keepSplash);

        binding = ActivitySplashBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Sync saved cookies to CookieManager
        syncCookiesToManager();
        if (InternetConnection.isNetworkAvailable(this)) {
            // Check site status (detect 403 / cf_clearance)
            checkSiteStatus();
        } else {
            Log.d(TAG, "No internet connection. Proceeding to MainActivity.");
            proceedToMain();
        }
    }

    private void syncCookiesToManager() {
        try {
            CookieManager cookieManager = CookieManager.getInstance();
            cookieManager.setAcceptCookie(true);
            Set<String> savedCookies = PreferencesHelper.getInstance().getCooikes();
            if (savedCookies != null) {
                for (String cookie : savedCookies) {
                    cookieManager.setCookie(ApiClient.BASE_URL, cookie);
                }
                cookieManager.flush();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error syncing cookies", e);
        }
    }

    private void checkSiteStatus() {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(() -> {
            try {
                OkHttpClient client = new OkHttpClient.Builder()
                        .addInterceptor(new UserAgentInterceptor(ApiClient.DESKTOP_USER_AGENT))
                        .addInterceptor(new AddCookiesInterceptor())
                        .followRedirects(true)
                        .callTimeout(15, TimeUnit.SECONDS)
                        .build();

                Request request = new Request.Builder()
                        .url(ApiClient.BASE_URL)
                        .build();

                try (Response response = client.newCall(request).execute()) {
                    int code = response.code();
                    Log.d(TAG, "Site response code: " + code);

                    if (!isChallengeCode(code)) {
                        Log.d(TAG, "No Cloudflare challenge. Proceeding to MainActivity.");
                        runOnUiThread(this::proceedToMain);
                        return;
                    }
                }
            } catch (Exception e) {
                // The site is unreachable, a WebView would not help. MainActivity shows the error.
                Log.e(TAG, "Error checking site status", e);
                runOnUiThread(this::proceedToMain);
                return;
            }

            // Load WebView to pass captcha / Cloudflare challenge
            runOnUiThread(this::initWebView);
        });
        executor.shutdown();
    }

    private static boolean isChallengeCode(int code) {
        return code == 403 || code == 429 || code == 503;
    }

    private void initWebView() {
        if (isProceeded || isFinishing())
            return;

        // The splash screen covers the WebView and blocks input, so remove it.
        keepSplash = false;

        WebView webView = binding.webView;
        WebSettings webSettings = webView.getSettings();
        webSettings.setUserAgentString(ApiClient.DESKTOP_USER_AGENT);
        webSettings.setDomStorageEnabled(true);
        webSettings.setUseWideViewPort(true);
        webSettings.setJavaScriptEnabled(true);
        webSettings.setLoadWithOverviewMode(true);

        if (BuildConfig.DEBUG) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onReceivedHttpError(WebView view, WebResourceRequest request, WebResourceResponse response) {
                if (request.isForMainFrame() && isChallengeCode(response.getStatusCode())) challengeShown = true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                if (challengeShown) {
                    challengeShown = false;
                    checkCookieAndProceed();
                } else {
                    // There is no challenge, so there may be no cf_clearance cookie at all.
                    saveCookiesAndProceed(CookieManager.getInstance().getCookie(ApiClient.BASE_URL));
                }
            }
        });

        webView.requestFocus();
        webView.loadUrl(ApiClient.BASE_URL);
    }

    private void checkCookieAndRefetch() {
        new Handler(Looper.getMainLooper()).postDelayed(this::checkCookieAndProceed, 3 * 1000);
    }

    private void checkCookieAndProceed() {
        if (isProceeded || isFinishing())
            return;

        String cookies = CookieManager.getInstance().getCookie(ApiClient.BASE_URL);
        Log.d(TAG, "Got cookies from WebView: " + cookies);

        if (cookies == null || !cookies.contains("cf_clearance=")) {
            Log.e(TAG, "Not found required cookie: cf_clearance, waiting for user to solve captcha...");
            checkCookieAndRefetch();
        } else {
            saveCookiesAndProceed(cookies);
        }
    }

    private void saveCookiesAndProceed(String cookies) {
        if (isProceeded)
            return;

        if (cookies != null) {
            String[] parts = cookies.split(";");
            Set<String> cookiesSet = new HashSet<>();
            for (String part : parts) {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    cookiesSet.add(trimmed);
                }
            }
            PreferencesHelper.getInstance().saveOrUpdateCookies(cookiesSet);
        }
        proceedToMain();
    }

    private void proceedToMain() {
        if (isProceeded)
            return;
        isProceeded = true;
        Intent refreshCookieIntent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(refreshCookieIntent);
        finish();
    }
}
