package com.mianyupro.client.core.content

import com.mianyupro.client.core.network.ApiResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface ContentApi {

    @GET("announcement/index")
    suspend fun announcements(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<AnnouncementList>

    @GET("announcement/{id}")
    suspend fun announcement(@Path("id") id: Long): ApiResponse<AnnouncementDetailWrap>

    @GET("help/index")
    suspend fun helpIndex(): ApiResponse<HelpIndexData>

    @GET("help")
    suspend fun helps(
        @Query("keywords") keywords: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
    ): ApiResponse<HelpListData>

    @GET("help/{id}")
    suspend fun help(@Path("id") id: Long): ApiResponse<HelpDetailWrap>

    @GET("news")
    suspend fun news(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<NewsList>

    @GET("news/{id}")
    suspend fun newsDetail(@Path("id") id: Long): ApiResponse<NewsDetailWrap>
}
