package com.mianyupro.client.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.auth.AuthRepository
import com.mianyupro.client.core.auth.CaptchaImage
import com.mianyupro.client.core.auth.VerifyMethod
import com.mianyupro.client.core.config.ConfigRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class LoginUiState(
    val siteName: String = "",
    val codeMode: Boolean = false,
    val account: String = "",
    val password: String = "",
    val code: String = "",
    val remember: Boolean = true,
    val loading: Boolean = false,
    val message: String? = null,
    val captcha: CaptchaImage? = null,
    val captchaInput: String = "",
    val verifyMethods: List<VerifyMethod> = emptyList(),
    val verifyMethod: VerifyMethod? = null,
    val verifyValue: String = "",
    val codeSent: Boolean = false,
    val done: Boolean = false,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val configRepository: ConfigRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(
        LoginUiState(siteName = configRepository.get().siteName),
    )
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    fun setAccount(value: String) = _state.update { it.copy(account = value, message = null) }
    fun setPassword(value: String) = _state.update { it.copy(password = value, message = null) }
    fun setCode(value: String) = _state.update { it.copy(code = value, message = null) }
    fun setRemember(value: Boolean) = _state.update { it.copy(remember = value) }
    fun setCodeMode(value: Boolean) = _state.update {
        it.copy(codeMode = value, captcha = null, message = null)
    }
    fun setCaptchaInput(value: String) = _state.update { it.copy(captchaInput = value) }
    fun setVerifyValue(value: String) = _state.update { it.copy(verifyValue = value) }
    fun dismissVerify() = _state.update {
        it.copy(verifyMethods = emptyList(), verifyMethod = null, verifyValue = "")
    }
    fun selectVerifyMethod(method: VerifyMethod) = _state.update {
        it.copy(verifyMethod = method, verifyValue = "", codeSent = false)
    }
    fun clearMessage() = _state.update { it.copy(message = null) }

    fun overrideBaseUrl(url: String) {
        configRepository.overrideBaseUrl(url)
        _state.update { it.copy(message = "服务器地址已切换：$url") }
    }

    fun submit() {
        val s = _state.value
        if (s.loading) return
        if (s.account.isBlank()) {
            _state.update { it.copy(message = "请输入手机号或邮箱") }
            return
        }
        if (s.codeMode && s.code.isBlank()) {
            _state.update { it.copy(message = "请输入验证码") }
            return
        }
        if (!s.codeMode && s.password.isBlank()) {
            _state.update { it.copy(message = "请输入密码") }
            return
        }
        _state.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            runCatching {
                if (s.codeMode) {
                    authRepository.login(
                        mode = AuthRepository.MODE_CODE,
                        account = s.account.trim(),
                        code = s.code.trim(),
                    )
                } else {
                    authRepository.login(
                        mode = AuthRepository.MODE_PASSWORD,
                        account = s.account.trim(),
                        password = s.password,
                        remember = s.remember,
                        captcha = s.captchaInput.takeIf { it.isNotBlank() },
                        captchaToken = s.captcha?.token,
                    )
                }
            }.onSuccess { response ->
                val data = response.data
                when {
                    response.status == 200 && data?.jwt != null ->
                        _state.update { it.copy(loading = false, done = true) }

                    data?.captcha == 1 -> {
                        _state.update { it.copy(loading = false, message = response.msg) }
                        loadCaptcha()
                    }

                    data?.needSecurityVerify == true ->
                        _state.update {
                            it.copy(
                                loading = false,
                                message = response.msg,
                                verifyMethods = data.availableMethods,
                                verifyMethod = data.availableMethods.firstOrNull(),
                            )
                        }

                    else -> _state.update {
                        it.copy(loading = false, message = response.msg.ifBlank { "登录失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun submitVerify() {
        val s = _state.value
        val method = s.verifyMethod ?: return
        if (s.loading) return
        if (s.verifyValue.isBlank()) {
            _state.update { it.copy(message = "请输入安全验证内容") }
            return
        }
        _state.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            runCatching {
                authRepository.login(
                    mode = AuthRepository.MODE_PASSWORD,
                    account = s.account.trim(),
                    password = s.password,
                    remember = s.remember,
                    captcha = s.captchaInput.takeIf { it.isNotBlank() },
                    captchaToken = s.captcha?.token,
                    verifyMethod = method.value,
                    verifyValue = s.verifyValue,
                    verifyToken = method.securityVerifyToken,
                )
            }.onSuccess { response ->
                if (response.status == 200 && response.data?.jwt != null) {
                    _state.update { it.copy(loading = false, done = true) }
                } else {
                    _state.update {
                        it.copy(loading = false, message = response.msg.ifBlank { "验证失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun sendVerifyCode() {
        val s = _state.value
        val method = s.verifyMethod ?: return
        if (method.value == AuthRepository.METHOD_OPERATE_PASSWORD) return
        viewModelScope.launch {
            runCatching {
                authRepository.sendCode(
                    action = "exception_login",
                    method = method.value,
                    account = method.account.ifBlank { s.account.trim() },
                    phoneCode = method.phoneCode.ifBlank { null },
                )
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

    fun sendLoginCode() {
        val s = _state.value
        if (s.account.isBlank()) {
            _state.update { it.copy(message = "请先输入手机号或邮箱") }
            return
        }
        val method = if (s.account.contains('@')) "email_code" else "phone_code"
        viewModelScope.launch {
            runCatching {
                authRepository.sendCode(action = "login", method = method, account = s.account.trim())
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

    private fun loadCaptcha() {
        viewModelScope.launch {
            runCatching { authRepository.fetchCaptcha() }
                .onSuccess { image -> _state.update { it.copy(captcha = image) } }
                .onFailure { e ->
                    _state.update { it.copy(message = "验证码加载失败：${e.message}") }
                }
        }
    }
}