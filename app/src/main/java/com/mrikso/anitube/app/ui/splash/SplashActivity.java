package com.mrikso.anitube.app.ui.splash;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.webkit.CookieManager;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.splashscreen.SplashScreen;

import com.mrikso.anitube.app.databinding.ActivitySplashBinding;
import com.mrikso.anitube.app.network.AddCookiesInterceptor;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.network.UserAgentInterceptor;
import com.mrikso.anitube.app.ui.main.MainActivity;
import com.mrikso.anitube.app.utils.InternetConnection;
import com.mrikso.anitube.app.utils.PreferencesHelper;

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        SplashScreen splashScreen = SplashScreen.installSplashScreen(this);

        super.onCreate(savedInstanceState);

        // The splash window must never show a focus highlight on top of the startup screen.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            getWindow().getDecorView().setDefaultFocusHighlightEnabled(false);
        }

        splashScreen.setKeepOnScreenCondition(() -> true);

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
                Log.e(TAG, "Error checking site status", e);
            }

            runOnUiThread(this::proceedToWebview);
        });
        executor.shutdown();
    }

    private static boolean isChallengeCode(int code) {
        return code == 403 || code == 429 || code == 503;
    }

    private void proceedToWebview() {
        if (isProceeded || isFinishing())
            return;
        isProceeded = true;

        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        intent.putExtra("open_webview", true);
        startActivity(intent);
        finish();
    }

    private void proceedToMain() {
        if (isProceeded || isFinishing())
            return;
        isProceeded = true;
        Intent refreshCookieIntent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(refreshCookieIntent);
        finish();
    }
}