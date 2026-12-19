package com.mianyupro.client.feature.host

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.CommonConfig
import com.mianyupro.client.core.account.SecurityVerifyData
import com.mianyupro.client.core.account.parseSecurityVerify
import com.mianyupro.client.core.auth.AuthRepository
import com.mianyupro.client.core.auth.CaptchaImage
import com.mianyupro.client.core.network.ApiResponse
import com.mianyupro.client.core.plugin.PluginRepository
import com.mianyupro.client.core.plugin.RefundApplyRequest
import com.mianyupro.client.core.plugin.RefundPageData
import com.mianyupro.client.core.plugin.RefundRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import javax.inject.Inject

data class RefundUiState(
    val loading: Boolean = true,
    val page: RefundPageData? = null,
    val record: RefundRecord? = null,
    val billingCycle: String = "",
    val reasonText: String = "",
    val selectedReasonIds: Set<Long> = emptySet(),
    val type: String = "Expire",
    val submitting: Boolean = false,
    val cancelling: Boolean = false,
    val common: CommonConfig = CommonConfig(),
    val verifyData: SecurityVerifyData? = null,
    val message: String? = null,
)

@HiltViewModel
class RefundViewModel @Inject constructor(
    private val pluginRepository: PluginRepository,
    private val accountRepository: AccountRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(RefundUiState())
    val state: StateFlow<RefundUiState> = _state.asStateFlow()

    private var hostId: Long = 0

    fun load(id: Long, billingCycle: String) {
        hostId = id
        viewModelScope.launch {
            _state.update { it.copy(loading = it.page == null, billingCycle = billingCycle) }
            runCatching {
                val pluginApi = pluginRepository.api()
                val accountApi = accountRepository.api()
                coroutineScope {
                    val pageDef = async { pluginApi.refundPage(id) }
                    val infoDef = async { runCatching { pluginApi.hostRefundInfo(id) }.getOrNull() }
                    val commonDef = async { runCatching { accountApi.common() }.getOrNull() }
                    Triple(pageDef.await(), infoDef.await(), commonDef.await())
                }
            }.onSuccess { (pageResponse, infoResponse, commonResponse) ->
                val page = pageResponse.data
                if (pageResponse.status != 200 || page == null) {
                    _state.update {
                        it.copy(
                            loading = false,
                            message = pageResponse.msg.ifBlank { "加载失败" },
                        )
                    }
                    return@onSuccess
                }
                _state.update { current ->
                    current.copy(
                        loading = false,
                        page = page,
                        record = infoResponse?.data?.refund,
                        common = commonResponse?.data ?: current.common,
                        type = if (billingCycle == "on_demand") "Immediate" else current.type,
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = actionError(e)) }
            }
        }
    }

    fun setType(value: String) {
        if (value == "Expire" || value == "Immediate") {
            _state.update { it.copy(type = value) }
        }
    }

    fun setReasonText(value: String) = _state.update { it.copy(reasonText = value.take(500)) }

    fun toggleReason(id: Long) = _state.update {
        val ids = if (id in it.selectedReasonIds) it.selectedReasonIds - id else it.selectedReasonIds + id
        it.copy(selectedReasonIds = ids)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun dismissVerify() = _state.update { it.copy(verifyData = null) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val page = s.page ?: return
        val reason = buildReason(page, s) ?: return
        submitRequest(reason, s.type, null, null, null)
    }

    fun submitWithVerify(method: String, value: String, certifyId: String?) {
        val s = _state.value
        if (s.submitting) return
        val page = s.page ?: return
        val reason = buildReason(page, s) ?: return
        submitRequest(
            reason = reason,
            type = s.type,
            method = method,
            value = if (method == "certification") null else value,
            certifyId = if (method == "certification") certifyId else null,
        )
    }

    private fun buildReason(page: RefundPageData, s: RefundUiState): JsonElement? {
        return if (page.reasonCustom == 1) {
            val text = s.reasonText.trim()
            if (text.isEmpty()) {
                _state.update { it.copy(message = "请填写停用原因") }
                null
            } else {
                JsonPrimitive(text)
            }
        } else {
            if (s.selectedReasonIds.isEmpty()) {
                _state.update { it.copy(message = "请选择停用原因") }
                null
            } else {
                JsonArray(s.selectedReasonIds.sorted().map { JsonPrimitive(it) })
            }
        }
    }

    private fun submitRequest(
        reason: JsonElement,
        type: String,
        method: String?,
        value: String?,
        certifyId: String?,
    ) {
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching {
                pluginRepository.api().refund(
                    RefundApplyRequest(
                        hostId = hostId,
                        suspendReason = reason,
                        type = type,
                        securityVerifyMethod = method,
                        securityVerifyValue = value,
                        certifyId = certifyId,
                    ),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update {
                        it.copy(
                            submitting = false,
                            verifyData = null,
                            reasonText = "",
                            selectedReasonIds = emptySet(),
                            message = response.msg.ifBlank { "停用申请已提交" },
                        )
                    }
                    load(hostId, _state.value.billingCycle)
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
                            message = response.msg.ifBlank { "提交失败" },
                        )
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(submitting = false, message = actionError(e)) }
            }
        }
    }

    fun cancel() {
        val record = _state.value.record ?: return
        if (_state.value.cancelling) return
        viewModelScope.launch {
            _state.update { it.copy(cancelling = true, message = null) }
            runCatching { pluginRepository.api().cancelRefund(record.id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                cancelling = false,
                                message = response.msg.ifBlank { "已取消停用申请" },
                            )
                        }
                        load(hostId, _state.value.billingCycle)
                    } else {
                        _state.update {
                            it.copy(
                                cancelling = false,
                                message = response.msg.ifBlank { "取消失败" },
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(cancelling = false, message = actionError(e)) }
                }
        }
    }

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
            action = "host_refund",
            method = method,
            account = account,
            captcha = captcha,
            captchaToken = token,
        )
    }

    private fun actionError(e: Throwable): String {
        val msg = e.message.orEmpty()
        val lower = msg.lowercase()
        val unavailable = listOf(
            "expected start of the object",
            "unexpected json token",
            "json input",
            "serializer",
            "jsondecoding",
            "use jsonreader.setlenient",
        ).any { lower.contains(it) }
        return if (unavailable) "该功能暂不可用（服务端未启用对应插件或路由）" else msg.ifBlank { "网络异常" }
    }
}
