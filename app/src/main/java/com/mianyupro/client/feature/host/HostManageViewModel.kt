package com.mianyupro.client.feature.host

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.host.HostRepository
import com.mianyupro.client.core.host.HostImageGroup
import com.mianyupro.client.core.host.HostImageItem
import com.mianyupro.client.core.host.HostIpItem
import com.mianyupro.client.core.host.HostLogItem
import com.mianyupro.client.core.host.HostStatusData
import dagger.hilt.android.lifecycle.HiltViewModel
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
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject

data class HostManageUiState(
    val loading: Boolean = true,
    val hostId: Long = 0,
    val productId: Long = 0,
    val prefix: String = "",
    val status: HostStatusData? = null,
    val cpuUsage: String? = null,
    val memoryUsage: String? = null,
    val flow: JsonObject? = null,
    val ips: List<HostIpItem> = emptyList(),
    val logs: List<HostLogItem> = emptyList(),
    val images: List<HostImageGroup> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
    val vncUrl: String? = null,
    val showOperatePassword: Boolean = false,
)

@HiltViewModel
class HostManageViewModel @Inject constructor(
    private val repository: HostRepository,
    private val configRepository: ConfigRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HostManageUiState())
    val state: StateFlow<HostManageUiState> = _state.asStateFlow()

    fun baseUrl(): String = configRepository.get().baseUrl

    private data class PendingOp(
        val path: String,
        val body: Map<String, String>,
        val expectVnc: Boolean,
    )

    private var pendingOp: PendingOp? = null

    fun load(hostId: Long, productId: Long, prefix: String) {
        val s = _state.value
        if (!s.loading && s.hostId == hostId && s.prefix == prefix && s.productId == productId) {
            refreshStatus()
            return
        }
        _state.update {
            it.copy(hostId = hostId, productId = productId, prefix = prefix, loading = true)
        }
        viewModelScope.launch {
            val api = repository.api()
            runCatching { api.getRaw("$prefix/$hostId/status") }
                .onSuccess { resp -> _state.update { it.copy(status = parseStatus(resp.data)) } }
            runCatching { api.getRaw("$prefix/$hostId/real_data") }
                .onSuccess { resp ->
                    val obj = resp.data as? JsonObject
                    _state.update {
                        it.copy(
                            cpuUsage = obj?.str("cpu_usage"),
                            memoryUsage = obj?.str("memory_usage"),
                        )
                    }
                }
            runCatching { api.getRaw("$prefix/$hostId/flow") }
                .onSuccess { resp -> _state.update { it.copy(flow = resp.data as? JsonObject) } }
            runCatching { api.getRaw("$prefix/$hostId/ip") }
                .onSuccess { resp ->
                    val list = ((resp.data as? JsonObject)?.get("list") as? JsonArray)
                        ?.mapNotNull { (it as? JsonObject)?.let(::parseIp) }
                        .orEmpty()
                    _state.update { it.copy(ips = list) }
                }
            runCatching { api.getRaw("$prefix/$hostId/log?page=1&limit=20") }
                .onSuccess { resp ->
                    val arr = ((resp.data as? JsonObject)?.get("list") as? JsonArray).orEmpty()
                    _state.update { it.copy(logs = arr.mapNotNull { e -> (e as? JsonObject)?.let(::parseLog) }) }
                }
            _state.update { it.copy(loading = false) }
            loadImages(productId, prefix)
        }
    }

    private fun loadImages(productId: Long, prefix: String) {
        if (productId <= 0) return
        val suffix = prefix.removePrefix("remf_")
        viewModelScope.launch {
            runCatching { repository.api().getRaw("product/$productId/remf_$suffix/image") }
                .onSuccess { resp ->
                    val groups = parseImages(resp.data)
                    _state.update { it.copy(images = groups) }
                }
        }
    }

    fun refreshStatus() {
        val s = _state.value
        if (s.prefix.isBlank() || s.hostId <= 0) return
        viewModelScope.launch {
            runCatching { repository.api().getRaw("${s.prefix}/${s.hostId}/status") }
                .onSuccess { resp -> _state.update { it.copy(status = parseStatus(resp.data)) } }
        }
    }

    fun power(action: String) = perform("${_state.value.prefix}/${_state.value.hostId}/$action", emptyMap())

    fun vnc() = perform("${_state.value.prefix}/${_state.value.hostId}/vnc", emptyMap(), expectVnc = true)

    fun restartVnc() = perform("${_state.value.prefix}/${_state.value.hostId}/vnc/start", emptyMap())

    fun resetPassword(password: String) =
        perform("${_state.value.prefix}/${_state.value.hostId}/reset_password", mapOf("password" to password))

    fun rescue(type: String, password: String) = perform(
        "${_state.value.prefix}/${_state.value.hostId}/rescue",
        mapOf("type" to type, "password" to password),
    )

    fun exitRescue() {
        val s = _state.value
        val path = if (s.prefix == "remf_finance") {
            "${s.prefix}/${s.hostId}/exit_rescue"
        } else {
            "${s.prefix}/${s.hostId}/rescue/exit"
        }
        perform(path, emptyMap())
    }

    fun reinstall(imageId: Long, password: String, port: String, formatDataDisk: Boolean) = perform(
        "${_state.value.prefix}/${_state.value.hostId}/reinstall",
        mapOf(
            "image_id" to imageId.toString(),
            "password" to password,
            "port" to port,
            "format_data_disk" to if (formatDataDisk) "1" else "0",
        ),
    )

    fun submitOperatePassword(password: String) {
        val op = pendingOp
        pendingOp = null
        _state.update { it.copy(showOperatePassword = false) }
        if (op != null) perform(op.path, op.body, op.expectVnc, password)
    }

    fun dismissOperatePassword() {
        pendingOp = null
        _state.update { it.copy(showOperatePassword = false) }
    }

    fun consumeVnc() = _state.update { it.copy(vncUrl = null) }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun perform(
        path: String,
        body: Map<String, String>,
        expectVnc: Boolean = false,
        operatePassword: String? = null,
    ) {
        if (path.startsWith("/")) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            val payload = buildJsonObject {
                body.forEach { (k, v) -> put(k, v) }
                if (!operatePassword.isNullOrBlank()) {
                    put("client_operate_password", operatePassword)
                    put("remember_operate_password", "1")
                }
            }
            runCatching { repository.api().postRaw(path, payload) }
                .onSuccess { resp ->
                    if (resp.status == 200) {
                        _state.update { it.copy(busy = false, message = resp.msg.ifBlank { "操作成功" }) }
                        if (expectVnc) {
                            val url = extractUrl(resp.data)
                            if (!url.isNullOrBlank()) {
                                _state.update { it.copy(vncUrl = url) }
                            }
                        }
                        refreshStatus()
                    } else {
                        val needOperate = (resp.data as? JsonObject)
                            ?.get("operate_password")
                            ?.let { (it as? JsonPrimitive)?.contentOrNull } == "1"
                        if (needOperate && operatePassword == null) {
                            pendingOp = PendingOp(path, body, expectVnc)
                            _state.update { it.copy(busy = false, showOperatePassword = true) }
                        } else {
                            _state.update { it.copy(busy = false, message = resp.msg.ifBlank { "操作失败" }) }
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(busy = false, message = e.message ?: "网络异常") }
                }
        }
    }

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.long(key: String): Long =
        (this[key] as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: 0L

    private fun parseStatus(data: JsonElement?): HostStatusData? {
        val obj = data as? JsonObject ?: return null
        return HostStatusData(status = obj.str("status").orEmpty(), desc = obj.str("desc").orEmpty())
    }

    private fun parseIp(obj: JsonObject): HostIpItem? {
        val ip = obj.str("ip").orEmpty()
        if (ip.isBlank()) return null
        return HostIpItem(
            ip = ip,
            subnetMask = obj.str("subnet_mask").orEmpty(),
            gateway = obj.str("gateway").orEmpty(),
        )
    }

    private fun parseLog(obj: JsonObject): HostLogItem = HostLogItem(
        id = obj.long("id"),
        description = obj.str("description").orEmpty(),
        createTime = obj.long("create_time"),
        ip = obj.str("ip").orEmpty(),
    )

    private fun parseImages(data: JsonElement?): List<HostImageGroup> {
        val arr = when (data) {
            is JsonArray -> data
            is JsonObject -> (data["list"] as? JsonArray) ?: (data["image"] as? JsonArray) ?: JsonArray(emptyList())
            else -> JsonArray(emptyList())
        }
        return arr.mapNotNull { groupEl ->
            val g = groupEl as? JsonObject ?: return@mapNotNull null
            val images = ((g["image"] as? JsonArray) ?: (g["images"] as? JsonArray) ?: JsonArray(emptyList()))
                .mapNotNull { imgEl ->
                    val img = imgEl as? JsonObject ?: return@mapNotNull null
                    val id = img.long("id")
                    val name = img.str("name").orEmpty()
                    if (id > 0 && name.isNotBlank()) HostImageItem(id, name) else null
                }
            if (images.isEmpty()) return@mapNotNull null
            HostImageGroup(id = g.long("id"), name = g.str("name").orEmpty(), images = images)
        }
    }

    private fun extractUrl(data: JsonElement?): String? = when (data) {
        is JsonPrimitive -> data.contentOrNull
        is JsonObject -> data.str("url") ?: data.str("vnc_url")
        else -> null
    }
}
