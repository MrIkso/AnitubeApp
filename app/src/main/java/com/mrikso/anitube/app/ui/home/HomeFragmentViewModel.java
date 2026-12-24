package com.mrikso.anitube.app.ui.home;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.mrikso.anitube.app.App;
import com.mrikso.anitube.app.R;
import com.mrikso.anitube.app.model.ActionModel;
import com.mrikso.anitube.app.model.AnimeReleaseModel;
import com.mrikso.anitube.app.model.BaseAnimeModel;
import com.mrikso.anitube.app.model.CollectionModel;
import com.mrikso.anitube.app.model.InteresingModel;
import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.model.SimpleModel;
import com.mrikso.anitube.app.model.UserModel;

import com.mrikso.anitube.app.parser.HomePageParser;
import com.mrikso.anitube.app.repository.AnitubeRepository;
import com.mrikso.anitube.app.repository.UserProfileRepository;
import com.mrikso.anitube.app.utils.CookieSaver;
import com.mrikso.anitube.app.utils.InternetConnection;
import com.mrikso.anitube.app.utils.PreferencesHelper;

import org.jsoup.nodes.Document;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class HomeFragmentViewModel extends ViewModel {
    private final String TAG = "HomeFragmentViewModel";

    private final AnitubeRepository repository;
    private final UserProfileRepository userProfileRepository;

    private final CompositeDisposable disposables = new CompositeDisposable();
    private final MutableLiveData<LoadState> loadSate = new MutableLiveData<>(LoadState.LOADING);
    private final MutableLiveData<List<InteresingModel>> interesingAnime = new MutableLiveData<>(null);
    private final MutableLiveData<List<BaseAnimeModel>> bestAnime = new MutableLiveData<>(null);
    private final MutableLiveData<List<AnimeReleaseModel>> newAnime = new MutableLiveData<>(null);
    private final MutableLiveData<List<CollectionModel>> newCollections = new MutableLiveData<>(null);
    private final MutableLiveData<List<SimpleModel>> yearsList = new MutableLiveData<>(null);
    private final MutableLiveData<List<SimpleModel>> genresList = new MutableLiveData<>(null);
    private final MutableLiveData<List<ActionModel>> actionList = new MutableLiveData<>(null);
    private final MutableLiveData<UserModel> userData = new MutableLiveData<>(null);
    private final MutableLiveData<Integer> badgeCount = new MutableLiveData<>(0);

    private final HomePageParser homePageParser;
    private boolean singleLoad = false;

    @Inject
    public HomeFragmentViewModel(AnitubeRepository repository, UserProfileRepository userProfileRepository, HomePageParser homePageParser) {
        this.repository = repository;
        this.userProfileRepository = userProfileRepository;
        this.homePageParser = homePageParser;
        initUserProfileSubscription();
    }

    private void initUserProfileSubscription() {
        disposables.add(userProfileRepository.getUserModelPublishSubject()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(userData::postValue));
    }

    public void loadHome() {
        if (!singleLoad) {
            loadData();
            createActionList();
            singleLoad = true;
        }
    }

    public void reloadHome() {
        loadData();
    }

    private void loadData() {
        if (!InternetConnection.isNetworkAvailable(App.getApplication())) {
            loadSate.setValue(LoadState.NO_NETWORK);
            return;
        }
        CookieSaver.fetchAndSaveCookies(App.getApplication(), null);
        fetchBadgeCount();
        Disposable disposable = repository
                .getHome()
                .subscribeOn(Schedulers.io())
                .doOnSubscribe(disposable1 -> {
                    loadSate.setValue(LoadState.LOADING);
                })
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        response -> Executors.newSingleThreadExecutor().execute(() -> {
                            parseHomePage(response);
                        }),
                        throwable -> {
                            Log.d(TAG, throwable.toString());
                            loadSate.setValue(LoadState.ERROR);
                        });

        disposables.add(disposable);
    }

    private void createActionList() {
        List<ActionModel> actionListModel = new ArrayList<>();
        actionListModel.add(new ActionModel(
                ActionMode.ACTION_MODE_YEARS, R.string.release_calendar, App.getApplication().getColor(R.color.material_deep_orange)));
        actionListModel.add(
                new ActionModel(ActionMode.ACTION_MODE_GENRES, R.string.release_genres, App.getApplication().getColor(R.color.material_light_blue)));
        actionListModel.add(new ActionModel(
                ActionMode.ACTION_MODE_RANDOM_ANIME, R.string.random_anime, App.getApplication().getColor(R.color.material_purple)));
        actionListModel.add(new ActionModel(
                ActionMode.ACTION_MODE_LAST_24H_ANIME, R.string.last_24h_anime, App.getApplication().getColor(R.color.material_pink)));

        this.actionList.postValue(actionListModel);
    }

    private void parseHomePage(Document home) {
        homePageParser.parseHome(home);

        interesingAnime.postValue(homePageParser.getInterestingAnime());
        bestAnime.postValue(homePageParser.getBestAnime());
        newAnime.postValue(homePageParser.getLatestReleasesAnime());
        newCollections.postValue(homePageParser.getNewCollectionsList());
        genresList.postValue(homePageParser.getGenresList());
        yearsList.postValue(homePageParser.getCalendarList());

        loadSate.postValue(homePageParser.getLoadState());

        if (PreferencesHelper.getInstance().isLogin()) {
            Executors.newSingleThreadExecutor().execute(() -> {
                userProfileRepository.setUserModel(homePageParser.getUser());
            });
        }
    }

    public void fetchBadgeCount() {
        if (!PreferencesHelper.getInstance().isLogin()) {
            badgeCount.setValue(0);
            return;
        }

        String dleHash = PreferencesHelper.getInstance().getDleHash();
        disposables.add(repository.getNotificationsBadge(dleHash)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    if (response != null) {
                        badgeCount.setValue(response.getNoticeCount());
                    }
                }, throwable -> {
                    // Ignore background badge errors
                }));
    }

    public LiveData<LoadState> getLoadState() {
        return loadSate;
    }

    public LiveData<List<InteresingModel>> getInteresingAnime() {
        return interesingAnime;
    }

    public LiveData<List<BaseAnimeModel>> getBestAnime() {
        return bestAnime;
    }

    public LiveData<List<AnimeReleaseModel>> getNewAnime() {
        return newAnime;
    }

    public LiveData<List<CollectionModel>> getNewACollections() {
        return newCollections;
    }

    public LiveData<List<SimpleModel>> getYearsList() {
        return yearsList;
    }

    public LiveData<List<SimpleModel>> getGenresList() {
        return genresList;
    }

    public LiveData<UserModel> getUserData() {
        return userData;
    }

    public LiveData<List<ActionModel>> getActionList() {
        return actionList;
    }

    public LiveData<Integer> getBadgeCount() {
        return badgeCount;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.dispose();
    }
}
