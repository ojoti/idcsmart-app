package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.network.ApiResponse
import com.mianyupro.client.core.plugin.PluginRepository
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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import javax.inject.Inject

private val CARD_NO_REGEX = Regex("^[A-Z0-9_-]{4,64}$")

internal fun JsonObject?.cardFlag(key: String): Boolean {
    val raw = (this?.get(key) as? JsonPrimitive)?.contentOrNull ?: return false
    return raw == "1" || raw == "true"
}

internal fun JsonObject?.cardStr(key: String): String =
    (this?.get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()

data class CardChargeRecord(
    val id: Long,
    val batchNo: String,
    val cardNo: String,
    val amount: String,
    val redeemTime: Long,
)

data class CardRechargeUiState(
    val loading: Boolean = true,
    val unavailable: Boolean = false,
    val enabled: Boolean = false,
    val title: String = "",
    val pageDescription: String = "",
    val credit: String = "",
    val cardNo: String = "",
    val secret: String = "",
    val submitting: Boolean = false,
    val records: List<CardChargeRecord> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class CardRechargeViewModel @Inject constructor(
    private val pluginRepository: PluginRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CardRechargeUiState())
    val state: StateFlow<CardRechargeUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update {
                it.copy(loading = it.credit.isBlank() && it.records.isEmpty(), message = null)
            }
            runCatching {
                val api = pluginRepository.api()
                coroutineScope {
                    val configDef = async { api.cardRechargeConfig() }
                    val recordsDef = async { runCatching { api.cardRechargeRecords(20) }.getOrNull() }
                    configDef.await() to recordsDef.await()
                }
            }.onSuccess { (configResp, recordsResp) ->
                val data = configResp.data as? JsonObject
                if (configResp.status != 200 || data == null) {
                    _state.update { it.copy(loading = false, unavailable = true) }
                    return@onSuccess
                }
                val settings = data["settings"] as? JsonObject
                _state.update {
                    it.copy(
                        loading = false,
                        unavailable = false,
                        enabled = settings.cardFlag("enable_card_recharge"),
                        title = settings.cardStr("page_title"),
                        pageDescription = settings.cardStr("page_description_html"),
                        credit = data.cardStr("credit").ifBlank { it.credit },
                        records = parseCardRecords(recordsResp),
                    )
                }
            }.onFailure {
                _state.update { it.copy(loading = false, unavailable = true) }
            }
        }
    }

    fun refresh() = load()

    fun setCardNo(value: String) = _state.update {
        it.copy(cardNo = value.uppercase().take(64), message = null)
    }

    fun setSecret(value: String) = _state.update {
        it.copy(secret = value.take(128), message = null)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val cardNo = s.cardNo.trim().uppercase()
        val secret = s.secret.trim()
        val error = when {
            cardNo.isBlank() -> "请输入卡号"
            !CARD_NO_REGEX.matches(cardNo) -> "卡号格式不正确（4-64 位字母、数字、下划线或连字符）"
            secret.isBlank() -> "请输入卡密"
            secret.length < 4 || secret.length > 128 -> "卡密长度应为 4-128 位"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching {
                pluginRepository.api().cardRechargeRedeem(
                    buildJsonObject {
                        put("card_no", cardNo)
                        put("secret", secret)
                    },
                )
            }.onSuccess { response ->
                val data = response.data as? JsonObject
                if (response.status == 200) {
                    val amount = data.cardStr("amount")
                    val credit = data.cardStr("credit")
                    val success = buildString {
                        append(response.msg.ifBlank { "充值成功" })
                        if (amount.isNotBlank()) append("，到账金额 ¥$amount")
                        if (credit.isNotBlank()) append("，当前余额 ¥$credit")
                    }
                    _state.update {
                        it.copy(
                            submitting = false,
                            enabled = true,
                            cardNo = "",
                            secret = "",
                            credit = credit.ifBlank { it.credit },
                            message = success,
                        )
                    }
                    refreshRecords()
                } else {
                    val baseMsg = response.msg.ifBlank { "充值失败" }
                    val msg = if (response.status == 429) {
                        val retry = data.cardStr("retry_after").toLongOrNull() ?: 0L
                        if (retry > 0) "$baseMsg（${retry} 秒后可重试）" else baseMsg
                    } else {
                        baseMsg
                    }
                    _state.update {
                        it.copy(
                            submitting = false,
                            enabled = if (response.status == 404) false else it.enabled,
                            message = msg,
                        )
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(submitting = false, message = actionError(e)) }
            }
        }
    }

    private fun refreshRecords() {
        viewModelScope.launch {
            val resp = runCatching { pluginRepository.api().cardRechargeRecords(20) }.getOrNull()
                ?: return@launch
            if (resp.status != 200) return@launch
            val records = parseCardRecords(resp)
            _state.update { it.copy(records = records) }
        }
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

internal fun parseCardRecords(resp: ApiResponse<JsonElement>?): List<CardChargeRecord> {
    if (resp == null || resp.status != 200) return emptyList()
    val list = (resp.data as? JsonObject)?.get("list") as? JsonArray ?: return emptyList()
    return list.mapNotNull { item ->
        val obj = item as? JsonObject ?: return@mapNotNull null
        CardChargeRecord(
            id = obj.cardStr("id").toLongOrNull() ?: 0L,
            batchNo = obj.cardStr("batch_no"),
            cardNo = obj.cardStr("card_no"),
            amount = obj.cardStr("amount"),
            redeemTime = obj.cardStr("redeem_time").toLongOrNull() ?: 0L,
        )
    }
}
