package com.mrikso.anitube.app.repository;

import android.util.Log;

import com.mrikso.anitube.app.model.ChangeStatusResponse;
import com.mrikso.anitube.app.model.CommentsResponse;
import com.mrikso.anitube.app.model.OrgNameResponse;
import com.mrikso.anitube.app.network.AnitubeApiService;
import com.mrikso.anitube.app.network.ApiClient;
import com.mrikso.anitube.app.network.response.NotificationResponse;
import com.mrikso.anitube.app.network.response.TodayAnimesResponse;
import com.mrikso.anitube.app.utils.ParserUtils;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;

import java.io.IOException;

import javax.inject.Inject;

import io.reactivex.rxjava3.core.Single;
import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Response;

public class AnitubeRepository {
    private final AnitubeApiService anitubeApi;

    @Inject
    public AnitubeRepository(AnitubeApiService anitubeApi) {
        this.anitubeApi = anitubeApi;
    }

    public Single<Document> getHome() {
        return anitubeApi.getHomePage();
    }

    public Single<TodayAnimesResponse> getTodayAnimes() {
        return anitubeApi.getTodayAnimes();
    }

    public Single<Document> getPage(String url) {
        return anitubeApi.getPage(url);
    }

    public Single<Document> getMobilePage(String url) {
        String newUrl = ParserUtils.normalizeUrl(url);
        Log.d("AnitubeRepository", "load page " + newUrl);
        return Single.create(emitter -> {
            OkHttpClient client = new OkHttpClient();
            Request request1 = new Request.Builder()
                    .url(newUrl)
                    .header("User-Agent", ApiClient.MOBILE_USER_AGENT)
                    .build();

            Call call = client.newCall(request1);
            emitter.setCancellable(call::cancel);

            try  {
                try (okhttp3.Response response = call.execute()) {
                    if (response.isSuccessful() || response.code() == 200) {
                        if (response.body() != null) {
                            String html = response.body().string();
                            if (!emitter.isDisposed()) {
                                emitter.onSuccess(Jsoup.parse(html));
                            }
                        } else {
                            if (!emitter.isDisposed()) {
                                emitter.tryOnError(new IOException("Response body is null"));
                            }
                        }
                    } else {
                        if (!emitter.isDisposed()) {
                            emitter.tryOnError(new IOException("Unexpected code " + response));
                        }
                    }
                }
            }
            catch (Exception ex){
                if (!emitter.isDisposed()) {
                    emitter.tryOnError(ex);
                }
            }
        });
       // return anitubeApi.getMobilePage(ApiClient.MOBILE_USER_AGENT, url);
    }

    public Single<Document> getAnimeByPage(int page) {
        return anitubeApi.getAnimeByPage(String.valueOf(page));
    }

    public Single<Response<Document>> login(String username, String password) {
        return anitubeApi.login("submit", username, password);
    }

    public Single<Document> getRamdomAnime() {
        return anitubeApi.getRandomAnime();
    }

    public Single<Document> addOrRemoveFromFavorites(int animeId, boolean isAdd, String dleHash) {
        return anitubeApi.addOrRemoveFromFavorites(animeId, isAdd ? "plus" : "minus", dleHash);
    }

    public Single<ChangeStatusResponse> changeAnimeStatus(int animeId, int viewStatus, String referer) {
        return anitubeApi.changeAnimeStatus(referer, animeId, viewStatus);
    }

    public Single<String> getPlaylist(String referer, int animeId, String dleHash) {
        return anitubeApi.getPlaylist(referer, animeId, "playlist", dleHash);
    }

    public Single<CommentsResponse> getCommentsForAnime(int page, int animeId) {
        return anitubeApi.getCommentsForAnime(page, animeId);
    }

    public Single<OrgNameResponse> getOrgName(String referer, int animeId) {
        return anitubeApi.getOrgName(referer, animeId);
    }

    public Single<NotificationResponse> getNotificationsBadge(String dleHash) {
        return anitubeApi.getNotifications("badge", "false", dleHash);
    }

    public Single<NotificationResponse> getNotificationsList(String dleHash) {
        return anitubeApi.getNotifications("list", "false", dleHash);
    }

    public Single<NotificationResponse> markNotificationRead(String notifId, String dleHash) {
        return anitubeApi.getNotifications("read", notifId, dleHash);
    }

    public Single<NotificationResponse> markNotificationUnread(String notifId, String dleHash) {
        return anitubeApi.getNotifications("unread", notifId, dleHash);
    }

    public Single<NotificationResponse> deleteNotification(String notifId, String dleHash) {
        return anitubeApi.getNotifications("delete", notifId, dleHash);
    }

    public Single<NotificationResponse> markAllNotificationsRead(String dleHash) {
        return anitubeApi.getNotifications("full_read", null, dleHash);
    }

    public Single<NotificationResponse> deleteAllNotifications(String dleHash) {
        return anitubeApi.getNotifications("full_delete", null, dleHash);
    }

    public Single<NotificationResponse> toggleAnimeSubscription(int animeId, boolean subscribe, String dleHash) {
        String subaction = subscribe ? "all" : "none";
        return anitubeApi.setSubscription(animeId, "set_subscription", "*", subaction, dleHash);
    }

    public Single<NotificationResponse> getSubscribeOptions(int animeId, String dleHash) {
        return anitubeApi.getSubscribeOptions(animeId, "subscribe_options", dleHash);
    }

    public Single<NotificationResponse> setAnimeTeamSubscription(int animeId, String team, String value, String dleHash) {
        return anitubeApi.setSubscription(animeId, "set_subscription", team, value, dleHash);
    }

    public Single<NotificationResponse> unsubscribeSubscription(int newsId, String team, String type, String dleHash) {
        return anitubeApi.setSubscription(newsId, "unsubscribe", team, type, dleHash);
    }

    /*public Single<Document> checkName(String name, String dleHash) {
        return anitubeApi.checkName(name, dleHash);
    }

    public Single<Document> resetPassword(String lostName, String recaptchaResponse) {
        return anitubeApi.resetPassword(lostName, recaptchaResponse, "", "submit_lost");
    }

    public Single<Document> register(String name, String password, String email, String recaptchaResponse) {
        return anitubeApi.register(name, password, password, email, recaptchaResponse, "", "submit_reg", "register");
    }*/
}
