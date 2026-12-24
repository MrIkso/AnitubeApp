package com.mrikso.anitube.app;

import android.app.Application;

import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.DynamicColorsOptions;
import com.mrikso.anitube.app.utils.PreferencesHelper;
import com.mrikso.anitube.app.worker.NotificationsWorker;

import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class App extends Application {
    private static App instance;
    private PreferencesHelper preferenceHelper;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        preferenceHelper = PreferencesHelper.getInstance();
        if (DynamicColors.isDynamicColorAvailable()) {
            DynamicColors.applyToActivitiesIfAvailable(this, new DynamicColorsOptions.Builder()
                    .setPrecondition((activity, themeResId) -> preferenceHelper.isDynamicColorsEnabled())
                    .build());
        }

        preferenceHelper.applyThemeMode(preferenceHelper.getThemeMode());

        /*if (*//*BuildConfig.DEBUG && *//*preferenceHelper.isLogin()) {
            NotificationsWorker.debugRunNow(this);
        }*/
        if (preferenceHelper.isBackgroundNotificationsEnabled() && preferenceHelper.isLogin()) {
            NotificationsWorker.debugRunNow(this);
            NotificationsWorker.scheduleWork(this);
        }

        Thread.setDefaultUncaughtExceptionHandler(new CrashHandler(this));
    }

    public static App getApplication() {
        return instance;
    }

    public PreferencesHelper getPreferenceHelper() {
        return this.preferenceHelper;
    }
	
}
