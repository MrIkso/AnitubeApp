package com.mrikso.anitube.app.ui.similar;

import android.util.Log;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.paging.PagingData;

import com.mrikso.anitube.app.App;
import com.mrikso.anitube.app.model.AnimeReleaseModel;
import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.parser.SimilarAnimeParser;
import com.mrikso.anitube.app.repository.AnitubeRepository;
import com.mrikso.anitube.app.utils.InternetConnection;

import org.jsoup.nodes.Document;

import java.util.List;
import java.util.concurrent.Executors;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.observers.DisposableSingleObserver;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class SimilarAnimeViewModel extends ViewModel {
    private final String TAG = "SimilarAnimeViewModel";

    private final CompositeDisposable compositeDisposable = new CompositeDisposable();
    private final AnitubeRepository anitubeRepository;
    private final MutableLiveData<LoadState> loadSate = new MutableLiveData<>(LoadState.LOADING);
    private final MutableLiveData<PagingData<AnimeReleaseModel>> animePagingData = new MutableLiveData<>();
    private final SimilarAnimeParser parser = new SimilarAnimeParser();

    @Inject
    public SimilarAnimeViewModel(AnitubeRepository repository) {
        this.anitubeRepository = repository;
    }

    public void loadPage(String url) {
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
                                List<AnimeReleaseModel> list = parser.parse(response);
                                if (list != null && !list.isEmpty()) {
                                    PagingData<AnimeReleaseModel> pagingData = PagingData.from(list);
                                    animePagingData.postValue(pagingData);
                                    loadSate.postValue(LoadState.DONE);
                                } else {
                                    animePagingData.postValue(PagingData.empty());
                                    loadSate.postValue(LoadState.DONE);
                                }
                            } catch (Exception e) {
                                e.printStackTrace();
                                loadSate.postValue(LoadState.ERROR);
                            }
                        });
                    }

                    @Override
                    public void onError(Throwable throwable) {
                        throwable.printStackTrace();
                        loadSate.postValue(LoadState.ERROR);
                    }
                });

        compositeDisposable.add(disposable);
    }

    public LiveData<PagingData<AnimeReleaseModel>> getAnimePagingData() {
        return animePagingData;
    }

    public LiveData<LoadState> getLoadState() {
        return loadSate;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        compositeDisposable.dispose();
    }
}
