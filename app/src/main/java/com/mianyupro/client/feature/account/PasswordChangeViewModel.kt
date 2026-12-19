package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountDetail
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.CodeUpdatePasswordRequest
import com.mianyupro.client.core.account.CommonConfig
import com.mianyupro.client.core.account.SecurityVerifyData
import com.mianyupro.client.core.account.UpdatePasswordRequest
import com.mianyupro.client.core.account.parseSecurityVerify
import com.mianyupro.client.core.auth.AuthRepository
import com.mianyupro.client.core.auth.CaptchaImage
import com.mianyupro.client.core.network.ApiResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import javax.inject.Inject

data class PasswordChangeUiState(
    val loading: Boolean = true,
    val account: AccountDetail? = null,
    val common: CommonConfig = CommonConfig(),
    val mode: Int = 0,
    val oldPassword: String = "",
    val newPassword: String = "",
    val confirmPassword: String = "",
    val codeType: String = "email",
    val code: String = "",
    val submitting: Boolean = false,
    val message: String? = null,
    val done: Boolean = false,
    val verifyData: SecurityVerifyData? = null,
    val blocked: Boolean = false,
)

@HiltViewModel
class PasswordChangeViewModel @Inject constructor(
    private val repository: AccountRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PasswordChangeUiState())
    val state: StateFlow<PasswordChangeUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.account == null, message = null) }
            runCatching {
                val api = repository.api()
                coroutineScope {
                    val accountDef = async { api.account() }
                    val commonDef = async { runCatching { api.common() }.getOrNull() }
                    accountDef.await() to commonDef.await()
                }
            }.onSuccess { (accountResponse, commonResponse) ->
                val account = accountResponse.data?.account
                if (accountResponse.status != 200 || account == null) {
                    _state.update {
                        it.copy(loading = false, message = accountResponse.msg.ifBlank { "加载失败" })
                    }
                    return@onSuccess
                }
                val common = commonResponse?.data ?: CommonConfig()
                val defaultType = when {
                    account.email.isNotBlank() -> "email"
                    account.hasPhone -> "phone"
                    else -> "email"
                }
                _state.update {
                    it.copy(
                        loading = false,
                        account = account,
                        common = common,
                        codeType = defaultType,
                        blocked = "password" in common.prohibitedFields,
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun setMode(value: Int) = _state.update {
        it.copy(mode = value, message = null, verifyData = null)
    }

    fun setOldPassword(value: String) = _state.update { it.copy(oldPassword = value, message = null) }
    fun setNewPassword(value: String) = _state.update { it.copy(newPassword = value, message = null) }
    fun setConfirmPassword(value: String) = _state.update { it.copy(confirmPassword = value, message = null) }
    fun setCodeType(value: String) = _state.update { it.copy(codeType = value, message = null) }
    fun setCode(value: String) = _state.update { it.copy(code = value, message = null) }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun dismissVerify() = _state.update { it.copy(verifyData = null) }
    fun consumeDone() = _state.update { it.copy(done = false) }

    suspend fun fetchCaptcha(): CaptchaImage = authRepository.fetchCaptcha()

    suspend fun sendLoginVerifyCode(captcha: String?, token: String?): ApiResponse<JsonElement> {
        val s = _state.value
        val account = s.account ?: return ApiResponse<JsonElement>(status = 400, msg = "账号信息未加载")
        val isEmail = s.codeType == "email"
        if (isEmail && account.email.isBlank()) {
            return ApiResponse<JsonElement>(status = 400, msg = "未绑定邮箱")
        }
        if (!isEmail && !account.hasPhone) {
            return ApiResponse<JsonElement>(status = 400, msg = "未绑定手机号")
        }
        return authRepository.sendCode(
            action = "verify",
            method = if (isEmail) AuthRepository.METHOD_EMAIL_CODE else AuthRepository.METHOD_PHONE_CODE,
            account = if (isEmail) account.email else account.phone,
            phoneCode = if (isEmail) null else account.phoneCode.toString(),
            captcha = captcha,
            captchaToken = token,
        )
    }

    suspend fun sendSecurityVerifyCode(
        method: String,
        account: String,
        captcha: String?,
        token: String?,
    ): ApiResponse<JsonElement> = authRepository.sendCode(
        action = "update_password",
        method = method,
        account = account,
        captcha = captcha,
        captchaToken = token,
    )

    private fun validate(s: PasswordChangeUiState): String? = when {
        s.blocked -> "站点已禁止修改密码"
        s.mode == 0 && s.oldPassword.isBlank() -> "请输入旧密码"
        s.mode == 1 && s.code.isBlank() -> "请输入验证码"
        s.newPassword.length < 6 || s.newPassword.length > 32 -> "新密码长度需为 6-32 位"
        s.newPassword.any { it.isWhitespace() || it.code in 0x4e00..0x9fff } -> "新密码不能包含中文或空格"
        s.mode == 0 && s.newPassword == s.oldPassword -> "新密码不能与旧密码相同"
        s.confirmPassword != s.newPassword -> "两次输入的新密码不一致"
        else -> null
    }

    fun submit() {
        val s = _state.value
        if (s.submitting || s.loading) return
        val error = validate(s)
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        if (s.mode == 0) {
            submitRequest(
                UpdatePasswordRequest(
                    oldPassword = s.oldPassword,
                    newPassword = s.newPassword,
                    repassword = s.confirmPassword,
                ),
            )
        } else {
            viewModelScope.launch {
                _state.update { it.copy(submitting = true, message = null) }
                runCatching {
                    repository.api().updatePasswordByCode(
                        CodeUpdatePasswordRequest(
                            type = s.codeType,
                            code = s.code.trim(),
                            password = s.newPassword,
                            rePassword = s.confirmPassword,
                        ),
                    )
                }.onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                submitting = false,
                                done = true,
                                message = response.msg.ifBlank { "修改成功" },
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(
                                submitting = false,
                                message = response.msg.ifBlank { "修改失败" },
                            )
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(submitting = false, message = e.message ?: "网络异常") }
                }
            }
        }
    }

    fun submitWithVerify(method: String, value: String, certifyId: String?) {
        val s = _state.value
        if (s.submitting) return
        submitRequest(
            UpdatePasswordRequest(
                oldPassword = s.oldPassword,
                newPassword = s.newPassword,
                repassword = s.confirmPassword,
                securityVerifyMethod = method,
                securityVerifyValue = if (method == "certification") null else value,
                certifyId = if (method == "certification") certifyId else null,
            ),
        )
    }

    private fun submitRequest(request: UpdatePasswordRequest) {
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching { repository.api().updatePassword(request) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                submitting = false,
                                done = true,
                                verifyData = null,
                                message = response.msg.ifBlank { "修改成功" },
                            )
                        }
                        return@onSuccess
                    }
                    val verify = parseSecurityVerify(response.data)
                    if (verify != null) {
                        _state.update { it.copy(submitting = false, verifyData = verify, message = null) }
                    } else {
                        _state.update {
                            it.copy(
                                submitting = false,
                                verifyData = null,
                                message = response.msg.ifBlank { "修改失败" },
                            )
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(submitting = false, message = e.message ?: "网络异常") }
                }
        }
    }
}
