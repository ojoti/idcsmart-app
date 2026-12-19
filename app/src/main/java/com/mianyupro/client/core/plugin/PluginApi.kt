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
}
