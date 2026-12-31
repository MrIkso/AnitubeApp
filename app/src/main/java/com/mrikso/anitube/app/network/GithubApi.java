package com.mrikso.anitube.app.network;

import com.mrikso.anitube.app.network.response.ReleaseResponse;

import io.reactivex.rxjava3.core.Single;
import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Streaming;
import retrofit2.http.Url;

public interface GithubApi {
    @GET("/repos/MrIkso/AnitubeApp/releases/latest")
    Single<ReleaseResponse> getLatestRelease();

    @Streaming
    @GET
    Call<ResponseBody> downloadFile(@Url String url);
}
