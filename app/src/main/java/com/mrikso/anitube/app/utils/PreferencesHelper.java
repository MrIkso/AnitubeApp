package com.mrikso.anitube.app.utils;

import android.content.SharedPreferences;
import android.os.Build;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.preference.PreferenceManager;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.App;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class PreferencesHelper {
    public static PreferencesHelper instance;
    final SharedPreferences preferences;

    public static PreferencesHelper getInstance() {
        if (instance == null) {
            instance = new PreferencesHelper();
        }
        return instance;
    }

    private PreferencesHelper() {
        preferences = PreferenceManager.getDefaultSharedPreferences(
                App.getApplication().getApplicationContext());
    }

    public void saveCookies(Set<String> cookies) {
        preferences
                .edit()
                .putStringSet(PreferenceKeys.PREF_KEY_COOKIES, cookies)
                .apply();
    }

    public void saveOrUpdateCookie(String cookieString) {
        if (Strings.isNullOrEmpty(cookieString))
            return;

        Set<String> cookies = getCooikes();
        if (cookies == null) {
            cookies = new HashSet<>();
        } else {
            cookies = new HashSet<>(cookies);
        }

        String cookieKey = cookieString.contains(";") ? cookieString.substring(0, cookieString.indexOf(";")).trim() : cookieString.trim();
        if (cookieKey.contains("=")) {
            cookieKey = cookieKey.split("=")[0].trim();
        }

        final String targetKey = cookieKey;
        cookies.removeIf(existing -> {
            String existingKey = existing.contains(";") ? existing.substring(0, existing.indexOf(";")).trim() : existing.trim();
            if (existingKey.contains("=")) {
                existingKey = existingKey.split("=")[0].trim();
            }
            return existingKey.equalsIgnoreCase(targetKey);
        });

        cookies.add(cookieString);
        saveCookies(cookies);
    }

    public void saveOrUpdateCookies(Set<String> newCookies) {
        if (newCookies == null || newCookies.isEmpty())
            return;
        for (String cookie : newCookies) {
            saveOrUpdateCookie(cookie);
        }
    }

    public Set<String> getCooikes() {
        return preferences.getStringSet(PreferenceKeys.PREF_KEY_COOKIES, Collections.emptySet());
    }

    public boolean isLogin() {
        return preferences.getBoolean(PreferenceKeys.PREF_KEY_IS_LOGIN, false);
    }

    public void setLogin(boolean isLogin) {
        preferences.edit().putBoolean(PreferenceKeys.PREF_KEY_IS_LOGIN, isLogin).apply();
    }

    public String getUserLogin() {
        return preferences.getString(PreferenceKeys.PREF_KEY_USER_LOGIN, null);
    }

    public void setUserLogin(String userLogin) {
        preferences.edit().putString(PreferenceKeys.PREF_KEY_USER_LOGIN, userLogin).apply();
    }

    public boolean isReverseEpisodeList() {
        return preferences.getBoolean(PreferenceKeys.PREF_KEY_REVERSE_EPISODE_LIST, false);
    }

    public void setReverseEpisodeList(boolean isReverse) {
        preferences
                .edit()
                .putBoolean(PreferenceKeys.PREF_KEY_REVERSE_EPISODE_LIST, isReverse)
                .apply();
    }

    public boolean isDynamicColorsEnabled() {
        return preferences.getBoolean(PreferenceKeys.PREF_KEY_DYNAMIC_COLORS, false);
    }

    public void setDynamicColorsEnabled(boolean enable) {
        preferences
                .edit()
                .putBoolean(PreferenceKeys.PREF_KEY_DYNAMIC_COLORS, enable)
                .apply();
    }

    public String getThemeMode() {
        return preferences.getString(PreferenceKeys.PREF_KEY_THEME, "follow_system");
    }

    public void setThemeMode(String themeMode) {
        preferences.edit().putString(PreferenceKeys.PREF_KEY_THEME, themeMode).apply();
    }

    public String getDleHash() {
        return preferences.getString(PreferenceKeys.PREF_KEY_DLE_HASH, "");
    }

    public void setDleHash(String hash) {
        preferences.edit().putString(PreferenceKeys.PREF_KEY_DLE_HASH, hash).apply();
    }

    public boolean isLogginedToHikka() {
        return !Strings.isNullOrEmpty(getHikkaToken());
    }

    public String getHikkaToken() {
        return preferences.getString(PreferenceKeys.PREF_KEY_HIKKA_TOKEN, null);
    }

    public long getHikkaTokenExpirationTime() {
        return preferences.getLong(PreferenceKeys.PREF_KEY_HIKKA_TOKEN_EXPIRATION_TIME, 0L);
    }

    public void setHikkaToken(String token, long expirationTime) {
        preferences.edit().putString(PreferenceKeys.PREF_KEY_HIKKA_TOKEN, token)
                .putLong(PreferenceKeys.PREF_KEY_HIKKA_TOKEN_EXPIRATION_TIME, expirationTime)
                .apply();
    }

    public void updateHikkaExpirationToken(long expirationTime) {
        preferences.edit().putLong(PreferenceKeys.PREF_KEY_HIKKA_TOKEN_EXPIRATION_TIME, expirationTime).apply();
    }

    public void removeHikkaToken() {
        preferences.edit()
                .remove(PreferenceKeys.PREF_KEY_HIKKA_TOKEN)
                .remove(PreferenceKeys.PREF_KEY_HIKKA_TOKEN_EXPIRATION_TIME)
                .apply();
    }

    public int getPlayerDoubleTapSeek() {
        String seek = preferences.getString(PreferenceKeys.PREF_PLAYER_DOUBLE_TAP_SEEK, "10");
        if (seek.equals("off")) {
            return -1;
        }
        return Integer.parseInt(seek);
    }

    public String getPlayerLongPressAction() {
        return preferences.getString(PreferenceKeys.PREF_PLAYER_LONG_PRESS_ACTION, "lock");
    }

    public int getPlayerFastSeek() {
        String seek = preferences.getString(PreferenceKeys.PREF_PLAYER_FAST_SEEK, "60");
        return Integer.parseInt(seek);
    }

    public boolean isPlayerEnabledSwipeControls() {
        return preferences.getBoolean(PreferenceKeys.PREF_PLAYER_SWIPE_CONTROLS, true);
    }

    public boolean isPlayerEnabledPlayNextEpisode() {
        return preferences.getBoolean(PreferenceKeys.PREF_PLAYER_AUTOPLAY_NEXT_EPISODE, false);
    }

    public boolean isPlayerAutoContinuePlay() {
        return preferences.getBoolean(PreferenceKeys.PREF_PLAYER_AUTO_CONTINUE_PLAY, false);
    }

    public boolean isLoadAnimeAdditionalInfo() {
        return preferences.getBoolean(PreferenceKeys.PREF_KEY_LOAD_ADDITIONAL_ANIME_INFO, false);
    }

    public boolean isBackgroundNotificationsEnabled() {
        return preferences.getBoolean(PreferenceKeys.PREF_KEY_BACKGROUND_NOTIFICATIONS, true);
    }

    public void setBackgroundNotificationsEnabled(boolean enable) {
        preferences.edit().putBoolean(PreferenceKeys.PREF_KEY_BACKGROUND_NOTIFICATIONS, enable).apply();
    }

    public String getLastNotificationId() {
        return preferences.getString(PreferenceKeys.PREF_KEY_LAST_NOTIFICATION_ID, "");
    }

    public void setLastNotificationId(String id) {
        preferences.edit().putString(PreferenceKeys.PREF_KEY_LAST_NOTIFICATION_ID, id).apply();
    }

    public boolean isUpdateCheckEnabled() {
        return preferences.getBoolean(PreferenceKeys.PREF_KEY_UPDATE_CHECK, false);
    }

    public long getLastUpdateCheckTime() {
        return preferences.getLong(PreferenceKeys.PREF_KEY_LAST_UPDATE_CHECK_TIME, 0L);
    }

    public void setLastUpdateCheckTime(long time) {
        preferences.edit().putLong(PreferenceKeys.PREF_KEY_LAST_UPDATE_CHECK_TIME, time).apply();
    }

    public void applyThemeMode(String mode) {
        switch (mode) {
            case "dark":
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case "light":
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case "follow_system":
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                } else {
                    AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_AUTO_BATTERY);
                }
                break;
        }
    }
}
