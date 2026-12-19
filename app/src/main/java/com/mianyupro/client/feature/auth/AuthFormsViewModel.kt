package com.mianyupro.client.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthFormState(
    val emailMode: Boolean = true,
    val account: String = "",
    val code: String = "",
    val password: String = "",
    val confirm: String = "",
    val codeSent: Boolean = false,
    val loading: Boolean = false,
    val message: String? = null,
    val done: Boolean = false,
)

abstract class AuthFormViewModel(
    protected val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AuthFormState())
    val state: StateFlow<AuthFormState> = _state.asStateFlow()

    protected abstract val action: String

    fun setEmailMode(value: Boolean) = _state.update { it.copy(emailMode = value, message = null) }
    fun setAccount(value: String) = _state.update { it.copy(account = value, message = null) }
    fun setCode(value: String) = _state.update { it.copy(code = value, message = null) }
    fun setPassword(value: String) = _state.update { it.copy(password = value, message = null) }
    fun setConfirm(value: String) = _state.update { it.copy(confirm = value, message = null) }
    fun clearMessage() = _state.update { it.copy(message = null) }

    fun sendCode() {
        val s = _state.value
        if (s.account.isBlank()) {
            _state.update { it.copy(message = "请输入账号") }
            return
        }
        val method = if (s.emailMode) "email_code" else "phone_code"
        viewModelScope.launch {
            runCatching {
                authRepository.sendCode(action = action, method = method, account = s.account.trim())
            }.onSuccess { response ->
                _state.update {
                    it.copy(
                        codeSent = response.status == 200,
                        message = if (response.status == 200) "验证码已发送" else response.msg,
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(message = e.message ?: "发送失败") }
            }
        }
    }

    protected fun validate(s: AuthFormState): String? = when {
        s.account.isBlank() -> "请输入账号"
        s.code.isBlank() -> "请输入验证码"
        s.password.length < 6 -> "密码至少 6 位"
        s.password != s.confirm -> "两次密码输入不一致"
        else -> null
    }

    protected fun submitInternal() {
        val s = _state.value
        validate(s)?.let { message ->
            _state.update { it.copy(message = message) }
            return
        }
        if (s.loading) return
        _state.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            runCatching {
                perform(s)
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update { it.copy(loading = false, done = true) }
                } else {
                    _state.update {
                        it.copy(loading = false, message = response.msg.ifBlank { "操作失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    protected abstract suspend fun perform(s: AuthFormState): com.mianyupro.client.core.network.ApiResponse<*>

    abstract fun submit()
}

@HiltViewModel
class RegisterViewModel @Inject constructor(
    authRepository: AuthRepository,
) : AuthFormViewModel(authRepository) {

    override val action: String = "register"

    override fun submit() = submitInternal()

    override suspend fun perform(s: AuthFormState): com.mianyupro.client.core.network.ApiResponse<*> =
        authRepository.register(
            type = if (s.emailMode) "email" else "phone",
            account = s.account.trim(),
            code = s.code.trim(),
            password = s.password,
            rePassword = s.confirm,
        )
}

@HiltViewModel
class ResetPasswordViewModel @Inject constructor(
    authRepository: AuthRepository,
) : AuthFormViewModel(authRepository) {

    override val action: String = "password_reset"

    override fun submit() = submitInternal()

    override suspend fun perform(s: AuthFormState): com.mianyupro.client.core.network.ApiResponse<*> =
        authRepository.resetPassword(
            type = if (s.emailMode) "email" else "phone",
            account = s.account.trim(),
            code = s.code.trim(),
            password = s.password,
            rePassword = s.confirm,
        )
}