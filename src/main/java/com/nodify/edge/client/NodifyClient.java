package com.nodify.edge.client;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface NodifyClient {

    @GET("contents/code/{code}")
    Call<ResponseBody> getContentPayload(
            @Path("code") String code,
            @Query("payloadOnly") boolean payloadOnly,
            @Header("User-Agent") String userAgent
    );

    @GET("contents/code/{code}/file")
    Call<ResponseBody> getContentFile(
            @Path("code") String code,
            @Header("User-Agent") String userAgent
    );
}