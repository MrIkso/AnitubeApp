package com.mrikso.anitube.app.utils;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.webkit.CookieManager;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.mrikso.anitube.app.network.ApiClient;

import java.util.HashSet;
import java.util.Set;

public class CookieSaver {

    public static void fetchAndSaveCookies(Context context, Runnable onComplete) {
        new Handler(Looper.getMainLooper()).post(() -> {
            try {
                WebView webView = new WebView(context.getApplicationContext());
                webView.getSettings().setJavaScriptEnabled(true);
                webView.setWebViewClient(new WebViewClient() {
                    @Override
                    public void onPageFinished(WebView view, String url) {
                        super.onPageFinished(view, url);
                        try {
                            CookieManager cookieManager = CookieManager.getInstance();
                            String cookieString = cookieManager.getCookie(ApiClient.BASE_URL);
                            if (cookieString != null && !cookieString.isEmpty()) {
                                Set<String> cookiesSet = new HashSet<>();
                                String[] cookies = cookieString.split(";");
                                for (String cookie : cookies) {
                                    String trimmed = cookie.trim();
                                    if (!trimmed.isEmpty()) {
                                        cookiesSet.add(trimmed);
                                    }
                                }
                                PreferencesHelper.getInstance().saveOrUpdateCookies(cookiesSet);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        } finally {
                            webView.destroy();
                            if (onComplete != null) {
                                onComplete.run();
                            }
                        }
                    }
                });
                webView.loadUrl(ApiClient.BASE_URL);
            } catch (Exception e) {
                e.printStackTrace();
                if (onComplete != null) {
                    onComplete.run();
                }
            }
        });
    }
}
