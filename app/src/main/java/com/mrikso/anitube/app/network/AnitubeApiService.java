package com.mrikso.anitube.app.network;

import com.mrikso.anitube.app.model.ChangeStatusResponse;
import com.mrikso.anitube.app.model.CommentsResponse;
import com.mrikso.anitube.app.model.OrgNameResponse;
import com.mrikso.anitube.app.network.response.NotificationResponse;
import com.mrikso.anitube.app.network.response.TodayAnimesResponse;

import org.jsoup.nodes.Document;

import io.reactivex.rxjava3.core.Single;
import retrofit2.Response;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Headers;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

public interface AnitubeApiService {

    @GET("/")
    Single<Document> getHomePage();

    @GET("/anime/page/{page}")
    Single<Document> getAnimeByPage(@Path("page") String page);

    @GET
    Single<Document> getPage(@Url String url);

    @GET
    Single<Document> getMobilePage(@Header("User-Agent") String userAgent, @Url String url);

    @GET("/index.php")
    Single<Document> search(@Header("referer") String referer,
                            @Query("do") String doAction, @Query("subaction") String subaction,
                            @Query("story") String story, @Query("page") Integer page);

    @POST("/engine/ajax/controller.php?mod=search")
    @Headers({
            "X-Requested-With: XMLHttpRequest",
            "Content-Type: application/x-www-form-urlencoded"
    })
    @FormUrlEncoded
    Single<String> quickSearch(@Field("story") String story, @Field("dle_hash") String dleHash);

    // https://anitube.in.ua/engine/ajax/playlists.php?news_id=4597&xfield=playlist&user_hash=f6dbfddfd72df5d81c9731a18abdf53742d37bba
    @GET("/engine/ajax/playlists.php")
    @Headers("X-Requested-With: XMLHttpRequest")
    Single<String> getPlaylist(@Header("referer") String referer, @Query("news_id") int newsId, @Query("xfield") String xField, @Query("user_hash") String userHash);

    @GET("/engine/ajax/get_orgname.php")
    @Headers("X-Requested-With: XMLHttpRequest")
    Single<OrgNameResponse> getOrgName(@Header("referer") String referer, @Query("id") int animeId);

    @GET("/engine/ajax/controller.php?mod=today_animes")
    @Headers("X-Requested-With: XMLHttpRequest")
    Single<TodayAnimesResponse> getTodayAnimes();

    @POST("/")
    @FormUrlEncoded
    Single<Response<Document>> login(
            @Field("login") String submit,
            @Field("login_name") String loginName,
            @Field("login_password") String loginPassword);

    @POST("/mylists/")
    @Headers("X-Requested-With: XMLHttpRequest")
    @FormUrlEncoded
    Single<ChangeStatusResponse> changeAnimeStatus(
            @Header("referer") String referer,
            @Field("news_id") int newsId,
            @Field("status_id") int statusId);

    @GET("/mylists/{username}/page/{page}")
    Single<Document> getAllMyLists(@Path("username") String username, @Path("page") int page);

    @GET("/mylists/{username}/seen/page/{page}")
    Single<Document> getSeenList(@Path("username") String username, @Path("page") int page);

    @GET("/mylists/{username}/will/page/{page}")
    Single<Document> getWllList(@Path("username") String username, @Path("page") int page);

    @GET("/mylists/{username}/watch/page/{page}")
    Single<Document> getWatchList(@Path("username") String username, @Path("page") int page);

    @GET("/mylists/{username}/poned/page/{page}")
    Single<Document> getPonedList(@Path("username") String username, @Path("page") int page);

    @GET("/mylists/{username}/aband/page/{page}")
    Single<Document> getAbandList(@Path("username") String username, @Path("page") int page);

    @GET("/favorites/page/{page}")
    Single<Document> getFavorites(@Path("page") int page);

    @GET("/engine/ajax/controller.php?mod=favorites")
    Single<Document> addOrRemoveFromFavorites(
            @Query("fav_id") int favId, @Query("action") String action, @Query("user_hash") String userHash);

    @GET("/collections/page/{page}")
    Single<Document> getCollections(@Path("page") int page);

    @GET("/?do=random_anime")
    Single<Document> getRandomAnime();

    @GET("/engine/ajax/controller.php?mod=comments&skin=smartphone&massact=disable")
    Single<CommentsResponse> getCommentsForAnime(@Query("cstart") int cstart, @Query("news_id") int animeId);

    @POST("/engine/ajax/controller.php?mod=addcomments")
    @Headers({"X-Requested-With: XMLHttpRequest", "Content-Type: application/x-www-form-urlencoded; charset=UTF-8"})
    @FormUrlEncoded
    Single<Document> addComment(@Field("post_id") int postId,
                                @Field(value = "comments", encoded = true) String comments,
                                @Field(value = "name", encoded = true) String name,
                                @Field("mail") String mail,
                                @Field("editor_mode") String editorMode,
                                @Field("skin") String skin,
                                @Field("sec_code") String secCode,
                                @Field("question_answer") String questionAnswer,
                                @Field("g_recaptcha_response") String g_recaptcha_response,
                                @Field("allow_subscribe") int allowSubscribe,
                                @Field("user_hash") String userHash);

    @GET("/engine/ajax/controller.php?mod=notifications")
    @Headers("X-Requested-With: XMLHttpRequest")
    Single<NotificationResponse> getNotifications(
            @Query("action") String action,
            @Query("notif_id") String notifId,
            @Query("user_hash") String userHash
    );

    @GET("/engine/ajax/controller.php?mod=notifications")
    @Headers("X-Requested-With: XMLHttpRequest")
    Single<NotificationResponse> setSubscription(
            @Query("post_id") int postId,
            @Query("subaction") String subaction,
            @Query("team") String team,
            @Query("value") String value,
            @Query("user_hash") String userHash
    );

    @GET("/engine/ajax/controller.php?mod=notifications")
    @Headers("X-Requested-With: XMLHttpRequest")
    Single<NotificationResponse> getSubscribeOptions(
            @Query("post_id") int postId,
            @Query("subaction") String subaction,
            @Query("user_hash") String userHash
    );

    /*@POST("/engine/ajax/controller.php?mod=registration")
    @Headers("X-Requested-With: XMLHttpRequest")
    @FormUrlEncoded
    Single<Document> checkName(@Field("name") String name, @Field("user_hash") String userHash);

    @POST("/index.php?do=register")
    @Headers("X-Requested-With: XMLHttpRequest")
    @FormUrlEncoded
    Single<Document> register(@Field("name") String name, @Field("password1") String password1,
                              @Field("password2") String password2,
                              @Field("email") String email,
                              @Field("g-recaptcha-response") String recaptchaResponse,
                              @Field("g-recaptcha-response") String submit,
                              @Field("submit_reg") String submitReg,
                              @Field("do") String doAction);

    // lostname=user%40gmail.com&g-recaptcha-response=03c&submit=&submit_lost=submit_lost
    @POST("/index.php?do=lostpassword")
    @Headers("X-Requested-With: XMLHttpRequest")

    @FormUrlEncoded
    Single<Document> resetPassword(@Field("lostname") String lostName,
                                   @Field("g-recaptcha-response") String recaptchaResponse,
                                   @Field("submit") String submit,
                                   @Field("submit_lost") String submitLost);*/
}
