package com.mianyupro.client.core.host

import com.mianyupro.client.core.commerce.PromoCodeHostData
import com.mianyupro.client.core.network.ApiResponse
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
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

    @GET("promo_code/host/{id}/promo_code")
    suspend fun hostPromoCodes(@Path("id") id: Long): ApiResponse<PromoCodeHostData>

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

    @PUT("host/{id}/auto_release_time")
    suspend fun updateAutoReleaseTime(
        @Path("id") id: Long,
        @Body body: AutoReleaseRequest,
    ): ApiResponse<JsonElement>

    @GET("host/{id}/on_demand_to_recurring_prepayment")
    suspend fun onDemandToRecurringPrice(@Path("id") id: Long): ApiResponse<OnDemandDurationsData>

    @POST("host/{id}/on_demand_to_recurring_prepayment")
    suspend fun onDemandToRecurring(
        @Path("id") id: Long,
        @Body body: DurationIdRequest,
    ): ApiResponse<CreatedOrderData>

    @GET("host/{id}/recurring_prepayment_to_on_demand")
    suspend fun recurringToOnDemandPrice(@Path("id") id: Long): ApiResponse<OnDemandPriceData>

    @POST("host/{id}/recurring_prepayment_to_on_demand")
    suspend fun recurringToOnDemand(
        @Path("id") id: Long,
        @Body body: JsonObject = JsonObject(emptyMap()),
    ): ApiResponse<JsonElement>

    @DELETE("host/{id}/recurring_prepayment_to_on_demand")
    suspend fun cancelRecurringToOnDemand(@Path("id") id: Long): ApiResponse<JsonElement>

    @GET("host/{id}/renew")
    suspend fun renewOptions(@Path("id") id: Long): ApiResponse<RenewOptionsData>

    @POST("host/{id}/renew")
    suspend fun renew(
        @Path("id") id: Long,
        @Body body: RenewRequest,
    ): ApiResponse<CreatedOrderData>

    @GET("host/{id}/product_upgrade")
    suspend fun upgradeProducts(@Path("id") id: Long): ApiResponse<UpgradeProductList>

    @GET("host/{id}/product_upgrade/config")
    suspend fun upgradeConfig(
        @Path("id") id: Long,
        @Query("product_id") productId: Long,
    ): ApiResponse<JsonObject>

    @POST("host/{id}/product_upgrade/price")
    suspend fun upgradePrice(
        @Path("id") id: Long,
        @Body body: JsonObject,
    ): ApiResponse<JsonObject>

    @POST("host/{id}/product_upgrade/order")
    suspend fun upgradeOrder(
        @Path("id") id: Long,
        @Body body: JsonObject,
    ): ApiResponse<CreatedOrderData>

    @GET
    suspend fun getRaw(@Url url: String): ApiResponse<JsonElement>

    @POST
    suspend fun postRaw(@Url url: String, @Body body: JsonObject = JsonObject(emptyMap())): ApiResponse<JsonElement>

    @PUT
    suspend fun putRaw(@Url url: String, @Body body: JsonObject = JsonObject(emptyMap())): ApiResponse<JsonElement>

    @HTTP(method = "DELETE", path = "", hasBody = true)
    suspend fun deleteRaw(@Url url: String, @Body body: JsonObject = JsonObject(emptyMap())): ApiResponse<JsonElement>
}
