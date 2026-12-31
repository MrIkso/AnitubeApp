package com.mrikso.anitube.app.ui.detail;

import android.util.Log;
import android.widget.Toast;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.App;
import com.mrikso.anitube.app.model.AnimeDetailsModel;
import com.mrikso.anitube.app.model.AnimeMobileDetailsModel;
import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.network.response.NotificationResponse;
import com.mrikso.anitube.app.parser.DetailsAnimeParser;
import com.mrikso.anitube.app.repository.AnitubeRepository;
import com.mrikso.anitube.app.repository.HikkaRepository;
import com.mrikso.anitube.app.utils.FileCache;
import com.mrikso.anitube.app.utils.InternetConnection;
import com.mrikso.anitube.app.utils.ParserUtils;
import com.mrikso.anitube.app.utils.PreferencesHelper;

import org.jsoup.nodes.Document;

import java.io.IOException;
import java.util.concurrent.Executors;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.observers.DisposableSingleObserver;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class DetailsAnimeFragmentViewModel extends ViewModel {
    private final String TAG = "DetailsAnimeFragmentViewModel";

    private final CompositeDisposable compositeDisposable = new CompositeDisposable();
    private final AnitubeRepository anitubeRepository;
    private final HikkaRepository hikkaRepository;
    private final MutableLiveData<LoadState> loadSate = new MutableLiveData<>(LoadState.LOADING);
    private MutableLiveData<AnimeDetailsModel> detailsModel;
    private final MutableLiveData<AnimeMobileDetailsModel> mobileDetailsModelMutableLiveData = new MutableLiveData<>(new AnimeMobileDetailsModel());
    private final DetailsAnimeParser parser = new DetailsAnimeParser();
    private final PreferencesHelper preferencesHelper;

    private final MutableLiveData<String> originalName = new MutableLiveData<>();

    @Inject
    public DetailsAnimeFragmentViewModel(AnitubeRepository repository, HikkaRepository hikkaRepository, PreferencesHelper preferencesHelper) {
        this.anitubeRepository = repository;
        this.hikkaRepository = hikkaRepository;
        this.preferencesHelper = preferencesHelper;
    }

    public void loadData(String url) {
        //Log.d(TAG, "loadData called");
        if (detailsModel == null) {
            detailsModel = new MutableLiveData<>();
            loadAnime(url);
            //Log.d(TAG, "loadAnime called");
        }
    }

    public void loadAnime(String url) {
        if (!InternetConnection.isNetworkAvailable(App.getApplication())) {
            loadSate.setValue(LoadState.NO_NETWORK);
            return;
        }
        Disposable disposable = anitubeRepository
                .getPage(url)
                .subscribeOn(Schedulers.io())
                .doOnSubscribe(disposable1 -> {
                    loadSate.postValue(LoadState.LOADING);
                    Log.d(TAG, "start loading");
                })
                .observeOn(AndroidSchedulers.mainThread())
                .subscribeWith(new DisposableSingleObserver<Document>() {
                    @Override
                    public void onSuccess(Document response) {
                        Executors.newSingleThreadExecutor().execute(() -> {
                            try {
                                FileCache.writePage(response.html());
                                ParserUtils.parseDleHash(response.html());
                            } catch (IOException err) {
                                err.printStackTrace();
                            }
                        });
                        Executors.newSingleThreadExecutor().execute(() -> {
                            parseAnimePage(response);
                        });
                    }

                    @Override
                    public void onError(Throwable throwable) {
                        throwable.printStackTrace();
                        loadSate.postValue(LoadState.ERROR);
                    }
                });

        compositeDisposable.add(disposable);

        if (preferencesHelper.isLoadAnimeAdditionalInfo()) {
            loadMobileAnimeDetails(url);
        }
    }

    private void loadMobileAnimeDetails(String url) {
        compositeDisposable.add(anitubeRepository
                .getMobilePage(url)
                .subscribeOn(Schedulers.io())
                .doOnSubscribe(v -> {
                    // loadSate.setValue(new Pair<>(LoadState.LOADING, null));
                    Log.d(TAG, "start mobile loading");
                })
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(
                        response -> {
                            Executors.newSingleThreadExecutor().execute(() -> {
                                parseMobileDetailAnime(response);
                            });
                        },
                        throwable -> {
                            throwable.printStackTrace();
                            //loadSate.postValue(new Pair<>(LoadState.ERROR, null));
                        }));
    }

    public LiveData<LoadState> getLoadState() {
        return loadSate;
    }

    public LiveData<AnimeDetailsModel> getDetails() {
        return detailsModel;
    }

    public LiveData<AnimeMobileDetailsModel> getMobileDetails() {
        return mobileDetailsModelMutableLiveData;
    }

    public void addOrRemoveFromFavorites(int animeId, boolean isAdd) {

        compositeDisposable.add(anitubeRepository
                .addOrRemoveFromFavorites(
                        animeId, isAdd, preferencesHelper.getDleHash())
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(v -> {
                    AnimeDetailsModel newModel = detailsModel.getValue();
                    newModel.setFavorites(isAdd);
                    detailsModel.postValue(newModel);
                }));
    }

    public Single<NotificationResponse> toggleSubscription(int animeId, boolean currentSubscribed) {
        return anitubeRepository.toggleAnimeSubscription(animeId, !currentSubscribed, preferencesHelper.getDleHash());
    }

    public Single<NotificationResponse> getSubscribeOptions(int animeId) {
        return anitubeRepository.getSubscribeOptions(animeId, preferencesHelper.getDleHash());
    }

    public Single<NotificationResponse> setAnimeTeamSubscription(int animeId, String team, String value) {
        return anitubeRepository.setAnimeTeamSubscription(animeId, team, value, preferencesHelper.getDleHash());
    }

    public void changeAnimeStatus(int animeId, int viewStatus, String referer) {
        changeAnimeStatusOnAnitube(animeId, viewStatus, referer);

        if (preferencesHelper.isLogginedToHikka()) {
            changeAnimeStatusOnHikka(animeId, viewStatus);
        }
    }

    private void changeAnimeStatusOnAnitube(int anitubeId, int viewStatus, String referer) {
        compositeDisposable.add(anitubeRepository
                .changeAnimeStatus(anitubeId, viewStatus, referer)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(v -> {
                    Toast.makeText(App.getApplication(), v.getMessage(), Toast.LENGTH_SHORT)
                            .show();
                }));
    }

    private void changeAnimeStatusOnHikka(int anitubeId, int viewStatus) {
        compositeDisposable.add(hikkaRepository
                .getAnimeAndWatchStatus(anitubeId)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(v -> {
                            //Log.d(TAG, v.toString());
                            //   Toast.makeText(App.getApplication(), v.getMessage(), Toast.LENGTH_SHORT)
                            //        .show();
                        },
                        throwable -> {
                            // Обробка помилки
                            Log.e(TAG, ("Error: " + throwable.getMessage()));
                        }));
    }

    public Single<String> openOnHikkaAnime(int anitubeId) {
        return hikkaRepository
                .getAnimeFromHikka(anitubeId)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .map(v -> String.format("%s/%s/%s", ApiClient.HIKKA_URL, v.getDataType(), v.getSlug()))
                .doOnError(throwable -> {
                });
    }

    public void loadOrgName(String referer, int animeId) {
        compositeDisposable.add(
                anitubeRepository.getOrgName(referer, animeId)
                        .subscribeOn(Schedulers.io())
                        .observeOn(AndroidSchedulers.mainThread())
                        .subscribe(
                                response -> {
                                    if (response != null && !Strings.isNullOrEmpty(response.getNameorg())) {
                                        originalName.postValue(response.getNameorg());
                                    }
                                },
                                throwable -> {
                                    throwable.printStackTrace();

                                }
                        )
        );
    }

    public void parseAnimePage(Document document) {
        compositeDisposable.add(
                parser.getDetailsModel(document).subscribeOn(Schedulers.io()).subscribe(v -> {
                    detailsModel.postValue(v);
                    loadSate.postValue(LoadState.DONE);
                }, throwable -> {
                    Log.e(TAG, "failed to parse anime page", throwable);
                    loadSate.postValue(LoadState.ERROR);
                }));
    }

    private void parseMobileDetailAnime(Document response) {
        compositeDisposable.add(parser.getMobileDetailsModel(response)
                .subscribeOn(Schedulers.io())
                .subscribe(v -> {
                    // The main page sets the load state, this one is only an addition to it.
                    mobileDetailsModelMutableLiveData.postValue(v);
                }, throwable -> {
                    Log.e(TAG, throwable.getMessage(), throwable);
                    // throwable.printStackTrace();
                    // loadSate.postValue(LoadState.ERROR);
                })
        );
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        compositeDisposable.dispose();
    }

    public LiveData<String> getOriginalName() {
        return originalName;
    }
}
