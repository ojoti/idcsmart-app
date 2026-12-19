package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountDetail
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.CodeOnlyRequest
import com.mianyupro.client.core.account.CommonConfig
import com.mianyupro.client.core.account.UpdateEmailRequest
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

private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

data class EmailChangeUiState(
    val loading: Boolean = true,
    val account: AccountDetail? = null,
    val common: CommonConfig = CommonConfig(),
    val step: Int = 1,
    val oldCode: String = "",
    val newEmail: String = "",
    val newCode: String = "",
    val verifying: Boolean = false,
    val submitting: Boolean = false,
    val message: String? = null,
    val done: Boolean = false,
    val blocked: Boolean = false,
)

@HiltViewModel
class EmailChangeViewModel @Inject constructor(
    private val repository: AccountRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(EmailChangeUiState())
    val state: StateFlow<EmailChangeUiState> = _state.asStateFlow()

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
                _state.update {
                    it.copy(
                        loading = false,
                        account = account,
                        common = common,
                        step = if (account.email.isBlank()) 2 else 1,
                        blocked = "email" in common.prohibitedFields && account.email.isNotBlank(),
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun setOldCode(value: String) = _state.update {
        it.copy(oldCode = value.filter { c -> c.isDigit() }.take(6), message = null)
    }

    fun setNewEmail(value: String) = _state.update { it.copy(newEmail = value.trim(), message = null) }

    fun setNewCode(value: String) = _state.update {
        it.copy(newCode = value.filter { c -> c.isDigit() }.take(6), message = null)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun consumeDone() = _state.update { it.copy(done = false) }

    suspend fun fetchCaptcha(): CaptchaImage = authRepository.fetchCaptcha()

    suspend fun sendOldCode(captcha: String?, token: String?): ApiResponse<JsonElement> {
        val s = _state.value
        val account = s.account ?: return ApiResponse<JsonElement>(status = 400, msg = "账号信息未加载")
        if (account.email.isBlank()) {
            return ApiResponse<JsonElement>(status = 400, msg = "未绑定邮箱")
        }
        return authRepository.sendCode(
            action = "verify",
            method = AuthRepository.METHOD_EMAIL_CODE,
            account = account.email,
            captcha = captcha,
            captchaToken = token,
        )
    }

    suspend fun sendUpdateCode(captcha: String?, token: String?): ApiResponse<JsonElement> {
        val s = _state.value
        val email = s.newEmail.trim()
        if (!EMAIL_REGEX.matches(email)) {
            return ApiResponse<JsonElement>(status = 400, msg = "请输入正确的邮箱地址")
        }
        return authRepository.sendCode(
            action = "update",
            method = AuthRepository.METHOD_EMAIL_CODE,
            account = email,
            captcha = captcha,
            captchaToken = token,
        )
    }

    fun verifyOld() {
        val s = _state.value
        if (s.verifying || s.blocked) return
        val code = s.oldCode.trim()
        if (code.isBlank()) {
            _state.update { it.copy(message = "请输入验证码") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(verifying = true, message = null) }
            runCatching { repository.api().verifyOldEmail(CodeOnlyRequest(code)) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                verifying = false,
                                step = 2,
                                oldCode = "",
                                message = "原邮箱验证通过，请在 5 分钟内完成新邮箱绑定",
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(verifying = false, message = response.msg.ifBlank { "验证失败" })
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(verifying = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun submit() {
        val s = _state.value
        if (s.submitting || s.blocked) return
        val email = s.newEmail.trim()
        val code = s.newCode.trim()
        val error = when {
            !EMAIL_REGEX.matches(email) -> "请输入正确的邮箱地址"
            code.isBlank() -> "请输入验证码"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching { repository.api().updateEmail(UpdateEmailRequest(email = email, code = code)) }
                .onSuccess { response ->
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
                            it.copy(submitting = false, message = response.msg.ifBlank { "修改失败" })
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(submitting = false, message = e.message ?: "网络异常") }
                }
        }
    }
}
