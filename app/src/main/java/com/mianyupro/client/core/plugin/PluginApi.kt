package com.mianyupro.client.core.plugin

import com.mianyupro.client.core.network.ApiResponse
import com.mianyupro.client.core.ticket.UploadResult
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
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

    @Multipart
    @POST("upload")
    suspend fun upload(@Part file: MultipartBody.Part): ApiResponse<UploadResult>

    @GET("auth")
    suspend fun authList(): ApiResponse<AuthListData>

    @GET("module")
    suspend fun moduleList(): ApiResponse<ModuleListData>

    @GET("sub_account")
    suspend fun subAccounts(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 50,
    ): ApiResponse<SubAccountPage>

    @GET("sub_account/{id}")
    suspend fun subAccountDetail(@Path("id") id: Long): ApiResponse<SubAccountDetailWrap>

    @POST("sub_account")
    suspend fun createSubAccount(@Body request: SubAccountSaveRequest): ApiResponse<JsonElement>

    @PUT("sub_account/{id}")
    suspend fun updateSubAccount(
        @Path("id") id: Long,
        @Body request: SubAccountSaveRequest,
    ): ApiResponse<JsonElement>

    @DELETE("sub_account/{id}")
    suspend fun deleteSubAccount(@Path("id") id: Long): ApiResponse<JsonElement>

    @PUT("sub_account/{id}/status")
    suspend fun updateSubAccountStatus(
        @Path("id") id: Long,
        @Body request: SubAccountStatusRequest,
    ): ApiResponse<JsonElement>

    @GET("certification/info")
    suspend fun certificationInfo(): ApiResponse<CertificationInfo>

    @GET("certification/plugin")
    suspend fun certificationPlugins(): ApiResponse<CertPluginList>

    @GET("certification/custom_fields")
    suspend fun certificationCustomFields(
        @Query("name") name: String,
        @Query("type") type: String,
    ): ApiResponse<CertCustomFieldData>

    @POST("certification/person")
    suspend fun certificationPerson(@Body request: CertPersonRequest): ApiResponse<JsonElement>

    @POST("certification/company")
    suspend fun certificationCompany(@Body request: CertCompanyRequest): ApiResponse<JsonElement>

    @GET("certification/plugin/config")
    suspend fun certificationPluginConfig(
        @Query("name") name: String,
        @Query("type") type: String,
    ): ApiResponse<CertPluginConfig>

    @POST("certification/plugin/order")
    suspend fun certificationPluginOrder(@Body request: CertOrderRequest): ApiResponse<CertOrderData>

    @GET("certification/auth")
    suspend fun certificationAuth(): ApiResponse<CertAuthData>

    @GET("certification/status")
    suspend fun certificationStatus(): ApiResponse<CertStatusData>

    @GET("flow_packet/host")
    suspend fun flowPacketHosts(): ApiResponse<JsonElement>

    @GET("flow_packet/mine_grouped")
    suspend fun flowPacketMineGrouped(@Query("host_id") hostId: Long? = null): ApiResponse<JsonElement>

    @GET("flow_packet/captcha_status")
    suspend fun flowPacketCaptchaStatus(): ApiResponse<JsonElement>

    @GET("host/{id}/flow_packet")
    suspend fun hostFlowPackets(@Path("id") hostId: Long): ApiResponse<JsonElement>

    @POST("host/{id}/flow_packet_order")
    suspend fun orderHostFlowPacket(
        @Path("id") hostId: Long,
        @Body body: JsonObject,
    ): ApiResponse<JsonElement>

    @GET("card_recharge/config")
    suspend fun cardRechargeConfig(): ApiResponse<JsonElement>

    @GET("card_recharge/records")
    suspend fun cardRechargeRecords(@Query("limit") limit: Int = 20): ApiResponse<JsonElement>

    @POST("card_recharge/redeem")
    suspend fun cardRechargeRedeem(@Body body: JsonObject): ApiResponse<JsonElement>
}
