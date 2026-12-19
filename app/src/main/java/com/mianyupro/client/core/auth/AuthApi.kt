package com.mianyupro.client.core.auth

import com.mianyupro.client.core.network.ApiResponse
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query

interface AuthApi {

    @POST("login")
    suspend fun login(@Body request: LoginRequest): ApiResponse<LoginData>

    @POST("register")
    suspend fun register(@Body request: RegisterRequest): ApiResponse<LoginData>

    @POST("account/password_reset")
    suspend fun passwordReset(@Body request: PasswordResetRequest): ApiResponse<JsonElement>

    @POST("phone/code")
    suspend fun sendPhoneCode(@Body request: CodeRequest): ApiResponse<JsonElement>

    @POST("email/code")
    suspend fun sendEmailCode(@Body request: CodeRequest): ApiResponse<JsonElement>

    @POST("logout")
    suspend fun logout(): ApiResponse<JsonElement>

    @GET("captcha")
    suspend fun captcha(): ApiResponse<CaptchaData>

    /** tp_captcha 插件的原生刷新接口，返回 data-uri 图片与 token */
    @GET("/captcha/tp_captcha/index/refresh")
    suspend fun captchaRefresh(): CaptchaImage

    @GET("common")
    suspend fun common(): ApiResponse<JsonObject>

    @POST("login/exception/certification/create")
    suspend fun createExceptionCertification(
        @Body request: ExceptionCertCreateRequest,
    ): ApiResponse<ExceptionCertCreateData>

    @GET("login/exception/certification/status")
    suspend fun exceptionCertificationStatus(
        @Query("account") account: String,
        @Query("phone_code") phoneCode: String? = null,
        @Query("security_verify_token") securityVerifyToken: String,
        @Query("certify_id") certifyId: String,
    ): ApiResponse<ExceptionCertStatusData>
}