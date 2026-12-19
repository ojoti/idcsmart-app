package com.mianyupro.client.feature.host

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.commerce.PromoCodeHostData
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.host.AutoReleaseRequest
import com.mianyupro.client.core.host.ConversionDuration
import com.mianyupro.client.core.host.DurationIdRequest
import com.mianyupro.client.core.host.HostDetail
import com.mianyupro.client.core.host.HostDetailWrap
import com.mianyupro.client.core.host.HostIpData
import com.mianyupro.client.core.host.HostNotesRequest
import com.mianyupro.client.core.host.HostRepository
import com.mianyupro.client.core.host.HostSpecificInfo
import com.mianyupro.client.core.host.OnDemandPriceData
import com.mianyupro.client.core.host.RenewCycle
import com.mianyupro.client.core.host.RenewRequest
import com.mianyupro.client.core.host.SuspendRequest
import com.mianyupro.client.core.host.resolveHostModulePrefix
import com.mianyupro.client.core.network.ApiResponse
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import javax.inject.Inject

data class HostDetailUiState(
    val loading: Boolean = true,
    val host: HostDetail? = null,
    val ip: HostIpData? = null,
    val specific: HostSpecificInfo? = null,
    val module: String? = null,
    val prefix: String? = null,
    val saving: Boolean = false,
    val loadingAction: String? = null,
    val viewHtml: String? = null,
    val promoCodes: List<String> = emptyList(),
    val renewOptions: List<RenewCycle>? = null,
    val convertDurations: List<ConversionDuration>? = null,
    val onDemandPrice: OnDemandPriceData? = null,
    val pendingOrderId: Long? = null,
    val autoRenew: Boolean? = null,
    val message: String? = null,
)

@HiltViewModel
class HostDetailViewModel @Inject constructor(
    private val repository: HostRepository,
    private val configRepository: ConfigRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HostDetailUiState())
    val state: StateFlow<HostDetailUiState> = _state.asStateFlow()

    fun baseUrl(): String = configRepository.get().baseUrl

    fun load(id: Long, module: String?, showLoading: Boolean = true) {
        viewModelScope.launch {
            if (showLoading) {
                _state.update { it.copy(loading = true, module = module, autoRenew = null) }
            } else {
                _state.update { it.copy(module = module) }
            }
            runCatching {
                val hostResp = repository.api().host(id)
                val ipResp = runCatching { repository.api().hostIp(id) }.getOrNull()
                val specificResp = runCatching { repository.api().specificInfo(id) }.getOrNull()
                val promoResp = runCatching { repository.api().hostPromoCodes(id) }.getOrNull()
                val autoRenewResp = runCatching {
                    repository.api().getRaw("host/$id/renew/auto")
                }.getOrNull()
                HostLoadBundle(hostResp, ipResp, specificResp, promoResp, autoRenewResp)
            }.onSuccess { bundle ->
                val hostResp = bundle.hostResp
                if (hostResp.status == 200) {
                    val host = hostResp.data?.host
                    val prefix = if (host != null) {
                        resolveHostModulePrefix(module ?: host.module, host.agent)
                    } else null
                    _state.update {
                        it.copy(
                            loading = false,
                            host = host,
                            ip = bundle.ipResp?.data,
                            specific = bundle.specificResp?.data,
                            promoCodes = bundle.promoResp
                                ?.takeIf { r -> r.status == 200 }
                                ?.data?.promoCodes.orEmpty(),
                            prefix = prefix,
                            autoRenew = parseAutoRenew(bundle.autoRenewResp),
                        )
                    }
                } else {
                    _state.update {
                        it.copy(loading = false, message = hostResp.msg.ifBlank { "加载失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun updateNotes(notes: String) {
        val host = _state.value.host ?: return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            runCatching { repository.api().updateNotes(host.id, HostNotesRequest(notes)) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                saving = false,
                                host = it.host?.copy(notes = notes),
                                message = response.msg.ifBlank { "备注已保存" },
                            )
                        }
                    } else {
                        _state.update { it.copy(saving = false, message = response.msg) }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(saving = false, message = e.message) }
                }
        }
    }

    fun toggleSuspend() {
        val host = _state.value.host ?: return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            runCatching {
                if (host.status == "Suspended") {
                    repository.api().unsuspend(host.id)
                } else {
                    repository.api().suspend(host.id, SuspendRequest("other", "用户自助暂停"))
                }
            }.onSuccess { response ->
                _state.update { it.copy(saving = false, message = response.msg.ifBlank { "操作成功" }) }
                if (response.status == 200) load(host.id, _state.value.module, showLoading = false)
            }.onFailure { e ->
                _state.update { it.copy(saving = false, message = e.message) }
            }
        }
    }

    fun requestView() {
        val host = _state.value.host ?: return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            runCatching { repository.api().hostView(host.id) }
                .onSuccess { response ->
                    val content = response.data?.content
                    if (response.status == 200 && !content.isNullOrBlank()) {
                        _state.update { it.copy(saving = false, viewHtml = content) }
                    } else {
                        _state.update {
                            it.copy(saving = false, message = response.msg.ifBlank { "无法打开网页管理页" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(saving = false, message = e.message) }
                }
        }
    }

    fun consumeView() = _state.update { it.copy(viewHtml = null) }

    fun loadRenewOptions() {
        val host = _state.value.host ?: return
        if (_state.value.loadingAction != null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingAction = "renew") }
            runCatching { repository.api().renewOptions(host.id) }
                .onSuccess { response ->
                    val data = response.data
                    val options = data?.host.orEmpty()
                    when {
                        response.status != 200 -> _state.update {
                            it.copy(loadingAction = null, message = response.msg.ifBlank { "无法续费" })
                        }

                        data?.renewForbidden == 1 -> _state.update {
                            it.copy(loadingAction = null, message = "该产品当前禁止续费")
                        }

                        options.isEmpty() -> _state.update {
                            it.copy(loadingAction = null, message = "暂无可续费的周期")
                        }

                        else -> _state.update {
                            it.copy(loadingAction = null, renewOptions = options)
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingAction = null, message = actionError(e)) }
                }
        }
    }

    fun dismissRenew() = _state.update { it.copy(renewOptions = null) }

    fun submitRenew(billingCycle: String) {
        val host = _state.value.host ?: return
        if (_state.value.loadingAction != null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingAction = "renew_submit") }
            runCatching { repository.api().renew(host.id, RenewRequest(billingCycle)) }
                .onSuccess { response ->
                    val data = response.data
                    when {
                        response.code == "Paid" -> {
                            _state.update {
                                it.copy(
                                    loadingAction = null,
                                    renewOptions = null,
                                    message = response.msg.ifBlank { "续费成功" },
                                )
                            }
                            load(host.id, _state.value.module, showLoading = false)
                        }

                        response.status == 200 && data != null && data.id > 0 -> _state.update {
                            it.copy(loadingAction = null, renewOptions = null, pendingOrderId = data.id)
                        }

                        else -> _state.update {
                            it.copy(loadingAction = null, message = response.msg.ifBlank { "续费失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingAction = null, message = actionError(e)) }
                }
        }
    }

    fun loadOnDemandDurations() {
        val host = _state.value.host ?: return
        if (_state.value.loadingAction != null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingAction = "to_recurring") }
            runCatching { repository.api().onDemandToRecurringPrice(host.id) }
                .onSuccess { response ->
                    val data = response.data
                    val durations = data?.duration.orEmpty()
                    when {
                        response.status != 200 -> _state.update {
                            it.copy(loadingAction = null, message = response.msg.ifBlank { "无法转为包年包月" })
                        }

                        data?.renewForbidden == 1 -> _state.update {
                            it.copy(loadingAction = null, message = "该产品当前禁止续费")
                        }

                        durations.isEmpty() -> _state.update {
                            it.copy(loadingAction = null, message = "暂无可转换的周期")
                        }

                        else -> _state.update {
                            it.copy(loadingAction = null, convertDurations = durations)
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingAction = null, message = actionError(e)) }
                }
        }
    }

    fun dismissConvert() = _state.update { it.copy(convertDurations = null) }

    fun submitOnDemandToRecurring(durationId: Long) {
        val host = _state.value.host ?: return
        if (_state.value.loadingAction != null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingAction = "to_recurring_submit") }
            runCatching { repository.api().onDemandToRecurring(host.id, DurationIdRequest(durationId)) }
                .onSuccess { response ->
                    val data = response.data
                    when {
                        response.code == "Paid" -> {
                            _state.update {
                                it.copy(
                                    loadingAction = null,
                                    convertDurations = null,
                                    message = response.msg.ifBlank { "转换成功" },
                                )
                            }
                            load(host.id, _state.value.module, showLoading = false)
                        }

                        response.status == 200 && data != null && data.id > 0 -> _state.update {
                            it.copy(loadingAction = null, convertDurations = null, pendingOrderId = data.id)
                        }

                        else -> _state.update {
                            it.copy(loadingAction = null, message = response.msg.ifBlank { "操作失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingAction = null, message = actionError(e)) }
                }
        }
    }

    fun loadToOnDemandPrice() {
        val host = _state.value.host ?: return
        if (_state.value.loadingAction != null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingAction = "to_on_demand") }
            runCatching { repository.api().recurringToOnDemandPrice(host.id) }
                .onSuccess { response ->
                    val data = response.data
                    if (response.status == 200 && data != null) {
                        _state.update { it.copy(loadingAction = null, onDemandPrice = data) }
                    } else {
                        _state.update {
                            it.copy(loadingAction = null, message = response.msg.ifBlank { "无法转为按需计费" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingAction = null, message = actionError(e)) }
                }
        }
    }

    fun dismissToOnDemandPrice() = _state.update { it.copy(onDemandPrice = null) }

    fun submitToOnDemand() {
        val host = _state.value.host ?: return
        if (_state.value.loadingAction != null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingAction = "to_on_demand_submit") }
            runCatching { repository.api().recurringToOnDemand(host.id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                loadingAction = null,
                                onDemandPrice = null,
                                message = response.msg.ifBlank { "已申请转为按需计费" },
                            )
                        }
                        load(host.id, _state.value.module, showLoading = false)
                    } else {
                        _state.update {
                            it.copy(loadingAction = null, message = response.msg.ifBlank { "操作失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingAction = null, message = actionError(e)) }
                }
        }
    }

    fun cancelToOnDemand() {
        val host = _state.value.host ?: return
        if (_state.value.loadingAction != null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingAction = "cancel_to_on_demand") }
            runCatching { repository.api().cancelRecurringToOnDemand(host.id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                loadingAction = null,
                                message = response.msg.ifBlank { "已取消转按需" },
                            )
                        }
                        load(host.id, _state.value.module, showLoading = false)
                    } else {
                        _state.update {
                            it.copy(loadingAction = null, message = response.msg.ifBlank { "操作失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingAction = null, message = actionError(e)) }
                }
        }
    }

    fun setAutoRelease(timeSeconds: Long) {
        val host = _state.value.host ?: return
        if (_state.value.loadingAction != null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingAction = "auto_release") }
            runCatching { repository.api().updateAutoReleaseTime(host.id, AutoReleaseRequest(timeSeconds)) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                loadingAction = null,
                                message = response.msg.ifBlank {
                                    if (timeSeconds == 0L) "已取消自动释放" else "已设置自动释放时间"
                                },
                            )
                        }
                        load(host.id, _state.value.module, showLoading = false)
                    } else {
                        _state.update {
                            it.copy(loadingAction = null, message = response.msg.ifBlank { "设置失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingAction = null, message = actionError(e)) }
                }
        }
    }

    fun consumePendingOrder() = _state.update { it.copy(pendingOrderId = null) }

    fun setAutoRenew(enabled: Boolean) {
        val host = _state.value.host ?: return
        if (_state.value.loadingAction != null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingAction = "auto_renew") }
            runCatching {
                repository.api().putRaw(
                    "host/${host.id}/renew/auto",
                    buildJsonObject { put("status", if (enabled) 1 else 0) },
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update {
                        it.copy(
                            loadingAction = null,
                            autoRenew = enabled,
                            message = response.msg.ifBlank {
                                if (enabled) "已开启自动续费" else "已关闭自动续费"
                            },
                        )
                    }
                } else {
                    _state.update {
                        it.copy(loadingAction = null, message = response.msg.ifBlank { "设置失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loadingAction = null, message = actionError(e)) }
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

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

private data class HostLoadBundle(
    val hostResp: ApiResponse<HostDetailWrap>,
    val ipResp: ApiResponse<HostIpData>?,
    val specificResp: ApiResponse<HostSpecificInfo>?,
    val promoResp: ApiResponse<PromoCodeHostData>?,
    val autoRenewResp: ApiResponse<JsonElement>?,
)

private fun parseAutoRenew(resp: ApiResponse<JsonElement>?): Boolean? {
    if (resp == null || resp.status != 200) return null
    val obj = resp.data as? JsonObject ?: return null
    val raw = (obj["status"] as? JsonPrimitive)?.contentOrNull ?: return null
    return when (raw) {
        "1", "true" -> true
        "0", "false" -> false
        else -> null
    }
}
