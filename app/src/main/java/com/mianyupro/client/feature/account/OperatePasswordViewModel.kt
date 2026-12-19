package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountDetail
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.CommonConfig
import com.mianyupro.client.core.account.OperatePasswordRequest
import com.mianyupro.client.core.account.SecurityVerifyData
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

data class OperatePasswordUiState(
    val loading: Boolean = true,
    val account: AccountDetail? = null,
    val common: CommonConfig = CommonConfig(),
    val operatePassword: String = "",
    val reOperatePassword: String = "",
    val submitting: Boolean = false,
    val message: String? = null,
    val verifyData: SecurityVerifyData? = null,
    val done: Boolean = false,
)

@HiltViewModel
class OperatePasswordViewModel @Inject constructor(
    private val repository: AccountRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OperatePasswordUiState())
    val state: StateFlow<OperatePasswordUiState> = _state.asStateFlow()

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
                _state.update {
                    it.copy(
                        loading = false,
                        account = account,
                        common = commonResponse?.data ?: CommonConfig(),
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun setOperatePassword(value: String) = _state.update {
        it.copy(operatePassword = value, message = null)
    }

    fun setReOperatePassword(value: String) = _state.update {
        it.copy(reOperatePassword = value, message = null)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun consumeDone() = _state.update { it.copy(done = false) }
    fun dismissVerify() = _state.update { it.copy(verifyData = null) }

    suspend fun fetchCaptcha(): CaptchaImage = authRepository.fetchCaptcha()

    suspend fun sendSecurityVerifyCode(
        method: String,
        account: String,
        captcha: String?,
        token: String?,
    ): ApiResponse<JsonElement> {
        if (account.isBlank()) {
            return ApiResponse<JsonElement>(status = 400, msg = "未找到可接收验证码的账号")
        }
        return authRepository.sendCode(
            action = "update_operate_password",
            method = method,
            account = account,
            captcha = captcha,
            captchaToken = token,
        )
    }

    private fun validate(): String? {
        val s = _state.value
        val pwd = s.operatePassword
        return when {
            pwd.length !in 6..32 -> "操作密码长度需为 6-32 位"
            pwd.any { it.isWhitespace() || it.code in 0x4e00..0x9fff } -> "操作密码不能包含中文或空格"
            pwd != s.reOperatePassword -> "两次输入的操作密码不一致"
            else -> null
        }
    }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val error = validate()
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        submitRequest(
            OperatePasswordRequest(
                operatePassword = s.operatePassword,
                reOperatePassword = s.reOperatePassword,
            ),
        )
    }

    fun submitWithVerify(method: String, value: String, certifyId: String?) {
        val s = _state.value
        if (s.submitting) return
        submitRequest(
            OperatePasswordRequest(
                operatePassword = s.operatePassword,
                reOperatePassword = s.reOperatePassword,
                securityVerifyMethod = method,
                securityVerifyValue = if (method == "certification") null else value,
                certifyId = if (method == "certification") certifyId else null,
            ),
        )
    }

    private fun submitRequest(request: OperatePasswordRequest) {
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching { repository.api().updateOperatePassword(request) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                submitting = false,
                                done = true,
                                verifyData = null,
                                message = response.msg.ifBlank { "操作密码设置成功" },
                            )
                        }
                        return@onSuccess
                    }
                    val verify = parseSecurityVerify(response.data)
                    if (verify != null) {
                        _state.update {
                            it.copy(submitting = false, verifyData = verify, message = null)
                        }
                    } else {
                        _state.update {
                            it.copy(
                                submitting = false,
                                verifyData = null,
                                message = response.msg.ifBlank { "保存失败" },
                            )
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(submitting = false, message = e.message ?: "网络异常") }
                }
        }
    }
}
