package com.mianyupro.client.core.ticket

import com.mianyupro.client.core.network.ApiResponse
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface TicketApi {

    @GET("ticket")
    suspend fun tickets(
        @Query("keywords") keywords: String? = null,
        @Query("status") status: Int? = null,
        @Query("ticket_type_id") ticketTypeId: Long? = null,
        @Query("host_id") hostId: Long? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<TicketPage>

    @GET("ticket/type")
    suspend fun types(): ApiResponse<TicketTypeList>

    @GET("ticket/status")
    suspend fun statuses(): ApiResponse<TicketStatusList>

    @GET("ticket/{id}")
    suspend fun detail(@Path("id") id: Long): ApiResponse<TicketDetailWrap>

    @POST("ticket")
    suspend fun create(@Body body: TicketCreateRequest): ApiResponse<JsonElement>

    @POST("ticket/{id}/reply")
    suspend fun reply(@Path("id") id: Long, @Body body: TicketReplyRequest): ApiResponse<JsonElement>

    @PUT("ticket/{id}/close")
    suspend fun close(
        @Path("id") id: Long,
        @Body body: JsonObject = JsonObject(emptyMap()),
    ): ApiResponse<JsonElement>

    @PUT("ticket/{id}/urge")
    suspend fun urge(
        @Path("id") id: Long,
        @Body body: JsonObject = JsonObject(emptyMap()),
    ): ApiResponse<JsonElement>

    @Multipart
    @POST("upload")
    suspend fun upload(@Part file: MultipartBody.Part): ApiResponse<UploadResult>
}
