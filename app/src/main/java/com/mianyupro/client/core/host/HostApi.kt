package com.mianyupro.client.core.host

import com.mianyupro.client.core.network.ApiResponse
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Url

interface HostApi {

    @GET("index")
    suspend fun index(): ApiResponse<IndexData>

    @GET("index/host")
    suspend fun indexHost(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 10,
    ): ApiResponse<IndexHostPage>

    @GET("ticket/statistic")
    suspend fun ticketStatistic(): ApiResponse<JsonObject>

    @GET("host")
    suspend fun hosts(
        @Query("keywords") keywords: String? = null,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<HostPage>

    @GET("host/{id}")
    suspend fun host(@Path("id") id: Long): ApiResponse<HostDetailWrap>

    @GET("host/{id}/ip")
    suspend fun hostIp(@Path("id") id: Long): ApiResponse<HostIpData>

    @GET("host/{id}/specific_info")
    suspend fun specificInfo(@Path("id") id: Long): ApiResponse<HostSpecificInfo>

    @PUT("host/{id}/notes")
    suspend fun updateNotes(@Path("id") id: Long, @Body body: HostNotesRequest): ApiResponse<JsonElement>

    @POST("host/{id}/module/suspend")
    suspend fun suspend(@Path("id") id: Long, @Body body: SuspendRequest): ApiResponse<JsonElement>

    @POST("host/{id}/module/unsuspend")
    suspend fun unsuspend(
        @Path("id") id: Long,
        @Body body: JsonObject = JsonObject(emptyMap()),
    ): ApiResponse<JsonElement>

    @GET("host/{id}/view")
    suspend fun hostView(@Path("id") id: Long): ApiResponse<HostViewData>

    @GET
    suspend fun getRaw(@Url url: String): ApiResponse<JsonElement>

    @POST
    suspend fun postRaw(@Url url: String, @Body body: JsonObject = JsonObject(emptyMap())): ApiResponse<JsonElement>
}
