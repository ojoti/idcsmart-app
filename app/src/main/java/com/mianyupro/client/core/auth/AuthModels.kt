package com.mianyupro.client.core.auth

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class LoginRequest(
    val type: String,
    val account: String,
    @SerialName("phone_code") val phoneCode: String? = null,
    val code: String? = null,
    val password: String? = null,
    @SerialName("remember_password") val rememberPassword: String? = null,
    val captcha: String? = null,
    val token: String? = null,
    @SerialName("security_verify_method") val securityVerifyMethod: String? = null,
    @SerialName("security_verify_value") val securityVerifyValue: String? = null,
    @SerialName("security_verify_token") val securityVerifyToken: String? = null,
    @SerialName("certify_id") val certifyId: String? = null,
)

@Serializable
data class LoginData(
    val jwt: String? = null,
    @SerialName("need_security_verify") val needSecurityVerify: Boolean = false,
    @SerialName("client_id") val clientId: Long? = null,
    @SerialName("available_methods") val availableMethods: List<VerifyMethod> = emptyList(),
    val captcha: Int? = null,
)

@Serializable
data class VerifyMethod(
    val value: String,
    val label: String = "",
    val tip: String = "",
    val account: String = "",
    @SerialName("phone_code") val phoneCode: String = "",
    @SerialName("security_verify_token") val securityVerifyToken: String = "",
)

@Serializable
data class ExceptionCertCreateRequest(
    val account: String,
    @SerialName("phone_code") val phoneCode: String? = null,
    @SerialName("security_verify_token") val securityVerifyToken: String,
)

@Serializable
data class ExceptionCertCreateData(
    @SerialName("certify_id") val certifyId: JsonElement? = null,
    @SerialName("certify_url") val certifyUrl: String = "",
) {
    val certifyIdText: String
        get() = (certifyId as? JsonPrimitive)
            ?.takeIf { it !is JsonNull }
            ?.contentOrNull
            .orEmpty()
}

@Serializable
data class ExceptionCertStatusData(
    @SerialName("verify_status") val verifyStatus: Int = 0,
)

@Serializable
data class RegisterRequest(
    val type: String,
    val account: String,
    @SerialName("phone_code") val phoneCode: String? = null,
    val username: String? = null,
    val code: String,
    val password: String,
    @SerialName("re_password") val rePassword: String,
)

@Serializable
data class PasswordResetRequest(
    val type: String,
    val account: String,
    @SerialName("phone_code") val phoneCode: String? = null,
    val code: String,
    val password: String,
    @SerialName("re_password") val rePassword: String,
)

@Serializable
data class CodeRequest(
    val action: String,
    @SerialName("phone_code") val phoneCode: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val captcha: String? = null,
    val token: String? = null,
)

@Serializable
data class CaptchaImage(
    val base64: String,
    val token: String,
)

@Serializable
data class CaptchaData(
    val html: String? = null,
)