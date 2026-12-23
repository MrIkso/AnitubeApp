package com.mrikso.anitube.app.paging;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.paging.PagingState;
import androidx.paging.rxjava3.RxPagingSource;

import com.google.common.base.Strings;
import com.mrikso.anitube.app.model.NotificationModel;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.parser.AllNotificationsParser;
import com.mrikso.anitube.app.repository.AnitubeRepository;

import org.jetbrains.annotations.NotNull;

import java.util.List;

import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers;
import io.reactivex.rxjava3.core.Single;
import io.reactivex.rxjava3.schedulers.Schedulers;

public class NotificationsPagingSource extends RxPagingSource<Integer, NotificationModel> {
    @NonNull
    private final AnitubeRepository repository;
    private final String category;
    private final AllNotificationsParser parser = new AllNotificationsParser();

    public NotificationsPagingSource(@NonNull AnitubeRepository repository, String category) {
        this.repository = repository;
        this.category = category;
    }

    @NotNull
    @Override
    public Single<LoadResult<Integer, NotificationModel>> loadSingle(@NotNull LoadParams<Integer> loadParams) {
        int page = loadParams.getKey() != null ? loadParams.getKey() : 1;

        String url = ApiClient.ALL_NOTIFICATIONS_URl;
        if (page > 1) {
            url = ApiClient.BASE_URL + "/notifications/page/" + page + "/?do=notifications";
        }
        if (!Strings.isNullOrEmpty(category)) {
            url += (url.contains("?") ? "&" : "?") + "category=" + category;
        }

        return repository.getPage(url)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .map(doc -> {
                    AllNotificationsParser.AllNotificationsResult result = parser.parse(doc);
                    return toLoadResult(result.notifications, result.hasNextPage, page);
                })
                .onErrorReturn(LoadResult.Error::new);
    }

    private LoadResult<Integer, NotificationModel> toLoadResult(List<NotificationModel> data, boolean hasNextPage, int page) {
        Integer nextKey = hasNextPage ? page + 1 : null;
        return new LoadResult.Page<>(data, null, nextKey);
    }

    @Nullable
    @Override
    public Integer getRefreshKey(@NotNull PagingState<Integer, NotificationModel> state) {
        Integer anchorPosition = state.getAnchorPosition();
        if (anchorPosition == null) {
            return null;
        }
        LoadResult.Page<Integer, NotificationModel> anchorPage = state.closestPageToPosition(anchorPosition);
        if (anchorPage == null) {
            return null;
        }
        Integer prevKey = anchorPage.getPrevKey();
        if (prevKey != null) {
            return prevKey + 1;
        }
        Integer nextKey = anchorPage.getNextKey();
        if (nextKey != null) {
            return nextKey - 1;
        }
        return null;
    }
}
