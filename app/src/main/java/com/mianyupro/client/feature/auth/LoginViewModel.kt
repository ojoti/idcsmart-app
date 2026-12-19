package com.mianyupro.client.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.auth.AuthRepository
import com.mianyupro.client.core.auth.CaptchaImage
import com.mianyupro.client.core.auth.VerifyMethod
import com.mianyupro.client.core.config.ConfigRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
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
    val certCreating: Boolean = false,
    val certifyId: String? = null,
    val certifyUrl: String? = null,
    val certPolling: Boolean = false,
    val certStatus: String = "",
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

    private var certPollJob: Job? = null

    fun setAccount(value: String) = _state.update { it.copy(account = value, message = null) }
    fun setPassword(value: String) = _state.update { it.copy(password = value, message = null) }
    fun setCode(value: String) = _state.update { it.copy(code = value, message = null) }
    fun setRemember(value: Boolean) = _state.update { it.copy(remember = value) }
    fun setCodeMode(value: Boolean) = _state.update {
        it.copy(codeMode = value, captcha = null, message = null)
    }
    fun setCaptchaInput(value: String) = _state.update { it.copy(captchaInput = value) }
    fun setVerifyValue(value: String) = _state.update { it.copy(verifyValue = value) }

    fun dismissVerify() {
        stopCertPolling()
        _state.update {
            it.copy(
                verifyMethods = emptyList(),
                verifyMethod = null,
                verifyValue = "",
                certCreating = false,
                certifyId = null,
                certifyUrl = null,
                certStatus = "",
            )
        }
    }

    fun selectVerifyMethod(method: VerifyMethod) {
        stopCertPolling()
        _state.update {
            it.copy(
                verifyMethod = method,
                verifyValue = "",
                codeSent = false,
                certCreating = false,
                certifyId = null,
                certifyUrl = null,
                certStatus = "",
            )
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun overrideBaseUrl(url: String) {
        configRepository.overrideBaseUrl(url)
        _state.update { it.copy(message = "服务器地址已切换：$url") }
    }

    fun refreshCaptcha() = loadCaptcha()

    fun consumeCertifyUrl() = _state.update { it.copy(certifyUrl = null) }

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
                                certCreating = false,
                                certifyId = null,
                                certifyUrl = null,
                                certStatus = "",
                                certPolling = false,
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
        if (method.value == AuthRepository.METHOD_CERTIFICATION) {
            val certifyId = s.certifyId
            if (certifyId.isNullOrBlank()) {
                _state.update { it.copy(message = "请先完成实名验证") }
                return
            }
            stopCertPolling()
            submitLoginWithCertification(method, certifyId)
            return
        }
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

    fun startCertification() {
        val s = _state.value
        val method = s.verifyMethod ?: return
        if (s.certCreating || s.loading || s.certPolling) return
        val account = method.account.ifBlank { s.account.trim() }
        if (account.isBlank()) {
            _state.update { it.copy(message = "请输入手机号或邮箱") }
            return
        }
        stopCertPolling()
        _state.update { it.copy(certCreating = true, message = null, certStatus = "") }
        viewModelScope.launch {
            runCatching {
                authRepository.createExceptionCertification(
                    account = account,
                    phoneCode = method.phoneCode.ifBlank { null },
                    securityVerifyToken = method.securityVerifyToken,
                )
            }.onSuccess { response ->
                val id = response.data?.certifyIdText.orEmpty()
                val url = response.data?.certifyUrl.orEmpty()
                if (response.status == 200 && id.isNotBlank() && url.isNotBlank()) {
                    _state.update {
                        it.copy(
                            certCreating = false,
                            certifyId = id,
                            certifyUrl = url,
                            certStatus = "请在打开的页面中完成实名验证",
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            certCreating = false,
                            message = response.msg.ifBlank { "创建实名验证失败" },
                        )
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(certCreating = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun onCertificationPageReturned() {
        val s = _state.value
        if (s.done) return
        if (s.verifyMethods.isEmpty()) return
        if (s.verifyMethod?.value != AuthRepository.METHOD_CERTIFICATION) return
        if (s.certifyId.isNullOrBlank()) return
        startCertPolling()
    }

    fun refreshCertificationStatus() {
        val s = _state.value
        if (s.certPolling || s.loading || s.certifyId.isNullOrBlank()) return
        startCertPolling()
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

    private fun startCertPolling() {
        val s = _state.value
        val method = s.verifyMethod ?: return
        val certifyId = s.certifyId ?: return
        val account = method.account.ifBlank { s.account.trim() }
        val phoneCode = method.phoneCode.ifBlank { null }
        certPollJob?.cancel()
        certPollJob = viewModelScope.launch {
            _state.update { it.copy(certPolling = true, certStatus = "正在等待验证结果…") }
            var passed = false
            var error: String? = null
            for (attempt in 0 until CERT_POLL_MAX_ATTEMPTS) {
                if (attempt > 0) delay(CERT_POLL_INTERVAL_MS)
                val outcome = runCatching {
                    authRepository.exceptionCertificationStatus(
                        account = account,
                        phoneCode = phoneCode,
                        securityVerifyToken = method.securityVerifyToken,
                        certifyId = certifyId,
                    )
                }
                if (!isActive) return@launch
                val response = outcome.getOrNull()
                if (response == null) {
                    error = outcome.exceptionOrNull()?.message ?: "网络异常"
                    break
                }
                if (response.status != 200) {
                    error = response.msg.ifBlank { "验证状态查询失败" }
                    break
                }
                if ((response.data?.verifyStatus ?: 0) == 1) {
                    passed = true
                    break
                }
                _state.update { it.copy(certStatus = "等待实名验证结果…") }
            }
            when {
                passed -> {
                    _state.update {
                        it.copy(certPolling = false, certStatus = "实名验证已通过，正在登录…")
                    }
                    submitLoginWithCertification(method, certifyId)
                }

                error != null -> {
                    _state.update {
                        it.copy(certPolling = false, certStatus = "", message = error)
                    }
                }

                else -> {
                    _state.update {
                        it.copy(
                            certPolling = false,
                            certStatus = "验证超时，请重新发起实名验证或刷新验证状态",
                        )
                    }
                }
            }
        }
    }

    private fun submitLoginWithCertification(method: VerifyMethod, certifyId: String) {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, message = null) }
        viewModelScope.launch {
            val s = _state.value
            runCatching {
                authRepository.login(
                    mode = AuthRepository.MODE_PASSWORD,
                    account = s.account.trim(),
                    password = s.password,
                    remember = s.remember,
                    captcha = s.captchaInput.takeIf { it.isNotBlank() },
                    captchaToken = s.captcha?.token,
                    verifyMethod = method.value,
                    verifyValue = null,
                    verifyToken = method.securityVerifyToken,
                    certifyId = certifyId,
                )
            }.onSuccess { response ->
                val data = response.data
                if (response.status == 200 && data?.jwt != null) {
                    stopCertPolling()
                    _state.update {
                        it.copy(
                            loading = false,
                            done = true,
                            verifyMethods = emptyList(),
                            verifyMethod = null,
                            certStatus = "",
                        )
                    }
                } else if (data?.captcha == 1) {
                    stopCertPolling()
                    _state.update {
                        it.copy(
                            loading = false,
                            certStatus = "请填写图形验证码后点击「提交验证」",
                            message = response.msg.ifBlank { "请输入图形验证码" },
                        )
                    }
                    loadCaptcha()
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

    private fun stopCertPolling() {
        certPollJob?.cancel()
        certPollJob = null
        _state.update { it.copy(certPolling = false) }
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

    private companion object {
        const val CERT_POLL_INTERVAL_MS = 4000L
        const val CERT_POLL_MAX_ATTEMPTS = 60
    }
}
