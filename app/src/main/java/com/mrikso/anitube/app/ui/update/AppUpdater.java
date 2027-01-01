package com.mrikso.anitube.app.ui.update;

import android.app.Dialog;
import android.content.ActivityNotFoundException;
import android.text.TextUtils;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.blankj.utilcode.util.AppUtils;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.mrikso.anitube.app.BuildConfig;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.network.response.ReleaseResponse;
import com.mrikso.anitube.app.repository.UpdateRepository;
import com.mrikso.anitube.app.utils.PreferencesHelper;
import com.mrikso.anitube.app.utils.VersionUtils;

import java.io.File;
import java.util.Optional;

import javax.inject.Inject;

import dagger.hilt.android.scopes.ActivityScoped;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;

@ActivityScoped
public class AppUpdater {
    private static final String TAG = "AppUpdater";
    private static final long CHECK_INTERVAL_MS = 24 * 60 * 60 * 1000L;

    private final FragmentActivity activity;
    private final UpdateRepository repository;
    private final File apkFile;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private Dialog dialog;

    @Inject
    public AppUpdater(FragmentActivity activity, UpdateRepository repository) {
        this.activity = activity;
        this.repository = repository;
        apkFile = new File(activity.getCacheDir(), "update.apk");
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

    public void dispose() {
        disposables.dispose();
        dismissDialog();
    }

    private void check(boolean manual) {
        disposables.clear();
        disposables.add(repository.getLatestRelease()
                .map(this::findUpdate)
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

    private Optional<ReleaseResponse> findUpdate(ReleaseResponse release) {
        if (VersionUtils.isNewer(release.getVersion(), BuildConfig.VERSION_NAME)) {
            if (release.getApk() == null)
                throw new IllegalStateException("The latest release has no APK");
            return Optional.of(release);
        }
        // The downloaded update is installed already.
        apkFile.delete();
        return Optional.empty();
    }

    /** Called only after an answer, so that a dialog closed by a screen rotation is shown again. */
    private void postponeCheck() {
        PreferencesHelper.getInstance().setLastUpdateCheckTime(System.currentTimeMillis());
    }

    private void showUpdateDialog(ReleaseResponse release) {
        String notes = release.getNotes().replace("**", "").trim();
        AlertDialog updateDialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(activity.getString(R.string.update_available, release.getVersion()))
                .setMessage(TextUtils.isEmpty(notes) ? null : notes)
                .setPositiveButton(R.string.update_install, (d, which) -> installOrDownload(release.getApk()))
                .setNegativeButton(R.string.update_later, (d, which) -> postponeCheck())
                .setOnCancelListener(d -> postponeCheck())
                .create();
        // Lets a remote press "Update" right away, even if the list of changes is long.
        updateDialog.setOnShowListener(d -> updateDialog.getButton(AlertDialog.BUTTON_POSITIVE).requestFocus());
        showDialog(updateDialog);
    }

    private void installOrDownload(ReleaseResponse.Asset apk) {
        disposables.add(repository.isValidApk(apk, apkFile)
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(valid -> {
                    if (valid) {
                        Log.i(TAG, "reusing the already downloaded update APK");
                        postponeCheck();
                        installApk();
                    } else {
                        download(apk);
                    }
                }, throwable -> {
                    Log.w(TAG, "failed to verify the cached update APK", throwable);
                    download(apk);
                }));
    }

    private void download(ReleaseResponse.Asset apk) {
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

        downloadDisposable.add(repository.download(apk, apkFile)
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
                installApk();
            }
        });
    }

    private void installApk() {
        try {
            // The system asks for the permission to install apps if it is not granted yet.
            AppUtils.installApp(apkFile);
        } catch (ActivityNotFoundException e) {
            Log.e(TAG, "failed to open the installer", e);
            Toast.makeText(activity, R.string.update_install_failed, Toast.LENGTH_LONG).show();
        }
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
