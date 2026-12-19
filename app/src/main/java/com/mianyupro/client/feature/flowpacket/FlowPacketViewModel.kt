package com.mianyupro.client.feature.flowpacket

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.auth.AuthRepository
import com.mianyupro.client.core.auth.CaptchaImage
import com.mianyupro.client.core.plugin.PluginRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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

data class FlowHostOption(
    val id: Long,
    val name: String,
    val productName: String,
    val status: String,
    val ip: String = "",
) {
    val displayName: String
        get() = buildString {
            append(productName.ifBlank { "产品 #$id" })
            if (name.isNotBlank()) append("（").append(name).append("）")
        }
}

data class FlowPacketOffer(
    val id: Long,
    val name: String,
    val capacity: Int,
    val billingMode: Int,
    val minCapacity: Int,
    val maxCapacity: Int,
    val price: Double,
    val validDays: Int,
    val validityMode: String,
    val description: String,
    val monthlyLimit: Int,
    val monthlyCount: Int,
    val monthlyLeft: Int,
    val monthlyReached: Boolean,
    val stock: Int,
    val stockEnabled: Boolean,
) {
    val isTotalBilling: Boolean get() = billingMode == 1

    val soldOut: Boolean get() = stockEnabled && stock <= 0

    /** 0 永久，>0 有效天数，-1 或 traffic_cycle 表示截至上游本次流量重置 */
    val validText: String
        get() = when {
            validDays == -1 || validityMode == "traffic_cycle" -> "截至上游本次流量重置"
            validDays > 0 -> "有效期 $validDays 天"
            else -> "永久有效"
        }
}

data class FlowOwnedPacket(
    val id: Long,
    val packetName: String,
    val sizeGb: Double,
    val dueTime: Long,
    val status: Int,
    val expired: Boolean,
    val createTime: Long,
) {
    val active: Boolean get() = status == 1 && !expired
}

data class FlowMineGroup(
    val hostId: Long,
    val hostName: String,
    val productName: String,
    val hostStatus: String,
    val dedicateIp: String,
    val totalGb: Double,
    val packets: List<FlowOwnedPacket>,
)

data class FlowOrderOutcome(
    val orderId: Long,
    val amount: Double,
    val hostId: Long,
)

data class FlowPacketUiState(
    val loading: Boolean = true,
    val unavailable: Boolean = false,
    val tab: Int = 0,
    val mine: List<FlowMineGroup> = emptyList(),
    val mineLoading: Boolean = false,
    val hosts: List<FlowHostOption> = emptyList(),
    val hostsLoading: Boolean = false,
    val hostsLoaded: Boolean = false,
    val selectedHostId: Long? = null,
    val selectedHostLabel: String = "",
    val packets: List<FlowPacketOffer> = emptyList(),
    val packetsLoading: Boolean = false,
    val packetsForHostId: Long? = null,
    val captchaRequired: Boolean = false,
    val captcha: CaptchaImage? = null,
    val buying: Boolean = false,
    val dialogPacket: FlowPacketOffer? = null,
    val message: String? = null,
    val outcome: FlowOrderOutcome? = null,
)

internal fun JsonObject?.str(key: String): String =
    (this?.get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()

internal fun JsonObject?.num(key: String): Double =
    (this?.get(key) as? JsonPrimitive)?.contentOrNull?.toDoubleOrNull() ?: 0.0

internal fun JsonObject?.long(key: String): Long = num(key).toLong()

internal fun JsonObject?.int(key: String): Int = num(key).toInt()

internal fun JsonObject?.flag(key: String): Boolean {
    val content = (this?.get(key) as? JsonPrimitive)?.contentOrNull?.lowercase() ?: return false
    return content == "true" || content == "1"
}

internal fun JsonObject?.array(key: String): List<JsonObject> =
    (this?.get(key) as? JsonArray)?.mapNotNull { it as? JsonObject }.orEmpty()

internal fun parseFlowMineGroups(data: JsonObject): List<FlowMineGroup> =
    data.array("list").map { group ->
        FlowMineGroup(
            hostId = group.long("host_id"),
            hostName = group.str("host_name"),
            productName = group.str("product_name"),
            hostStatus = group.str("host_status"),
            dedicateIp = group.str("dedicate_ip"),
            totalGb = group.num("total_gb"),
            packets = group.array("packets").map { p ->
                FlowOwnedPacket(
                    id = p.long("id"),
                    packetName = p.str("packet_name").ifBlank { "流量包" },
                    sizeGb = p.num("size_gb"),
                    dueTime = p.long("due_time"),
                    status = p.int("status"),
                    expired = p.flag("expired"),
                    createTime = p.long("create_time"),
                )
            },
        )
    }

internal fun parseFlowHosts(data: JsonObject): List<FlowHostOption> =
    data.array("list").mapNotNull { obj ->
        val id = obj.long("id")
        if (id <= 0) return@mapNotNull null
        FlowHostOption(
            id = id,
            name = obj.str("name"),
            productName = obj.str("product_name"),
            status = obj.str("status"),
            ip = obj.str("dedicate_ip"),
        )
    }

internal fun parseFlowOffers(data: JsonObject): List<FlowPacketOffer> =
    data.array("list").mapNotNull { obj ->
        val id = obj.long("id")
        if (id <= 0) return@mapNotNull null
        FlowPacketOffer(
            id = id,
            name = obj.str("name").ifBlank { "流量包 #$id" },
            capacity = obj.int("capacity"),
            billingMode = obj.int("billing_mode"),
            minCapacity = obj.int("min_capacity"),
            maxCapacity = obj.int("max_capacity"),
            price = obj.num("price"),
            validDays = obj.int("valid_days"),
            validityMode = obj.str("validity_mode"),
            description = obj.str("description"),
            monthlyLimit = obj.int("monthly_purchase_limit"),
            monthlyCount = obj.int("monthly_purchase_count"),
            monthlyLeft = obj.int("monthly_purchase_left"),
            monthlyReached = obj.flag("monthly_purchase_limit_reached"),
            stock = obj.int("stock"),
            stockEnabled = obj.flag("stock_enable"),
        )
    }

@HiltViewModel
class FlowPacketViewModel @Inject constructor(
    private val pluginRepository: PluginRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(FlowPacketUiState())
    val state: StateFlow<FlowPacketUiState> = _state.asStateFlow()

    private var startJob: Job? = null

    fun start(presetHostId: Long?, presetHostLabel: String?, startBuy: Boolean) {
        startJob?.cancel()
        _state.value = FlowPacketUiState(
            loading = true,
            tab = if (startBuy) 1 else 0,
            selectedHostId = presetHostId,
            selectedHostLabel = presetHostLabel.orEmpty(),
        )
        startJob = viewModelScope.launch {
            val result = runCatching { pluginRepository.api().flowPacketMineGrouped() }
            val resp = result.getOrNull()
            val data = resp?.data as? JsonObject
            if (resp == null || resp.status != 200 || data == null) {
                _state.update { it.copy(loading = false, unavailable = true) }
                return@launch
            }
            val groups = parseFlowMineGroups(data)
            _state.update { it.copy(loading = false, mine = groups) }
            launch { loadHosts() }
            launch { fetchCaptchaStatus() }
            if (presetHostId != null) loadPackets(presetHostId)
        }
    }

    fun selectTab(tab: Int) {
        _state.update { it.copy(tab = tab) }
        val s = _state.value
        if (tab == 0) {
            refreshMine()
        } else {
            if (!s.hostsLoaded && !s.hostsLoading) loadHosts()
            val hostId = s.selectedHostId
            if (hostId != null && s.packetsForHostId != hostId && !s.packetsLoading) {
                loadPackets(hostId)
            }
        }
    }

    fun refresh() {
        val s = _state.value
        if (s.unavailable) {
            start(s.selectedHostId, s.selectedHostLabel.takeIf { it.isNotBlank() }, s.tab == 1)
            return
        }
        viewModelScope.launch { fetchCaptchaStatus() }
        if (s.tab == 0) {
            refreshMine()
        } else {
            loadHosts()
            s.selectedHostId?.let { loadPackets(it) }
        }
    }

    fun refreshMine() {
        if (_state.value.mineLoading) return
        _state.update { it.copy(mineLoading = true) }
        viewModelScope.launch {
            val result = runCatching { pluginRepository.api().flowPacketMineGrouped() }
            val resp = result.getOrNull()
            val data = resp?.data as? JsonObject
            if (resp != null && resp.status == 200 && data != null) {
                val groups = parseFlowMineGroups(data)
                _state.update { it.copy(mine = groups, mineLoading = false) }
            } else {
                val msg = result.exceptionOrNull()?.let(::actionError)
                    ?: resp?.msg?.takeIf { it.isNotBlank() }
                    ?: "加载我的流量包失败"
                _state.update { it.copy(mineLoading = false, message = msg) }
            }
        }
    }

    fun loadHosts() {
        if (_state.value.hostsLoading) return
        _state.update { it.copy(hostsLoading = true) }
        viewModelScope.launch {
            val result = runCatching { pluginRepository.api().flowPacketHosts() }
            val resp = result.getOrNull()
            val data = resp?.data as? JsonObject
            if (resp != null && resp.status == 200 && data != null) {
                val list = parseFlowHosts(data)
                _state.update { st ->
                    val id = st.selectedHostId
                    val label = if (st.selectedHostLabel.isBlank() && id != null) {
                        list.firstOrNull { it.id == id }?.displayName.orEmpty()
                    } else {
                        st.selectedHostLabel
                    }
                    st.copy(hosts = list, hostsLoading = false, hostsLoaded = true, selectedHostLabel = label)
                }
            } else {
                val msg = result.exceptionOrNull()?.let(::actionError)
                    ?: resp?.msg?.takeIf { it.isNotBlank() }
                    ?: "加载产品列表失败"
                _state.update { it.copy(hostsLoading = false, hostsLoaded = true, message = msg) }
            }
        }
    }

    fun selectHost(host: FlowHostOption) {
        _state.update {
            it.copy(
                selectedHostId = host.id,
                selectedHostLabel = host.displayName,
                packets = emptyList(),
                packetsForHostId = null,
                dialogPacket = null,
            )
        }
        loadPackets(host.id)
    }

    fun clearHost() {
        _state.update {
            it.copy(
                selectedHostId = null,
                selectedHostLabel = "",
                packets = emptyList(),
                packetsForHostId = null,
                packetsLoading = false,
                dialogPacket = null,
            )
        }
    }

    fun loadPackets(hostId: Long) {
        _state.update { it.copy(packetsLoading = true, packets = emptyList(), packetsForHostId = null) }
        viewModelScope.launch {
            val result = runCatching { pluginRepository.api().hostFlowPackets(hostId) }
            val resp = result.getOrNull()
            val data = resp?.data as? JsonObject
            if (resp != null && resp.status == 200 && data != null) {
                val offers = parseFlowOffers(data)
                _state.update { st ->
                    if (st.selectedHostId != hostId) st
                    else st.copy(packets = offers, packetsLoading = false, packetsForHostId = hostId)
                }
            } else {
                val msg = result.exceptionOrNull()?.let(::actionError)
                    ?: resp?.msg?.takeIf { it.isNotBlank() }
                    ?: "加载可购流量包失败"
                _state.update { st ->
                    if (st.selectedHostId != hostId) st
                    else st.copy(packetsLoading = false, packetsForHostId = hostId, message = msg)
                }
            }
        }
    }

    fun openPurchase(offer: FlowPacketOffer) {
        _state.update { it.copy(dialogPacket = offer) }
        viewModelScope.launch { fetchCaptchaStatus() }
    }

    fun closePurchase() {
        if (_state.value.buying) return
        _state.update { it.copy(dialogPacket = null) }
    }

    fun refreshCaptcha() {
        viewModelScope.launch {
            runCatching { authRepository.fetchCaptcha() }.onSuccess { image ->
                _state.update { it.copy(captcha = image) }
            }
        }
    }

    fun buy(selectedCapacity: Int?, captchaCode: String?) {
        val s = _state.value
        val offer = s.dialogPacket ?: return
        val hostId = s.selectedHostId ?: return
        if (s.buying) return
        _state.update { it.copy(buying = true) }
        viewModelScope.launch {
            val body = buildJsonObject {
                put("flow_packet_id", offer.id)
                if (offer.isTotalBilling) put("selected_capacity", selectedCapacity ?: 0)
                if (s.captchaRequired) {
                    put("captcha", captchaCode.orEmpty().trim())
                    put("token", s.captcha?.token.orEmpty())
                }
            }
            val result = runCatching { pluginRepository.api().orderHostFlowPacket(hostId, body) }
            val resp = result.getOrNull()
            val data = resp?.data as? JsonObject
            if (resp != null && resp.status == 200 && data != null) {
                val orderId = data.long("id")
                val amount = data.num("amount")
                val needPay = data.flag("need_pay") || amount > 0
                if (orderId <= 0) {
                    _state.update {
                        it.copy(buying = false, message = resp.msg.ifBlank { "购买失败，请稍后重试" })
                    }
                    return@launch
                }
                _state.update {
                    it.copy(
                        buying = false,
                        dialogPacket = null,
                        captcha = null,
                        captchaRequired = false,
                    )
                }
                launch { fetchCaptchaStatus() }
                if (needPay) {
                    _state.update { it.copy(outcome = FlowOrderOutcome(orderId, amount, hostId)) }
                } else {
                    _state.update { it.copy(message = resp.msg.ifBlank { "购买成功" }) }
                    refreshMine()
                    loadPackets(hostId)
                }
            } else {
                val errData = resp?.data as? JsonObject
                val msg = result.exceptionOrNull()?.let(::actionError)
                    ?: resp?.msg?.takeIf { it.isNotBlank() }
                    ?: "购买失败，请稍后重试"
                val captchaNeeded = errData?.flag("captcha_required") == true || msg.contains("验证码")
                _state.update {
                    it.copy(
                        buying = false,
                        captchaRequired = if (captchaNeeded) true else it.captchaRequired,
                        captcha = if (captchaNeeded) null else it.captcha,
                        message = msg,
                    )
                }
                if (captchaNeeded) refreshCaptcha()
            }
        }
    }

    fun consumeOutcome() {
        _state.update { it.copy(outcome = null) }
    }

    fun clearMessage() {
        _state.update { it.copy(message = null) }
    }

    private suspend fun fetchCaptchaStatus() {
        val resp = runCatching { pluginRepository.api().flowPacketCaptchaStatus() }.getOrNull() ?: return
        if (resp.status != 200) return
        val data = resp.data as? JsonObject ?: return
        val required = data.flag("required")
        val needCaptcha = required && _state.value.captcha == null
        _state.update { it.copy(captchaRequired = required) }
        if (needCaptcha) refreshCaptcha()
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
