package com.mrikso.anitube.app.worker;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.model.NotificationModel;
import com.mrikso.anitube.app.network.response.NotificationResponse;
import com.mrikso.anitube.app.parser.NotificationsParser;
import com.mrikso.anitube.app.repository.AnitubeRepository;
import com.mrikso.anitube.app.ui.main.MainActivity;
import com.mrikso.anitube.app.utils.ParserUtils;
import com.mrikso.anitube.app.utils.PreferencesHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import dagger.hilt.EntryPoint;
import dagger.hilt.InstallIn;
import dagger.hilt.android.EntryPointAccessors;
import dagger.hilt.components.SingletonComponent;

public class NotificationsWorker extends Worker {

    public static final String CHANNEL_ID = "anitube_notifications_channel";
    private static final String WORK_NAME = "AnitubeNotificationsWorker";
    private static final int NOTIFICATION_ID = 1001;
    private static final String GROUP_KEY = "com.mrikso.anitube.NOTIFICATIONS";
    private static final int MAX_NOTIFICATIONS_PER_RUN = 5;

    @EntryPoint
    @InstallIn(SingletonComponent.class)
    public interface WorkerEntryPoint {
        AnitubeRepository repository();
    }

    public NotificationsWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        PreferencesHelper prefHelper = PreferencesHelper.getInstance();
        if (!prefHelper.isLogin() || !prefHelper.isBackgroundNotificationsEnabled()) {
            return Result.success();
        }
        String dleHash = prefHelper.getDleHash();
        if (Strings.isNullOrEmpty(dleHash)) {
            return Result.success();
        }

        try {
            WorkerEntryPoint entryPoint = EntryPointAccessors.fromApplication(
                    getApplicationContext(), WorkerEntryPoint.class);
            AnitubeRepository repository = entryPoint.repository();

            NotificationResponse response = repository.getNotificationsList(dleHash).blockingGet();
            if (response == null || response.getNoticeList() == null) {
                return Result.success();
            }

            List<NotificationModel> notifications =
                    new NotificationsParser().parseNotifications(response.getNoticeList());
            if (notifications.isEmpty()) {
                return Result.success();
            }

            long lastSavedId = parseId(prefHelper.getLastNotificationId());

            List<NotificationModel> fresh = new ArrayList<>();
            for (NotificationModel n : notifications) {
                if (parseId(n.getId()) > lastSavedId && !n.isRead()) {
                    fresh.add(n);
                }
            }
            if (fresh.isEmpty()) {
                return Result.success();
            }

            if (lastSavedId == 0) {
                prefHelper.setLastNotificationId(fresh.get(0).getId());
                return Result.success();
            }

            prefHelper.setLastNotificationId(fresh.get(0).getId());

            int limit = Math.min(fresh.size(), MAX_NOTIFICATIONS_PER_RUN);
            for (int i = 0; i < limit; i++) {
                sendNotification(fresh.get(i));
            }

            if (fresh.size() > limit) {
                sendSummaryNotification(fresh.size());
            }
            return Result.success();

        } catch (Exception e) {
            Log.e("NotificationsWorker", "doWork failed", e);
            return Result.retry();
        }
    }

    private static long parseId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void debugRunNow(Context context) {
        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(NotificationsWorker.class)
                .build();

        WorkManager.getInstance(context).enqueue(request);
    }

    public static void scheduleWork(Context context) {
        Constraints constraints = new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();

        PeriodicWorkRequest workRequest = new PeriodicWorkRequest.Builder(
                NotificationsWorker.class,
                15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL,
                        PeriodicWorkRequest.MIN_BACKOFF_MILLIS, TimeUnit.MILLISECONDS)
                .build();

        WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                        WORK_NAME,
                        ExistingPeriodicWorkPolicy.UPDATE,
                        workRequest);
    }

    public static void cancelWork(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
    }

    private void sendNotification(NotificationModel model) {
        Context context = getApplicationContext();
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        ensureChannel(context, nm);

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        String animeUrl = model.getAnimeUrl();
        if (!Strings.isNullOrEmpty(animeUrl)) {
            String normalizedUrl = ParserUtils.normalizeUrl(animeUrl);
            if (ParserUtils.isAnimeLink(normalizedUrl)) {
                intent.setData(Uri.parse(normalizedUrl));
            } else {
                intent.putExtra("open_notifications", true);
            }
        } else {
            intent.putExtra("open_notifications", true);
        }

        int requestCode = (int) parseId(model.getId());
        PendingIntent pi = PendingIntent.getActivity(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(Strings.isNullOrEmpty(model.getTitle())
                        ? context.getString(R.string.notifications_title) : model.getTitle())
                .setContentText(model.getMessage())
                .setStyle(new NotificationCompat.BigTextStyle().bigText(model.getMessage()))
                .setGroup(GROUP_KEY)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pi);

        if (nm != null) {
            nm.notify(requestCode, builder.build());
        }
    }

    private void sendSummaryNotification(int totalCount) {
        Context context = getApplicationContext();
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        ensureChannel(context, nm);

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        intent.putExtra("open_notifications", true);

        PendingIntent pi = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(context.getString(R.string.notifications_title))
                .setContentText(context.getResources().getQuantityString(R.plurals.new_notifications_count, totalCount, totalCount))
                .setGroup(GROUP_KEY)
                .setGroupSummary(true)
                .setAutoCancel(true)
                .setContentIntent(pi);

        if (nm != null) {
            nm.notify(NOTIFICATION_ID, builder.build());
        }
    }

    private void ensureChannel(Context context, NotificationManager nm) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm != null) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.background_notifications_title),
                    NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription(context.getString(R.string.background_notifications_summary));
            nm.createNotificationChannel(channel);
        }
    }
}
