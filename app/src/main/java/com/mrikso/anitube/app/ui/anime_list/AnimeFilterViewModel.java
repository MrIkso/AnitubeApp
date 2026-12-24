package com.mrikso.anitube.app.ui.anime_list;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.model.SimpleModel;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.parser.AnimeFilterParser;
import com.mrikso.anitube.app.repository.AnitubeRepository;

import org.jsoup.nodes.Document;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.annotations.NonNull;
import io.reactivex.rxjava3.core.SingleObserver;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import io.reactivex.rxjava3.schedulers.Schedulers;
import okhttp3.HttpUrl;

@HiltViewModel
public class AnimeFilterViewModel extends ViewModel {
    private final CompositeDisposable compositeDisposable = new CompositeDisposable();
    private final AnitubeRepository repository;
    private final AnimeFilterParser parser = new AnimeFilterParser();

    private final MutableLiveData<List<SimpleModel>> genres = new MutableLiveData<>();
    private final MutableLiveData<List<String>> years = new MutableLiveData<>();
    private final MutableLiveData<LoadState> loadState = new MutableLiveData<>(LoadState.LOADING);

    // Filter states
    private String sort = "date";
    private String dir = "desc";
    private final List<String> selectedTr = new ArrayList<>();
    private final List<String> selectedTypes = new ArrayList<>();
    private final List<String> selectedGenres = new ArrayList<>();
    private final List<String> selectedLists = new ArrayList<>();
    private String yearFrom = "";
    private String yearTo = "";
    private String season = "";
    private String rating = "";
    private String status = "";
    private String time = "";

    @Inject
    public AnimeFilterViewModel(AnitubeRepository repository) {
        this.repository = repository;
        loadFilterData();
    }

    public void loadFilterData() {
        loadState.setValue(LoadState.LOADING);
        repository.getPage(ApiClient.ANIME_PAGE_URL)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new SingleObserver<Document>() {
                    @Override
                    public void onSubscribe(@NonNull Disposable d) {
                        compositeDisposable.add(d);
                    }

                    @Override
                    public void onSuccess(@NonNull Document document) {
                        List<SimpleModel> parsedGenres = parser.parseGenres(document);
                        List<String> parsedYears = parser.parseYears(document);
                        genres.setValue(parsedGenres);
                        years.setValue(parsedYears);
                        loadState.setValue(LoadState.DONE);
                    }

                    @Override
                    public void onError(@NonNull Throwable e) {
                        e.printStackTrace();
                        loadState.setValue(LoadState.ERROR);
                    }
                });
    }

    public String buildFilterUrl() {
        HttpUrl.Builder urlBuilder = HttpUrl.parse(ApiClient.ANIME_FILTERED_PAGE_URL).newBuilder();
        urlBuilder.addQueryParameter("sort", sort);
        urlBuilder.addQueryParameter("dir", dir);

        for (String tr : selectedTr) {
            urlBuilder.addQueryParameter("tr[]", tr);
        }
        for (String type : selectedTypes) {
            urlBuilder.addQueryParameter("type[]", type);
        }
        if (!yearFrom.isEmpty() && !yearFrom.equals("будь-який")) {
            urlBuilder.addQueryParameter("yf", yearFrom);
        }
        if (!yearTo.isEmpty() && !yearTo.equals("будь-який")) {
            urlBuilder.addQueryParameter("yt", yearTo);
        }
        if (!season.isEmpty()) {
            urlBuilder.addQueryParameter("season", season);
        }
        if (!rating.isEmpty()) {
            urlBuilder.addQueryParameter("rating", rating);
        }
        if (!status.isEmpty()) {
            urlBuilder.addQueryParameter("status", status);
        }
        if (!time.isEmpty()) {
            urlBuilder.addQueryParameter("time", time);
        }
        for (String listId : selectedLists) {
            urlBuilder.addQueryParameter("list[]", listId);
        }
        for (String genreId : selectedGenres) {
            urlBuilder.addQueryParameter("genre[]", genreId);
        }
        return urlBuilder.build().toString();
    }

    public LiveData<List<SimpleModel>> getGenres() {
        return genres;
    }

    public LiveData<List<String>> getYears() {
        return years;
    }

    public LiveData<LoadState> getLoadState() {
        return loadState;
    }

    public void setSort(String sort) {
        this.sort = sort;
    }

    public void setDir(String dir) {
        this.dir = dir;
    }

    public List<String> getSelectedTr() {
        return selectedTr;
    }

    public List<String> getSelectedTypes() {
        return selectedTypes;
    }

    public List<String> getSelectedGenres() {
        return selectedGenres;
    }

    public List<String> getSelectedLists() {
        return selectedLists;
    }

    public void setYearFrom(String yearFrom) {
        this.yearFrom = yearFrom;
    }

    public void setYearTo(String yearTo) {
        this.yearTo = yearTo;
    }

    public void setSeason(String season) {
        this.season = season;
    }

    public void setRating(String rating) {
        this.rating = rating;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void setTime(String time) {
        this.time = time;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        compositeDisposable.dispose();
    }
}
