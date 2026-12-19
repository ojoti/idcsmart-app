package com.mianyupro.client.core.auth

import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.network.ApiClient
import com.mianyupro.client.core.network.ApiResponse
import com.mianyupro.client.core.network.SessionEvents
import kotlinx.serialization.json.JsonElement
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AuthRepository @Inject constructor(
    private val configRepository: ConfigRepository,
    private val tokenStore: TokenStore,
    private val sessionEvents: SessionEvents,
) {
    @Volatile
    private var cached: Pair<String, AuthApi>? = null

    private fun api(): AuthApi {
        val base = configRepository.get().apiBase
        cached?.let { if (it.first == base) return it.second }
        val retrofit = ApiClient.create(
            baseUrl = base,
            tokenProvider = { tokenStore.token() },
            sessionEvents = sessionEvents,
        )
        val service = retrofit.create(AuthApi::class.java)
        cached = base to service
        return service
    }

    suspend fun login(
        mode: String,
        account: String,
        password: String? = null,
        code: String? = null,
        phoneCode: String? = null,
        remember: Boolean = true,
        captcha: String? = null,
        captchaToken: String? = null,
        verifyMethod: String? = null,
        verifyValue: String? = null,
        verifyToken: String? = null,
        certifyId: String? = null,
    ): ApiResponse<LoginData> {
        val cfg = configRepository.get()
        val encryptedPassword = password?.let {
            AesPasswordCipher.encrypt(it, cfg.aesKey, cfg.aesIv)
        }
        val response = api().login(
            LoginRequest(
                type = mode,
                account = account,
                phoneCode = phoneCode,
                code = code,
                password = encryptedPassword,
                rememberPassword = if (remember) "1" else "0",
                captcha = captcha,
                token = captchaToken,
                securityVerifyMethod = verifyMethod,
                securityVerifyValue = verifyValue,
                securityVerifyToken = verifyToken,
                certifyId = certifyId,
            ),
        )
        response.data?.jwt?.let { tokenStore.save(it) }
        return response
    }

    suspend fun register(
        type: String,
        account: String,
        code: String,
        password: String,
        rePassword: String,
        phoneCode: String? = null,
    ): ApiResponse<LoginData> {
        val response = api().register(
            RegisterRequest(
                type = type,
                account = account,
                phoneCode = phoneCode,
                code = code,
                password = password,
                rePassword = rePassword,
            ),
        )
        response.data?.jwt?.let { tokenStore.save(it) }
        return response
    }

    suspend fun resetPassword(
        type: String,
        account: String,
        code: String,
        password: String,
        rePassword: String,
        phoneCode: String? = null,
    ): ApiResponse<JsonElement> = api().passwordReset(
        PasswordResetRequest(
            type = type,
            account = account,
            phoneCode = phoneCode,
            code = code,
            password = password,
            rePassword = rePassword,
        ),
    )

    suspend fun sendCode(
        action: String,
        method: String,
        account: String,
        phoneCode: String? = null,
        captcha: String? = null,
        captchaToken: String? = null,
    ): ApiResponse<JsonElement> = when (method) {
        METHOD_EMAIL_CODE, "email" -> api().sendEmailCode(
            CodeRequest(action = action, email = account, captcha = captcha, token = captchaToken),
        )
        else -> api().sendPhoneCode(
            CodeRequest(
                action = action,
                phone = account,
                phoneCode = phoneCode,
                captcha = captcha,
                token = captchaToken,
            ),
        )
    }

    suspend fun fetchCaptcha(): CaptchaImage = api().captchaRefresh()

    suspend fun createExceptionCertification(
        account: String,
        phoneCode: String?,
        securityVerifyToken: String,
    ): ApiResponse<ExceptionCertCreateData> = api().createExceptionCertification(
        ExceptionCertCreateRequest(
            account = account,
            phoneCode = phoneCode?.takeIf { it.isNotBlank() },
            securityVerifyToken = securityVerifyToken,
        ),
    )

    suspend fun exceptionCertificationStatus(
        account: String,
        phoneCode: String?,
        securityVerifyToken: String,
        certifyId: String,
    ): ApiResponse<ExceptionCertStatusData> = api().exceptionCertificationStatus(
        account = account,
        phoneCode = phoneCode?.takeIf { it.isNotBlank() },
        securityVerifyToken = securityVerifyToken,
        certifyId = certifyId,
    )

    suspend fun logout() {
        runCatching { api().logout() }
        tokenStore.clear()
    }

    companion object {
        const val MODE_PASSWORD = "password"
        const val MODE_CODE = "code"
        const val METHOD_OPERATE_PASSWORD = "operate_password"
        const val METHOD_EMAIL_CODE = "email_code"
        const val METHOD_PHONE_CODE = "phone_code"
        const val METHOD_CERTIFICATION = "certification"
    }
}