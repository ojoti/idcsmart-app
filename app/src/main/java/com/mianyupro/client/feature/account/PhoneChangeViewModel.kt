package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountDetail
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.CodeOnlyRequest
import com.mianyupro.client.core.account.CommonConfig
import com.mianyupro.client.core.account.Country
import com.mianyupro.client.core.account.UpdatePhoneRequest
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

data class PhoneChangeUiState(
    val loading: Boolean = true,
    val account: AccountDetail? = null,
    val common: CommonConfig = CommonConfig(),
    val countries: List<Country> = emptyList(),
    val step: Int = 1,
    val oldCode: String = "",
    val newPhoneCode: Int = 0,
    val newPhone: String = "",
    val newCode: String = "",
    val verifying: Boolean = false,
    val submitting: Boolean = false,
    val message: String? = null,
    val done: Boolean = false,
    val blocked: Boolean = false,
)

@HiltViewModel
class PhoneChangeViewModel @Inject constructor(
    private val repository: AccountRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(PhoneChangeUiState())
    val state: StateFlow<PhoneChangeUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.account == null, message = null) }
            runCatching {
                val api = repository.api()
                coroutineScope {
                    val accountDef = async { api.account() }
                    val commonDef = async { runCatching { api.common() }.getOrNull() }
                    val countryDef = async { runCatching { api.countries(null) }.getOrNull() }
                    Triple(accountDef.await(), commonDef.await(), countryDef.await())
                }
            }.onSuccess { (accountResponse, commonResponse, countryResponse) ->
                val account = accountResponse.data?.account
                if (accountResponse.status != 200 || account == null) {
                    _state.update {
                        it.copy(loading = false, message = accountResponse.msg.ifBlank { "加载失败" })
                    }
                    return@onSuccess
                }
                val common = commonResponse?.data ?: CommonConfig()
                val countries = countryResponse?.data?.list.orEmpty()
                val defaultCode = when {
                    account.phoneCode > 0 -> account.phoneCode
                    else -> countries.firstOrNull { it.iso.equals("CN", ignoreCase = true) }?.phoneCodeInt ?: 86
                }
                _state.update {
                    it.copy(
                        loading = false,
                        account = account,
                        common = common,
                        countries = countries,
                        step = if (account.hasPhone) 1 else 2,
                        newPhoneCode = defaultCode,
                        blocked = "phone" in common.prohibitedFields && account.hasPhone,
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

    fun setNewPhone(value: String) = _state.update {
        it.copy(newPhone = value.filter { c -> c.isDigit() }.take(11), message = null)
    }

    fun setNewCode(value: String) = _state.update {
        it.copy(newCode = value.filter { c -> c.isDigit() }.take(6), message = null)
    }

    fun selectPhoneCode(code: Int) = _state.update { it.copy(newPhoneCode = code, message = null) }

    fun clearMessage() = _state.update { it.copy(message = null) }
    fun consumeDone() = _state.update { it.copy(done = false) }

    suspend fun fetchCaptcha(): CaptchaImage = authRepository.fetchCaptcha()

    suspend fun sendOldCode(captcha: String?, token: String?): ApiResponse<JsonElement> {
        val s = _state.value
        val account = s.account ?: return ApiResponse<JsonElement>(status = 400, msg = "账号信息未加载")
        if (!account.hasPhone) {
            return ApiResponse<JsonElement>(status = 400, msg = "未绑定手机号")
        }
        return authRepository.sendCode(
            action = "verify",
            method = AuthRepository.METHOD_PHONE_CODE,
            account = account.phone,
            phoneCode = account.phoneCode.toString(),
            captcha = captcha,
            captchaToken = token,
        )
    }

    suspend fun sendUpdateCode(captcha: String?, token: String?): ApiResponse<JsonElement> {
        val s = _state.value
        val phone = s.newPhone.trim()
        if (s.newPhoneCode <= 0) {
            return ApiResponse<JsonElement>(status = 400, msg = "请选择国家/地区区号")
        }
        if (phone.isBlank() || phone.length > 11 || !phone.all { it.isDigit() }) {
            return ApiResponse<JsonElement>(status = 400, msg = "请输入正确的手机号")
        }
        return authRepository.sendCode(
            action = "update",
            method = AuthRepository.METHOD_PHONE_CODE,
            account = phone,
            phoneCode = s.newPhoneCode.toString(),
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
            runCatching { repository.api().verifyOldPhone(CodeOnlyRequest(code)) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                verifying = false,
                                step = 2,
                                oldCode = "",
                                message = "原手机验证通过，请在 5 分钟内完成新手机绑定",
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
        val phone = s.newPhone.trim()
        val code = s.newCode.trim()
        val error = when {
            s.newPhoneCode <= 0 -> "请选择国家/地区区号"
            phone.isBlank() || phone.length > 11 || !phone.all { it.isDigit() } -> "请输入正确的手机号"
            code.isBlank() -> "请输入验证码"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching {
                repository.api().updatePhone(
                    UpdatePhoneRequest(
                        phoneCode = s.newPhoneCode,
                        phone = phone,
                        code = code,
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
                        it.copy(submitting = false, message = response.msg.ifBlank { "修改失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(submitting = false, message = e.message ?: "网络异常") }
            }
        }
    }
}
