package com.mrikso.anitube.app.update;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.ComponentActivity;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.blankj.utilcode.util.AppUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.mrikso.anitube.app.BuildConfig;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.utils.PreferencesHelper;

import java.io.File;
import java.util.Optional;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

/** Offers to download and install a newer release from GitHub. */
public class AppUpdater {
    private static final String TAG = "AppUpdater";
    private static final long CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L;

    private final ComponentActivity activity;
    private final File apk;
    private final UpdateRepository repository = new UpdateRepository();
    private final CompositeDisposable disposables = new CompositeDisposable();
    private Dialog dialog;

    public AppUpdater(@NonNull ComponentActivity activity) {
        this.activity = activity;
        apk = new File(activity.getCacheDir(), "update.apk");
    }

    /** Checks at most once a day and stays silent if there is nothing to install. */
    public void checkAutomatically() {
        PreferencesHelper preferences = PreferencesHelper.getInstance();
        long sinceLastCheck = System.currentTimeMillis() - preferences.getLastUpdateCheckTime();
        // A negative value means that the clock was moved back.
        if (preferences.isUpdateCheckEnabled() && (sinceLastCheck < 0 || sinceLastCheck >= CHECK_INTERVAL_MS)) {
            check(false);
        }
    }

    public void checkManually() {
        Toast.makeText(activity, R.string.update_checking, Toast.LENGTH_SHORT).show();
        check(true);
    }

    /** Must be called when the screen is destroyed. */
    public void dispose() {
        disposables.dispose();
        dismissDialog();
    }

    private void check(boolean manual) {
        disposables.clear();
        disposables.add(repository.getLatestRelease()
                .map(this::findUpdate)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(update -> {
                    if (update.isPresent()) {
                        showUpdateDialog(update.get());
                        return;
                    }
                    postponeCheck();
                    if (manual) {
                        Toast.makeText(activity, R.string.update_not_found, Toast.LENGTH_SHORT).show();
                    }
                }, throwable -> {
                    Log.e(TAG, "failed to check for updates", throwable);
                    if (manual) {
                        Toast.makeText(activity, R.string.update_check_failed, Toast.LENGTH_LONG).show();
                    }
                }));
    }

    private Optional<ReleaseInfo> findUpdate(ReleaseInfo release) {
        if (VersionUtils.isNewer(release.getVersion(), BuildConfig.VERSION_NAME)) return Optional.of(release);
        // The downloaded update is installed already.
        apk.delete();
        return Optional.empty();
    }

    /** Called only after an answer, so that a dialog closed by a screen rotation is shown again. */
    private void postponeCheck() {
        PreferencesHelper.getInstance().setLastUpdateCheckTime(System.currentTimeMillis());
    }

    private void showUpdateDialog(ReleaseInfo release) {
        String notes = release.getNotes().replace("**", "").trim();
        AlertDialog updateDialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(activity.getString(R.string.update_available, release.getVersion()))
                .setMessage(TextUtils.isEmpty(notes) ? null : notes)
                .setPositiveButton(R.string.update_install, (d, which) -> download(release))
                .setNegativeButton(R.string.update_later, (d, which) -> postponeCheck())
                .setOnCancelListener(d -> postponeCheck())
                .create();
        // Lets a remote press "Update" right away, even if the list of changes is long.
        updateDialog.setOnShowListener(d -> updateDialog.getButton(AlertDialog.BUTTON_POSITIVE).requestFocus());
        showDialog(updateDialog);
    }

    private void download(ReleaseInfo release) {
        LinearProgressIndicator progress = new LinearProgressIndicator(activity);
        int padding = (int) (24 * activity.getResources().getDisplayMetrics().density);
        progress.setPadding(padding, padding, padding, 0);

        CompositeDisposable downloadDisposable = new CompositeDisposable();
        disposables.add(downloadDisposable);
        showDialog(new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.update_downloading)
                .setView(progress)
                .setCancelable(false)
                .setNegativeButton(android.R.string.cancel, (d, which) -> downloadDisposable.dispose())
                .create());

        downloadDisposable.add(repository.download(release, apk)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(percent -> progress.setProgressCompat(percent, true), throwable -> {
                    Log.e(TAG, "failed to download the update", throwable);
                    dismissDialog();
                    Toast.makeText(activity, R.string.update_download_failed, Toast.LENGTH_LONG).show();
                }, () -> {
                    dismissDialog();
                    postponeCheck();
                    installWhenResumed();
                }));
    }

    /** Android does not let an app in the background open the installer, so wait for the user to return. */
    private void installWhenResumed() {
        activity.getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override
            public void onResume(@NonNull LifecycleOwner owner) {
                owner.getLifecycle().removeObserver(this);
                try {
                    // The system asks for the permission to install apps if it is not granted yet.
                    AppUtils.installApp(apk);
                } catch (ActivityNotFoundException e) {
                    Log.e(TAG, "failed to open the installer", e);
                    Toast.makeText(activity, R.string.update_install_failed, Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void showDialog(Dialog newDialog) {
        dismissDialog();
        dialog = newDialog;
        dialog.show();
    }

    private void dismissDialog() {
        if (dialog != null) {
            dialog.dismiss();
            dialog = null;
        }
    }
}