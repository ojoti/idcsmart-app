package com.mianyupro.client.core.account

import com.mianyupro.client.core.network.ApiResponse
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface AccountApi {

    @GET("account")
    suspend fun account(): ApiResponse<AccountWrap>

    @PUT("account")
    suspend fun updateAccount(@Body request: AccountUpdateRequest): ApiResponse<JsonElement>

    @PUT("account/phone/old")
    suspend fun verifyOldPhone(@Body request: CodeOnlyRequest): ApiResponse<JsonElement>

    @PUT("account/phone")
    suspend fun updatePhone(@Body request: UpdatePhoneRequest): ApiResponse<JsonElement>

    @PUT("account/email/old")
    suspend fun verifyOldEmail(@Body request: CodeOnlyRequest): ApiResponse<JsonElement>

    @PUT("account/email")
    suspend fun updateEmail(@Body request: UpdateEmailRequest): ApiResponse<JsonElement>

    @PUT("account/password")
    suspend fun updatePassword(@Body request: UpdatePasswordRequest): ApiResponse<JsonElement>

    @PUT("account/password/code")
    suspend fun updatePasswordByCode(@Body request: CodeUpdatePasswordRequest): ApiResponse<JsonElement>

    @PUT("account/operate_password")
    suspend fun updateOperatePassword(@Body request: OperatePasswordRequest): ApiResponse<JsonElement>

    @GET("account/traffic_warning")
    suspend fun trafficWarning(@Query("module") module: String): ApiResponse<TrafficWarning>

    @PUT("account/traffic_warning")
    suspend fun updateTrafficWarning(@Body request: TrafficWarningUpdate): ApiResponse<JsonElement>

    @GET("account/credit/freeze")
    suspend fun freezeList(): ApiResponse<FreezePage>

    @POST("account/credit/remind")
    suspend fun creditRemind(@Body request: CreditRemindRequest): ApiResponse<JsonElement>

    @GET("credit")
    suspend fun creditRecords(
        @Query("type") type: String?,
        @Query("keywords") keywords: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<CreditPage>

    @GET("api")
    suspend fun apiKeys(): ApiResponse<ApiKeyPage>

    @POST("api")
    suspend fun createApiKey(@Body request: CreateApiKeyRequest): ApiResponse<CreatedApiKey>

    @PUT("api/{id}/white_list")
    suspend fun updateApiWhitelist(
        @Path("id") id: Long,
        @Body request: ApiWhitelistRequest,
    ): ApiResponse<JsonElement>

    @DELETE("api/{id}")
    suspend fun deleteApiKey(@Path("id") id: Long): ApiResponse<JsonElement>

    @GET("transaction")
    suspend fun transactions(
        @Query("type") type: String?,
        @Query("keywords") keywords: String?,
        @Query("gateway") gateway: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<TransactionPage>

    @GET("log")
    suspend fun logs(
        @Query("type") type: String?,
        @Query("keywords") keywords: String?,
        @Query("page") page: Int,
        @Query("limit") limit: Int,
    ): ApiResponse<LogPage>

    @GET("country")
    suspend fun countries(@Query("keywords") keywords: String?): ApiResponse<CountryPage>

    @GET("common")
    suspend fun common(): ApiResponse<CommonConfig>
}
