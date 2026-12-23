package com.mrikso.anitube.app.ui.all_notifications;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelKt;
import androidx.paging.Pager;
import androidx.paging.PagingConfig;
import androidx.paging.PagingData;
import androidx.paging.rxjava3.PagingRx;

import com.mrikso.anitube.app.model.NotificationModel;
import com.mrikso.anitube.app.paging.NotificationsPagingSource;
import com.mrikso.anitube.app.repository.AnitubeRepository;
import com.mrikso.anitube.app.utils.PreferencesHelper;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Flowable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class AllNotificationsViewModel extends ViewModel {

    private final AnitubeRepository repository;
    private final PreferencesHelper preferencesHelper;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private final MutableLiveData<PagingData<NotificationModel>> notificationsPagingData = new MutableLiveData<>();

    @Inject
    public AllNotificationsViewModel(AnitubeRepository repository, PreferencesHelper preferencesHelper) {
        this.repository = repository;
        this.preferencesHelper = preferencesHelper;
    }

    public LiveData<PagingData<NotificationModel>> getNotificationsPagingData() {
        return notificationsPagingData;
    }

    public void loadNotifications(String category) {
        if (!preferencesHelper.isLogin()) {
            notificationsPagingData.setValue(PagingData.empty());
            return;
        }

        PagingConfig config = new PagingConfig(20, 20, false, 20);
        Pager<Integer, NotificationModel> pager = new Pager<>(
                config,
                () -> new NotificationsPagingSource(repository, category)
        );

        Flowable<PagingData<NotificationModel>> pagingDataFlowable = PagingRx.cachedIn(PagingRx.getFlowable(pager), ViewModelKt.getViewModelScope(this));

        disposables.add(pagingDataFlowable
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(notificationsPagingData::setValue, Throwable::printStackTrace));
    }

    public void toggleRead(NotificationModel model) {
        if (!preferencesHelper.isLogin() || model == null || model.getId() == null)
            return;
        boolean newReadState = !model.isRead();
        model.setRead(newReadState);

        io.reactivex.rxjava3.core.Single<com.mrikso.anitube.app.network.response.NotificationResponse> single = newReadState ?
                repository.markNotificationRead(model.getId(), preferencesHelper.getDleHash()) :
                repository.markNotificationUnread(model.getId(), preferencesHelper.getDleHash());

        disposables.add(single
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(resp -> {
                }, err -> {
                }));
    }

    public void markRead(NotificationModel model) {
        if (!preferencesHelper.isLogin() || model == null || model.getId() == null)
            return;
        model.setRead(true);
        disposables.add(repository.markNotificationRead(model.getId(), preferencesHelper.getDleHash())
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(resp -> {
                }, err -> {
                }));
    }

    public void deleteNotification(NotificationModel model) {
        if (!preferencesHelper.isLogin() || model == null || model.getId() == null)
            return;
        disposables.add(repository.deleteNotification(model.getId(), preferencesHelper.getDleHash())
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(resp -> {
                }, err -> {
                }));
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear();
    }
}
