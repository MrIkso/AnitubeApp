package com.mrikso.anitube.app.ui.notifications;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.model.NotificationModel;
import com.mrikso.anitube.app.parser.NotificationsParser;
import com.mrikso.anitube.app.repository.AnitubeRepository;
import com.mrikso.anitube.app.utils.PreferencesHelper;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class NotificationsViewModel extends ViewModel {

    private final AnitubeRepository repository;
    private final PreferencesHelper preferencesHelper;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private final NotificationsParser parser = new NotificationsParser();

    private final MutableLiveData<List<NotificationModel>> notificationsLiveData = new MutableLiveData<>();
    private final MutableLiveData<Integer> badgeCountLiveData = new MutableLiveData<>(0);
    private final MutableLiveData<LoadState> loadStateLiveData = new MutableLiveData<>(LoadState.LOADING);


    @Inject
    public NotificationsViewModel(AnitubeRepository repository, PreferencesHelper preferencesHelper) {
        this.repository = repository;
        this.preferencesHelper = preferencesHelper;
    }

    public LiveData<List<NotificationModel>> getNotifications() {
        return notificationsLiveData;
    }

    public LiveData<Integer> getBadgeCount() {
        return badgeCountLiveData;
    }

    public LiveData<LoadState> getLoadState() {
        return loadStateLiveData;
    }

    public void loadNotifications() {
        if (!preferencesHelper.isLogin()) {
            loadStateLiveData.setValue(LoadState.DONE);
            notificationsLiveData.setValue(new ArrayList<>());
            return;
        }

        String dleHash = preferencesHelper.getDleHash();
        disposables.add(repository.getNotificationsList(dleHash)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .doOnSubscribe(d -> loadStateLiveData.setValue(LoadState.LOADING))
                .subscribe(response -> {
                    if (response != null && response.getNoticeList() != null) {
                        List<NotificationModel> parsed = parser.parseNotifications(response.getNoticeList());
                        notificationsLiveData.setValue(parsed);
                        badgeCountLiveData.setValue(response.getNoticeCount());
                        loadStateLiveData.setValue(LoadState.DONE);
                    } else {
                        notificationsLiveData.setValue(new ArrayList<>());
                        badgeCountLiveData.setValue(0);
                        loadStateLiveData.setValue(LoadState.DONE);
                    }
                }, throwable -> {
                    loadStateLiveData.setValue(LoadState.ERROR);
                }));
    }

    public void fetchBadgeCount() {
        if (!preferencesHelper.isLogin()) {
            badgeCountLiveData.setValue(0);
            return;
        }

        String dleHash = preferencesHelper.getDleHash();
        disposables.add(repository.getNotificationsBadge(dleHash)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    if (response != null) {
                        badgeCountLiveData.setValue(response.getNoticeCount());
                    }
                }, throwable -> {
                    // Ignore background badge errors
                }));
    }

    public void toggleRead(NotificationModel model) {
        if (!preferencesHelper.isLogin() || model == null || Strings.isNullOrEmpty(model.getId())) {
            return;
        }

        boolean newReadState = !model.isRead();
        model.setRead(newReadState);
        List<NotificationModel> currentList = new ArrayList<>(notificationsLiveData.getValue() != null ? notificationsLiveData.getValue() : new ArrayList<>());
        notificationsLiveData.setValue(currentList);

        String dleHash = preferencesHelper.getDleHash();
        io.reactivex.rxjava3.core.Single<com.mrikso.anitube.app.network.response.NotificationResponse> single = newReadState ?
                repository.markNotificationRead(model.getId(), dleHash) :
                repository.markNotificationUnread(model.getId(), dleHash);

        disposables.add(single
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    if (response != null) {
                        badgeCountLiveData.setValue(response.getNoticeCount());
                    }
                }, throwable -> {
                    // Ignored
                }));
    }

    public void markRead(NotificationModel model) {
        if (!preferencesHelper.isLogin() || model == null || Strings.isNullOrEmpty(model.getId())) {
            return;
        }

        model.setRead(true);
        List<NotificationModel> currentList = new ArrayList<>(notificationsLiveData.getValue() != null ? notificationsLiveData.getValue() : new ArrayList<>());
        notificationsLiveData.setValue(currentList);

        String dleHash = preferencesHelper.getDleHash();
        disposables.add(repository.markNotificationRead(model.getId(), dleHash)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    if (response != null) {
                        badgeCountLiveData.setValue(response.getNoticeCount());
                    }
                }, throwable -> {
                    // Ignored
                }));
    }

    public void deleteNotification(NotificationModel model) {
        if (!preferencesHelper.isLogin() || model == null || Strings.isNullOrEmpty(model.getId())) {
            return;
        }

        List<NotificationModel> currentList = new ArrayList<>(notificationsLiveData.getValue() != null ? notificationsLiveData.getValue() : new ArrayList<>());
        currentList.remove(model);
        notificationsLiveData.setValue(currentList);

        String dleHash = preferencesHelper.getDleHash();
        disposables.add(repository.deleteNotification(model.getId(), dleHash)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    if (response != null) {
                        badgeCountLiveData.setValue(response.getNoticeCount());
                    }
                }, throwable -> {
                    // Ignored
                }));
    }

    public void markAllRead() {
        if (!preferencesHelper.isLogin()) return;

        List<NotificationModel> currentList = new ArrayList<>(notificationsLiveData.getValue() != null ? notificationsLiveData.getValue() : new ArrayList<>());
        for (NotificationModel item : currentList) {
            item.setRead(true);
        }
        notificationsLiveData.setValue(currentList);

        String dleHash = preferencesHelper.getDleHash();
        disposables.add(repository.markAllNotificationsRead(dleHash)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    badgeCountLiveData.setValue(0);
                }, throwable -> {
                    // Ignored
                }));
    }

    public void deleteAll() {
        if (!preferencesHelper.isLogin())
            return;

        notificationsLiveData.setValue(new ArrayList<>());
        badgeCountLiveData.setValue(0);

        String dleHash = preferencesHelper.getDleHash();
        disposables.add(repository.deleteAllNotifications(dleHash)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    badgeCountLiveData.setValue(0);
                }, throwable -> {
                    // Ignored
                }));
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear();
    }
}
