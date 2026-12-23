package com.mrikso.anitube.app.ui.my_subscriptions;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.model.subscription.SubscriptionBadge;
import com.mrikso.anitube.app.model.subscription.SubscriptionModel;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.parser.MySubscriptionsParser;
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
public class MySubscriptionsViewModel extends ViewModel {
    private final AnitubeRepository repository;
    private final PreferencesHelper preferencesHelper;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private final MySubscriptionsParser parser = new MySubscriptionsParser();

    private final MutableLiveData<List<SubscriptionModel>> subscriptionsLiveData = new MutableLiveData<>();
    private final MutableLiveData<LoadState> loadStateLiveData = new MutableLiveData<>(LoadState.LOADING);

    @Inject
    public MySubscriptionsViewModel(AnitubeRepository repository, PreferencesHelper preferencesHelper) {
        this.repository = repository;
        this.preferencesHelper = preferencesHelper;
    }

    public LiveData<List<SubscriptionModel>> getSubscriptions() {
        return subscriptionsLiveData;
    }

    public LiveData<LoadState> getLoadState() {
        return loadStateLiveData;
    }

    public void loadSubscriptions() {
        if (!preferencesHelper.isLogin()) {
            loadStateLiveData.setValue(LoadState.DONE);
            subscriptionsLiveData.setValue(new ArrayList<>());
            return;
        }

        disposables.add(repository.getPage(ApiClient.MY_SUBSCRIPTIONS_URl)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .doOnSubscribe(d -> loadStateLiveData.setValue(LoadState.LOADING))
                .subscribe(doc -> {
                    List<SubscriptionModel> list = parser.parseSubscriptions(doc);
                    subscriptionsLiveData.setValue(list);
                    loadStateLiveData.setValue(LoadState.DONE);
                }, throwable -> {
                    loadStateLiveData.setValue(LoadState.ERROR);
                }));
    }

    public void unsubscribe(SubscriptionModel model, SubscriptionBadge badge) {
        if (!preferencesHelper.isLogin() || model == null || badge == null)
            return;

        String dleHash = preferencesHelper.getDleHash();
        disposables.add(repository.unsubscribeSubscription(model.getNewsId(), badge.getTeam(), badge.getType(), dleHash)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    loadSubscriptions();
                }, throwable -> {
                    loadSubscriptions();
                }));
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear();
    }
}
