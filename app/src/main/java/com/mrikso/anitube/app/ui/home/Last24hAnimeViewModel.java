package com.mrikso.anitube.app.ui.home;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.mrikso.anitube.app.App;
import com.mrikso.anitube.app.model.Anime24hItem;
import com.mrikso.anitube.app.model.LoadState;
import com.mrikso.anitube.app.model.TodayAnimeModel;
import com.mrikso.anitube.app.network.response.TodayAnimeItemDto;
import com.mrikso.anitube.app.network.response.TodayAnimesResponse;
import com.mrikso.anitube.app.repository.AnitubeRepository;
import com.mrikso.anitube.app.utils.InternetConnection;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.schedulers.Schedulers;

@HiltViewModel
public class Last24hAnimeViewModel extends ViewModel {
    private final AnitubeRepository repository;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private final MutableLiveData<List<Anime24hItem>> last24hList = new MutableLiveData<>(null);
    private final MutableLiveData<LoadState> loadState = new MutableLiveData<>(LoadState.LOADING);

    @Inject
    public Last24hAnimeViewModel(AnitubeRepository repository) {
        this.repository = repository;
        if (last24hList.getValue() == null || last24hList.getValue().isEmpty()) {
            loadTodayAnimes();
        } else {
            loadState.setValue(LoadState.DONE);
        }
    }

    public void loadTodayAnimes() {
        if (!InternetConnection.isNetworkAvailable(App.getApplication())) {
            loadState.setValue(LoadState.NO_NETWORK);
            return;
        }

        loadState.setValue(LoadState.LOADING);
        disposables.add(repository.getTodayAnimes()
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(response -> {
                    List<Anime24hItem> items = mapResponseToItems(response);
                    last24hList.setValue(items);
                    loadState.setValue(LoadState.DONE);
                }, throwable -> {
                    loadState.setValue(LoadState.ERROR);
                }));
    }

    private List<Anime24hItem> mapResponseToItems(TodayAnimesResponse response) {
        List<Anime24hItem> items = new ArrayList<>();
        if (response == null || response.getReleasesByDate() == null)
            return items;

        Map<String, Map<String, List<TodayAnimeItemDto>>> releasesByDate = response.getReleasesByDate();
        List<String> sortedDates = new ArrayList<>(releasesByDate.keySet());
        sortedDates.sort((d1, d2) -> d2.compareTo(d1)); // descending date

        for (String date : sortedDates) {
            Map<String, List<TodayAnimeItemDto>> hoursMap = releasesByDate.get(date);
            if (hoursMap != null) {
                List<String> sortedHours = new ArrayList<>(hoursMap.keySet());
                sortedHours.sort((h1, h2) -> Integer.compare(Integer.parseInt(h2), Integer.parseInt(h1))); // descending hour

                for (String hour : sortedHours) {
                    items.add(new Anime24hItem(formatDateHeader(date, hour)));
                    List<TodayAnimeItemDto> dtoList = hoursMap.get(hour);
                    if (dtoList != null) {
                        for (TodayAnimeItemDto dto : dtoList) {
                            TodayAnimeModel model = new TodayAnimeModel(dto.getId(), dto.getTitle(), dto.getPoster(), "/" + dto.getAlt_name());
                            model.setDescriptionSeria(dto.getDseria());
                            model.setEpisode(dto.getEpisode());
                            model.setType(dto.getType());
                            model.setTime(dto.getTime());
                            model.setDate(dto.getDate());
                            model.setTimeAgo(dto.getTimeAgo());
                            model.setDescription(dto.getDescription());
                            items.add(new Anime24hItem(model));
                        }
                    }
                }
            }
        }
        return items;
    }

    private String formatDateHeader(String dateStr, String hour) {
        String formattedDate = dateStr;
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Date date = sdf.parse(dateStr);
            if (date != null) {
                Calendar cal = Calendar.getInstance();
                cal.setTime(date);

                Calendar today = Calendar.getInstance();
                Calendar yesterday = Calendar.getInstance();
                yesterday.add(Calendar.DAY_OF_YEAR, -1);

                if (cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                        cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
                    formattedDate = "Сьогодні";
                } else if (cal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
                        cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)) {
                    formattedDate = "Вчора";
                }
            }
        } catch (Exception e) {
            // fallback to original dateStr
        }
        return formattedDate + ", " + hour + ":00";
    }

    public LiveData<List<Anime24hItem>> getLast24hList() {
        return last24hList;
    }

    public LiveData<LoadState> getLoadState() {
        return loadState;
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.dispose();
    }
}
