package com.mianyupro.client.core.plugin

import com.mianyupro.client.core.network.ApiResponse
import kotlinx.serialization.json.JsonElement
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface PluginApi {

    @GET("ssh_key")
    suspend fun sshKeys(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
    ): ApiResponse<SshKeyPage>

    @POST("ssh_key")
    suspend fun createSshKey(@Body request: SshKeyCreateRequest): ApiResponse<JsonElement>

    @PUT("ssh_key/{id}")
    suspend fun updateSshKey(
        @Path("id") id: Long,
        @Body request: SshKeyUpdateRequest,
    ): ApiResponse<JsonElement>

    @DELETE("ssh_key/{id}")
    suspend fun deleteSshKey(@Path("id") id: Long): ApiResponse<JsonElement>

    @GET("file/folder")
    suspend fun fileFolders(): ApiResponse<FileFolderPage>

    @GET("file")
    suspend fun files(
        @Query("addon_idcsmart_file_folder_id") folderId: Long?,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
    ): ApiResponse<FilePage>

    @GET("file/{id}/download")
    suspend fun fileDownload(@Path("id") id: Long): ApiResponse<FileDownloadData>

    @GET("global_search")
    suspend fun globalSearch(@Query("keywords") keywords: String): ApiResponse<GlobalSearchData>

    @POST("feedback")
    suspend fun feedback(@Body request: FeedbackRequest): ApiResponse<JsonElement>

    @POST("consult")
    suspend fun consult(@Body request: ConsultRequest): ApiResponse<JsonElement>

    @GET("refund")
    suspend fun refundPage(@Query("host_id") hostId: Long): ApiResponse<RefundPageData>

    @POST("refund")
    suspend fun refund(@Body request: RefundApplyRequest): ApiResponse<JsonElement>

    @PUT("refund/{id}/cancel")
    suspend fun cancelRefund(@Path("id") id: Long): ApiResponse<JsonElement>

    @GET("refund/host/{id}/refund")
    suspend fun hostRefundInfo(@Path("id") hostId: Long): ApiResponse<HostRefundInfoData>

    @GET("withdraw/rule/credit")
    suspend fun withdrawRule(): ApiResponse<WithdrawRuleData>

    @GET("withdraw")
    suspend fun withdrawList(
        @Query("status") status: Int? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
    ): ApiResponse<WithdrawPage>

    @POST("withdraw")
    suspend fun applyWithdraw(@Body request: WithdrawApplyRequest): ApiResponse<JsonElement>
}
