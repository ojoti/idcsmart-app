package com.mianyupro.client.feature.host

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.host.HostIpItem
import com.mianyupro.client.core.host.HostRepository
import com.mianyupro.client.core.network.ApiResponse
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
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import java.net.URLEncoder
import javax.inject.Inject

enum class AdvancedSection(val title: String) {
    Disk("磁盘管理"),
    Snapshot("快照"),
    Backup("备份"),
    Quota("快照/备份额度"),
    Traffic("流量包"),
    Vpc("VPC 网络"),
    NatAcl("NAT 转发"),
    NatWeb("NAT 建站"),
    Ip("附加 IP"),
    Defence("防御升级"),
    CommonConfig("配置升级"),
    Recommend("套餐升降级"),
    Remote("远程连接"),
}

data class AdvHostInfo(
    val ip: String = "",
    val additionalIp: String = "",
    val ipNum: Int = 0,
    val ipv6Num: Int = 0,
    val snapNum: Int = 0,
    val backupNum: Int = 0,
    val cpu: String = "",
    val memory: String = "",
    val bw: String = "",
    val peakDefence: String = "",
    val lineId: Long = 0,
    val lineName: String = "",
    val billType: String = "",
    val networkType: String = "",
    val gpu: String = "",
    val vpcPrivateIp: String = "",
    val simulatePhysicalMachineEnable: Boolean = false,
    val showPanelPasswordEnable: Boolean = false,
    val natAclLimit: Int = 0,
    val natWebLimit: Int = 0,
    val modelConfigId: Long = 0,
    val modelName: String = "",
    val modelCpu: String = "",
    val modelMemory: String = "",
    val modelDisk: String = "",
    val modelGpu: String = "",
    val optionalMemory: List<OptionalOption> = emptyList(),
    val optionalDisk: List<OptionalOption> = emptyList(),
    val optionalGpu: List<OptionalOption> = emptyList(),
    val currentMemory: Map<Long, Int> = emptyMap(),
    val currentDisk: Map<Long, Int> = emptyMap(),
    val currentGpu: Map<Long, Int> = emptyMap(),
    val maxMemoryNum: Int = 0,
    val maxDiskNum: Int = 0,
    val maxGpuNum: Int = 0,
)

data class OptionalOption(val id: Long, val name: String)

data class DiskTypeOption(
    val value: String,
    val label: String,
    val radioSizes: List<Long> = emptyList(),
    val minSize: Long = 0,
    val maxSize: Long = 0,
)

data class LineChoice(val value: String, val label: String)

data class LineConfig(
    val billType: String = "",
    val bwOptions: List<LineChoice> = emptyList(),
    val bwHint: String = "",
    val flowOptions: List<LineChoice> = emptyList(),
    val flowBws: Map<String, List<LineChoice>> = emptyMap(),
    val defenceOptions: List<LineChoice> = emptyList(),
    val ipOptions: List<LineChoice> = emptyList(),
    val ipHint: String = "",
)

data class OrderPrice(
    val price: String,
    val description: String,
    val priceDifference: String,
)

data class DiskItem(
    val id: Long,
    val name: String,
    val size: Long,
    val type: String,
    val type2: String,
    val isFree: Boolean,
    val status: Int,
    val createTime: Long,
)

data class SnapshotItem(
    val id: Long,
    val name: String,
    val createTime: Long,
    val notes: String,
    val status: Int,
)

data class TrafficPackageItem(
    val id: Long,
    val name: String,
    val size: String,
    val used: String,
    val expireTime: Long,
    val expireWithReset: Boolean,
    val status: Int,
)

data class VpcItem(
    val id: Long,
    val name: String,
    val ips: String,
    val hostNames: List<String>,
)

data class NatAclItem(
    val id: Long,
    val name: String,
    val ip: String,
    val intPort: Int,
    val protocol: Int,
)

data class NatWebItem(
    val id: Long,
    val domain: String,
    val extPort: Int,
    val intPort: Int,
)

data class DefenceOption(val value: String, val desc: String)

data class QuotaOption(val num: Int, val price: String)

data class RecommendItem(
    val id: Long,
    val name: String,
    val description: String,
    val cpu: String,
    val memory: String,
    val systemDiskSize: String,
    val dataDiskSize: String,
    val bw: String,
    val flow: String,
    val peakDefence: String,
    val ipNum: String,
    val current: Boolean,
)

data class RemoteInfo(
    val rescue: Boolean = false,
    val username: String = "",
    val password: String = "",
    val port: String = "",
    val ipNum: String = "",
    val panelPass: String = "",
    val vpcPrivateIp: String = "",
    val systemDiskRealSize: String = "",
    val simulatePhysicalMachine: Int = 0,
)

data class HostAdvancedUiState(
    val loading: Boolean = true,
    val hostId: Long = 0,
    val productId: Long = 0,
    val prefix: String = "",
    val section: AdvancedSection? = null,
    val busy: Boolean = false,
    val sectionLoading: Boolean = false,
    val message: String? = null,
    val pendingOrderId: Long? = null,
    val host: AdvHostInfo = AdvHostInfo(),
    val ips: List<HostIpItem> = emptyList(),
    val lineConfig: LineConfig? = null,
    val diskTypes: List<DiskTypeOption> = emptyList(),
    val snapQuotaOptions: List<QuotaOption> = emptyList(),
    val backupQuotaOptions: List<QuotaOption> = emptyList(),
    val quotaType: String = "snap",
    val disks: List<DiskItem> = emptyList(),
    val snapshots: List<SnapshotItem> = emptyList(),
    val backups: List<SnapshotItem> = emptyList(),
    val quotaPrice: OrderPrice? = null,
    val traffic: List<TrafficPackageItem> = emptyList(),
    val vpcs: List<VpcItem> = emptyList(),
    val natAcls: List<NatAclItem> = emptyList(),
    val natWebs: List<NatWebItem> = emptyList(),
    val ipv6: List<String> = emptyList(),
    val recommend: List<RecommendItem> = emptyList(),
    val recommendPrice: OrderPrice? = null,
    val defenceIp: String = "",
    val defenceCurrent: String = "",
    val defenceOptions: List<DefenceOption> = emptyList(),
    val defencePrice: OrderPrice? = null,
    val configPrice: OrderPrice? = null,
    val diskPrice: OrderPrice? = null,
    val resizePrice: OrderPrice? = null,
    val ipPrice: OrderPrice? = null,
    val remote: RemoteInfo? = null,
    val reinstallStatus: String = "",
) {
    val isCloud: Boolean get() = prefix == "remf_cloud"
}

@HiltViewModel
class HostAdvancedViewModel @Inject constructor(
    private val repository: HostRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HostAdvancedUiState())
    val state: StateFlow<HostAdvancedUiState> = _state.asStateFlow()

    fun load(hostId: Long, productId: Long, prefix: String) {
        val s = _state.value
        if (!s.loading && s.hostId == hostId && s.productId == productId && s.prefix == prefix) {
            _state.update { it.copy(section = null, sectionLoading = false, busy = false, message = null) }
            return
        }
        _state.value = HostAdvancedUiState(loading = true, hostId = hostId, productId = productId, prefix = prefix)
        viewModelScope.launch {
            val api = repository.api()
            runCatching { api.getRaw("$prefix/$hostId") }.onSuccess { resp ->
                val obj = resp.data as? JsonObject
                if (obj != null) {
                    _state.update { it.copy(host = parseHostInfo(obj)) }
                }
            }
            runCatching { api.getRaw("$prefix/$hostId/ip") }.onSuccess { resp ->
                val arr = extractList(resp.data)
                _state.update { st ->
                    st.copy(ips = arr.mapNotNull { (it as? JsonObject)?.let(::parseIp) })
                }
            }
            if (prefix == "remf_cloud") {
                if (productId > 0) {
                    runCatching { api.getRaw("product/$productId/remf_cloud/order_page") }.onSuccess { resp ->
                        val data = resp.data as? JsonObject ?: return@onSuccess
                        _state.update {
                            it.copy(
                                diskTypes = parseDiskTypes(data["data_disk"]),
                                snapQuotaOptions = parseQuotaOptions(data["snap_config"]),
                                backupQuotaOptions = parseQuotaOptions(data["backup_config"]),
                            )
                        }
                    }
                }
                val lineId = _state.value.host.lineId
                if (lineId > 0 && productId > 0) {
                    runCatching { api.getRaw("product/$productId/remf_cloud/line/$lineId") }.onSuccess { resp ->
                        _state.update { it.copy(lineConfig = parseLineConfig(resp.data)) }
                    }
                }
            } else {
                val lineId = _state.value.host.lineId
                if (lineId > 0 && productId > 0) {
                    runCatching { api.getRaw("product/$productId/remf_dcim/line/$lineId") }.onSuccess { resp ->
                        _state.update { it.copy(lineConfig = parseLineConfig(resp.data)) }
                    }
                }
            }
            _state.update { it.copy(loading = false) }
        }
    }

    fun openSection(section: AdvancedSection) {
        _state.update { it.copy(section = section, sectionLoading = false) }
        loadSection(section)
    }

    fun closeSection() = _state.update { it.copy(section = null) }

    fun refreshSection() {
        val section = _state.value.section ?: return
        if (_state.value.busy) return
        loadSection(section)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun consumeOrder() = _state.update { it.copy(pendingOrderId = null) }

    fun clearDiskPrice() = _state.update { it.copy(diskPrice = null) }

    fun clearResizePrice() = _state.update { it.copy(resizePrice = null) }

    fun defenceIpCandidates(): List<String> {
        val h = _state.value.host
        val fromHost = buildList {
            h.ip.split(',', ';').map { it.trim() }.filter { it.isNotBlank() }.forEach { add(it) }
            h.additionalIp.split(',', ';').map { it.trim() }.filter { it.isNotBlank() }.forEach { add(it) }
        }
        return (fromHost + _state.value.ips.map { it.ip }).distinct()
    }

    fun mountDisk(diskId: Long) = runAction("挂载成功", { reloadSection() }) {
        repository.api().postRaw("${base()}/disk/$diskId/mount")
    }

    fun unmountDisk(diskId: Long) = runAction("卸载成功", { reloadSection() }) {
        repository.api().postRaw("${base()}/disk/$diskId/unmount")
    }

    fun priceBuyDisk(type: String, size: Long) {
        fetchPrice({ s, p -> s.copy(diskPrice = p) }) {
            repository.api().postRaw("${base()}/disk/price", buyDiskBody(type, size))
        }
    }

    fun orderBuyDisk(type: String, size: Long) = createOrder {
        repository.api().postRaw("${base()}/disk/order", buyDiskBody(type, size))
    }

    fun priceResizeDisk(diskId: Long, size: Long) {
        fetchPrice({ s, p -> s.copy(resizePrice = p) }) {
            repository.api().postRaw("${base()}/disk/resize", resizeDiskBody(diskId, size))
        }
    }

    fun orderResizeDisk(diskId: Long, size: Long) = createOrder {
        repository.api().postRaw("${base()}/disk/resize/order", resizeDiskBody(diskId, size))
    }

    fun createSnapshot(name: String, diskId: Long) = runAction("快照创建任务已提交", { reloadSection() }) {
        repository.api().postRaw("${base()}/snapshot", buildJsonObject {
            put("name", name)
            put("disk_id", diskId)
        })
    }

    fun restoreSnapshot(snapshotId: Long) = runAction("快照还原任务已提交", { reloadSection() }) {
        repository.api().postRaw("${base()}/snapshot/restore", buildJsonObject { put("snapshot_id", snapshotId) })
    }

    fun deleteSnapshot(snapshotId: Long) = runAction("快照已删除", { reloadSection() }) {
        repository.api().deleteRaw("${base()}/snapshot/$snapshotId")
    }

    fun createBackup(name: String, diskId: Long) = runAction("备份创建任务已提交", { reloadSection() }) {
        repository.api().postRaw("${base()}/backup", buildJsonObject {
            put("name", name)
            put("disk_id", diskId)
        })
    }

    fun restoreBackup(backupId: Long) = runAction("备份还原任务已提交", { reloadSection() }) {
        repository.api().postRaw("${base()}/backup/restore", buildJsonObject { put("backup_id", backupId) })
    }

    fun deleteBackup(backupId: Long) = runAction("备份已删除", { reloadSection() }) {
        repository.api().deleteRaw("${base()}/backup/$backupId")
    }

    fun setQuotaType(type: String) = _state.update { it.copy(quotaType = type, quotaPrice = null) }

    fun priceQuota(type: String, num: Int) {
        fetchPrice({ s, p -> s.copy(quotaPrice = p) }) {
            repository.api().getRaw("${base()}/backup_config?type=$type&num=$num")
        }
    }

    fun orderQuota(type: String, num: Int) = createOrder {
        repository.api().postRaw("${base()}/backup_config/order", buildJsonObject {
            put("type", type)
            put("num", num)
        })
    }

    fun createVpc(name: String, ips: String) = runAction("VPC 网络已创建", { reloadSection() }) {
        repository.api().postRaw("${base()}/vpc_network", buildJsonObject {
            put("name", name)
            if (ips.isNotBlank()) put("ips", ips)
        })
    }

    fun renameVpc(id: Long, name: String) = runAction("VPC 网络已重命名", { reloadSection() }) {
        repository.api().putRaw("${base()}/vpc_network/$id", buildJsonObject { put("name", name) })
    }

    fun deleteVpc(id: Long) = runAction("VPC 网络已删除", { reloadSection() }) {
        repository.api().deleteRaw("${base()}/vpc_network/$id")
    }

    fun switchVpc(id: Long) = runAction("VPC 网络已切换", { reloadSection() }) {
        repository.api().putRaw("${base()}/vpc_network", buildJsonObject { put("vpc_network_id", id) })
    }

    fun createNatAcl(name: String, intPort: Int, protocol: Int, extPort: Int?) =
        runAction("NAT 转发已创建", { reloadSection() }) {
            repository.api().postRaw("${base()}/nat_acl", buildJsonObject {
                put("name", name)
                put("int_port", intPort)
                put("protocol", protocol)
                if (extPort != null) put("ext_port", extPort)
            })
        }

    fun deleteNatAcl(id: Long) = runAction("NAT 转发已删除", { reloadSection() }) {
        repository.api().deleteRaw(
            "${base()}/nat_acl?nat_acl_id=$id",
            buildJsonObject { put("nat_acl_id", id) },
        )
    }

    fun createNatWeb(domain: String, intPort: Int) = runAction("NAT 建站已创建", { reloadSection() }) {
        repository.api().postRaw("${base()}/nat_web", buildJsonObject {
            put("domain", domain)
            put("int_port", intPort)
        })
    }

    fun deleteNatWeb(id: Long) = runAction("NAT 建站已删除", { reloadSection() }) {
        repository.api().deleteRaw(
            "${base()}/nat_web?nat_web_id=$id",
            buildJsonObject { put("nat_web_id", id) },
        )
    }

    fun priceIpNum(num: Int) {
        fetchPrice({ s, p -> s.copy(ipPrice = p) }) {
            repository.api().getRaw("${base()}/ip_num?ip_num=$num")
        }
    }

    fun orderIpNum(num: Int) = createOrder {
        repository.api().postRaw("${base()}/ip_num/order", buildJsonObject { put("ip_num", num) })
    }

    fun selectDefenceIp(ip: String) {
        if (_state.value.defenceIp == ip && _state.value.defenceOptions.isNotEmpty()) return
        _state.update { it.copy(defenceIp = ip, defenceOptions = emptyList(), defenceCurrent = "", defencePrice = null) }
        viewModelScope.launch { fetchDefenceConfig(ip) }
    }

    fun priceDefence(peak: String) {
        val ip = _state.value.defenceIp
        if (ip.isBlank()) return
        fetchPrice({ s, p -> s.copy(defencePrice = p) }) {
            repository.api().getRaw("${base()}/upgrade_defence/price?ip=${enc(ip)}&peak_defence=${enc(peak)}")
        }
    }

    fun orderDefence(peak: String) {
        val ip = _state.value.defenceIp
        if (ip.isBlank()) return
        createOrder {
            repository.api().postRaw("${base()}/upgrade_defence/order", buildJsonObject {
                put("ip", ip)
                put("peak_defence", peak)
            })
        }
    }

    fun priceCloudConfig(cpu: String, memory: String, bw: String?, flow: String?, peakDefence: String?) {
        val query = buildString {
            append("${base()}/common_config?cpu=${enc(cpu)}&memory=${enc(memory)}")
            if (!bw.isNullOrBlank()) append("&bw=${enc(bw)}")
            if (!flow.isNullOrBlank()) append("&flow=${enc(flow)}")
            if (!peakDefence.isNullOrBlank()) append("&peak_defence=${enc(peakDefence)}")
        }
        fetchPrice({ s, p -> s.copy(configPrice = p) }) { repository.api().getRaw(query) }
    }

    fun orderCloudConfig(cpu: String, memory: String, bw: String?, flow: String?, peakDefence: String?) =
        createOrder {
            repository.api().postRaw("${base()}/common_config/order", buildJsonObject {
                put("cpu", cpu)
                put("memory", memory)
                if (!bw.isNullOrBlank()) put("bw", bw)
                if (!flow.isNullOrBlank()) put("flow", flow)
                if (!peakDefence.isNullOrBlank()) put("peak_defence", peakDefence)
            })
        }

    fun priceDcimConfig(
        ipNum: String?,
        bw: String?,
        flow: String?,
        peakDefence: String?,
        memory: Map<Long, Int>,
        disk: Map<Long, Int>,
        gpu: Map<Long, Int>,
    ) {
        val query = buildString {
            append("${base()}/common_config?")
            val parts = mutableListOf<String>()
            if (!ipNum.isNullOrBlank()) parts.add("ip_num=${enc(ipNum)}")
            if (!bw.isNullOrBlank()) parts.add("bw=${enc(bw)}")
            if (!flow.isNullOrBlank()) parts.add("flow=${enc(flow)}")
            if (!peakDefence.isNullOrBlank()) parts.add("peak_defence=${enc(peakDefence)}")
            memory.forEach { (id, count) -> parts.add("optional_memory%5B$id%5D=$count") }
            disk.forEach { (id, count) -> parts.add("optional_disk%5B$id%5D=$count") }
            gpu.forEach { (id, count) -> parts.add("optional_gpu%5B$id%5D=$count") }
            append(parts.joinToString("&"))
        }
        fetchPrice({ s, p -> s.copy(configPrice = p) }) { repository.api().getRaw(query) }
    }

    fun orderDcimConfig(
        ipNum: String?,
        bw: String?,
        flow: String?,
        peakDefence: String?,
        memory: Map<Long, Int>,
        disk: Map<Long, Int>,
        gpu: Map<Long, Int>,
    ) = createOrder {
        repository.api().postRaw("${base()}/common_config/order", buildJsonObject {
            if (!ipNum.isNullOrBlank()) put("ip_num", ipNum)
            if (!bw.isNullOrBlank()) put("bw", bw)
            if (!flow.isNullOrBlank()) put("flow", flow)
            if (!peakDefence.isNullOrBlank()) put("peak_defence", peakDefence)
            put("optional_memory", countsToJson(memory))
            put("optional_disk", countsToJson(disk))
            put("optional_gpu", countsToJson(gpu))
        })
    }

    fun selectRecommend(id: Long) {
        fetchPrice({ s, p -> s.copy(recommendPrice = p) }) {
            repository.api().getRaw("${base()}/recommend_config/price?recommend_config_id=$id")
        }
    }

    fun orderRecommend(id: Long) = createOrder {
        repository.api().postRaw("${base()}/recommend_config/order", buildJsonObject { put("recommend_config_id", id) })
    }

    fun queryReinstallStatus() {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching { repository.api().getRaw("${base()}/reinstall_status") }
                .onSuccess { resp ->
                    val text = when {
                        resp.status != 200 -> resp.msg.ifBlank { "查询失败" }
                        resp.data is JsonObject && (resp.data as JsonObject).str("task_type") == "0" ->
                            "系统正在重装中，请稍候…"
                        else -> resp.msg.ifBlank { "当前没有进行中的重装任务" }
                    }
                    _state.update { it.copy(busy = false, reinstallStatus = text) }
                }
                .onFailure { e -> _state.update { it.copy(busy = false, reinstallStatus = e.message ?: "网络异常") } }
        }
    }

    fun toggleSimulatePhysical(enable: Boolean) = runAction(
        successDefault = if (enable) "已开启模拟物理机运行" else "已关闭模拟物理机运行",
        after = { reloadSection() },
    ) {
        repository.api().postRaw(
            "${base()}/simulate_physical_machine",
            buildJsonObject { put("simulate_physical_machine", if (enable) 1 else 0) },
        )
    }

    private fun reloadSection() {
        val section = _state.value.section ?: return
        loadSection(section, showLoading = false)
    }

    private fun loadSection(section: AdvancedSection, showLoading: Boolean = true) {
        val s = _state.value
        val prefix = s.prefix
        val hostId = s.hostId
        if (prefix.isBlank() || hostId <= 0) return
        when (section) {
            AdvancedSection.Quota -> {
                _state.update { it.copy(sectionLoading = false, quotaPrice = null) }
                return
            }

            AdvancedSection.CommonConfig -> {
                _state.update { it.copy(sectionLoading = false, configPrice = null) }
                return
            }

            else -> Unit
        }
        if (showLoading) {
            _state.update { it.copy(sectionLoading = true) }
        }
        val base = "$prefix/$hostId"
        viewModelScope.launch {
            val api = repository.api()
            when (section) {
                AdvancedSection.Disk -> runCatching { api.getRaw("$base/disk") }
                    .onSuccess { resp -> _state.update { it.copy(disks = parseDiskList(resp.data)) } }

                AdvancedSection.Snapshot, AdvancedSection.Backup -> {
                    val isBackup = section == AdvancedSection.Backup
                    runCatching { api.getRaw("$base/${if (isBackup) "backup" else "snapshot"}?page=1&limit=50") }
                        .onSuccess { resp ->
                            val items = parseBackupList(resp.data)
                            _state.update {
                                if (isBackup) it.copy(backups = items) else it.copy(snapshots = items)
                            }
                        }
                    runCatching { api.getRaw("$base/disk") }
                        .onSuccess { resp -> _state.update { it.copy(disks = parseDiskList(resp.data)) } }
                }

                AdvancedSection.Traffic -> runCatching { api.getRaw("$base/traffic_package?page=1&limit=50") }
                    .onSuccess { resp -> _state.update { it.copy(traffic = parseTrafficList(resp.data)) } }

                AdvancedSection.Vpc -> runCatching { api.getRaw("$base/vpc_network?page=1&limit=50") }
                    .onSuccess { resp -> _state.update { it.copy(vpcs = parseVpcList(resp.data)) } }

                AdvancedSection.NatAcl -> runCatching { api.getRaw("$base/nat_acl") }
                    .onSuccess { resp -> _state.update { it.copy(natAcls = parseNatAclList(resp.data)) } }

                AdvancedSection.NatWeb -> runCatching { api.getRaw("$base/nat_web") }
                    .onSuccess { resp -> _state.update { it.copy(natWebs = parseNatWebList(resp.data)) } }

                AdvancedSection.Ip -> runCatching { api.getRaw("$base/ipv6?page=1&limit=50") }
                    .onSuccess { resp -> _state.update { it.copy(ipv6 = parseIpv6List(resp.data)) } }

                AdvancedSection.Defence -> {
                    val ip = _state.value.defenceIp.ifBlank { defenceIpCandidates().firstOrNull().orEmpty() }
                    if (ip.isNotBlank()) {
                        fetchDefenceConfig(ip)
                    } else {
                        _state.update { it.copy(defenceIp = "", defenceOptions = emptyList(), defenceCurrent = "", defencePrice = null) }
                    }
                }

                AdvancedSection.Recommend -> runCatching { api.getRaw("$base/recommend_config") }
                    .onSuccess { resp -> _state.update { it.copy(recommend = parseRecommendList(resp.data), recommendPrice = null) } }

                AdvancedSection.Remote -> runCatching { api.getRaw("$base/remote_info") }
                    .onSuccess { resp ->
                        val obj = resp.data as? JsonObject
                        if (resp.status == 200 && obj != null) {
                            _state.update { it.copy(remote = parseRemote(obj)) }
                        }
                    }

                else -> Unit
            }
            if (_state.value.section == section) {
                _state.update { it.copy(sectionLoading = false) }
            }
        }
    }

    private suspend fun fetchDefenceConfig(ip: String) {
        _state.update { it.copy(defenceIp = ip, defenceOptions = emptyList(), defenceCurrent = "", defencePrice = null) }
        runCatching { repository.api().getRaw("${base()}/upgrade_defence_config?ip=${enc(ip)}") }
            .onSuccess { resp ->
                val o = resp.data as? JsonObject
                if (resp.status == 200 && o != null) {
                    val options = (o["defence"] as? JsonArray)?.mapNotNull { e ->
                        val d = e as? JsonObject ?: return@mapNotNull null
                        val value = d.str("value").orEmpty()
                        if (value.isBlank()) return@mapNotNull null
                        DefenceOption(value, d.str("desc").orEmpty().ifBlank { value })
                    }.orEmpty()
                    _state.update {
                        it.copy(defenceOptions = options, defenceCurrent = o.str("current_defence").orEmpty())
                    }
                } else if (_state.value.defenceIp == ip) {
                    _state.update { it.copy(message = resp.msg.ifBlank { "获取防御配置失败" }) }
                }
            }
            .onFailure { e -> _state.update { it.copy(message = e.message ?: "网络异常") } }
    }

    private fun fetchPrice(
        apply: (HostAdvancedUiState, OrderPrice) -> HostAdvancedUiState,
        block: suspend () -> ApiResponse<JsonElement>,
    ) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching { block() }
                .onSuccess { resp ->
                    val price = if (resp.status == 200) parsePrice(resp.data) else null
                    if (price != null) {
                        _state.update { apply(it, price).copy(busy = false) }
                    } else {
                        _state.update { it.copy(busy = false, message = resp.msg.ifBlank { "价格获取失败" }) }
                    }
                }
                .onFailure { e -> _state.update { it.copy(busy = false, message = e.message ?: "网络异常") } }
        }
    }

    private fun createOrder(block: suspend () -> ApiResponse<JsonElement>) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching { block() }
                .onSuccess { resp ->
                    val id = when (val d = resp.data) {
                        is JsonObject -> d.long("id")
                        is JsonPrimitive -> d.contentOrNull?.toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    if (resp.status == 200 && id > 0) {
                        _state.update { it.copy(busy = false, pendingOrderId = id) }
                    } else {
                        _state.update { it.copy(busy = false, message = resp.msg.ifBlank { "创建订单失败" }) }
                    }
                }
                .onFailure { e -> _state.update { it.copy(busy = false, message = e.message ?: "网络异常") } }
        }
    }

    private fun runAction(
        successDefault: String = "操作成功",
        after: (() -> Unit)? = null,
        block: suspend () -> ApiResponse<JsonElement>,
    ) {
        if (_state.value.busy) return
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching { block() }
                .onSuccess { resp ->
                    if (resp.status == 200) {
                        _state.update { it.copy(busy = false, message = resp.msg.ifBlank { successDefault }) }
                        after?.invoke()
                    } else {
                        _state.update { it.copy(busy = false, message = resp.msg.ifBlank { "操作失败" }) }
                    }
                }
                .onFailure { e -> _state.update { it.copy(busy = false, message = e.message ?: "网络异常") } }
        }
    }

    private fun base(): String = "${_state.value.prefix}/${_state.value.hostId}"

    private fun buyDiskBody(type: String, size: Long) = buildJsonObject {
        put("remove_disk_id", JsonArray(emptyList()))
        put("add_disk", buildJsonArray {
            add(buildJsonObject {
                put("size", size)
                put("type", type)
            })
        })
    }

    private fun resizeDiskBody(diskId: Long, size: Long) = buildJsonObject {
        put("resize_data_disk", buildJsonArray {
            add(buildJsonObject {
                put("id", diskId)
                put("size", size)
            })
        })
    }

    private fun countsToJson(map: Map<Long, Int>) = buildJsonObject {
        map.forEach { (id, count) -> put(id.toString(), count) }
    }

    private fun enc(v: String): String = URLEncoder.encode(v, "UTF-8")

    private fun extractList(data: JsonElement?): JsonArray = when (data) {
        is JsonArray -> data
        is JsonObject -> (data["list"] as? JsonArray) ?: JsonArray(emptyList())
        else -> JsonArray(emptyList())
    }

    private fun parseHostInfo(o: JsonObject): AdvHostInfo {
        val line = o.obj("line")
        val config = o.obj("config")
        val model = o.obj("model_config")
        return AdvHostInfo(
            ip = o.str("ip").orEmpty(),
            additionalIp = o.str("additional_ip").orEmpty(),
            ipNum = o.int("ip_num"),
            ipv6Num = o.int("ipv6_num"),
            snapNum = o.int("snap_num"),
            backupNum = o.int("backup_num"),
            cpu = o.str("cpu").orEmpty(),
            memory = o.str("memory").orEmpty(),
            bw = o.str("bw").orEmpty(),
            peakDefence = o.str("peak_defence").orEmpty(),
            lineId = line?.long("id") ?: 0L,
            lineName = line?.str("name").orEmpty(),
            billType = line?.str("bill_type").orEmpty(),
            networkType = o.str("network_type").orEmpty(),
            gpu = o.str("gpu").orEmpty(),
            vpcPrivateIp = o.str("vpc_private_ip").orEmpty(),
            simulatePhysicalMachineEnable = config?.str("simulate_physical_machine_enable") == "1",
            showPanelPasswordEnable = config?.str("show_panel_password_enable") == "1",
            natAclLimit = o.int("nat_acl_limit"),
            natWebLimit = o.int("nat_web_limit"),
            modelConfigId = model?.long("id") ?: 0L,
            modelName = model?.str("name").orEmpty(),
            modelCpu = model?.str("cpu").orEmpty(),
            modelMemory = model?.str("memory").orEmpty(),
            modelDisk = model?.str("disk").orEmpty(),
            modelGpu = model?.str("gpu").orEmpty(),
            optionalMemory = parseOptionalOptions(model?.get("optional_memory")),
            optionalDisk = parseOptionalOptions(model?.get("optional_disk")),
            optionalGpu = parseOptionalOptions(model?.get("optional_gpu")),
            currentMemory = parseCountMap(o["optional_memory"]),
            currentDisk = parseCountMap(o["optional_disk"]),
            currentGpu = parseCountMap(o["optional_gpu"]),
            maxMemoryNum = model?.int("max_memory_num") ?: 0,
            maxDiskNum = model?.int("max_disk_num") ?: 0,
            maxGpuNum = model?.int("max_gpu_num") ?: 0,
        )
    }

    private fun parseOptionalOptions(el: JsonElement?): List<OptionalOption> {
        val arr = el as? JsonArray ?: return emptyList()
        return arr.mapNotNull { item ->
            val o = item as? JsonObject ?: return@mapNotNull null
            val id = o.long("id")
            if (id <= 0) return@mapNotNull null
            OptionalOption(id = id, name = o.str("value").orEmpty().ifBlank { "#$id" })
        }
    }

    private fun parseCountMap(el: JsonElement?): Map<Long, Int> {
        val o = el as? JsonObject ?: return emptyMap()
        return o.mapNotNull { (k, v) ->
            val id = k.toLongOrNull() ?: return@mapNotNull null
            val count = (v as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0
            id to count
        }.toMap()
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

    private fun parseDiskTypes(el: JsonElement?): List<DiskTypeOption> {
        val arr = el as? JsonArray ?: return emptyList()
        class Acc(var label: String = "", var input: Boolean = false) {
            val sizes = mutableListOf<Long>()
            var min: Long = 0
            var max: Long = 0
        }
        val map = linkedMapOf<String, Acc>()
        for (item in arr) {
            val o = item as? JsonObject ?: continue
            val other = o.obj("other_config")
            val rawType = other?.str("disk_type").orEmpty()
            val type = if (rawType.isBlank() || rawType == "无" || rawType == "不限") "" else rawType
            val multi = o.obj("customfield")
                ?.obj("multi_language")
                ?.obj("other_config")
                ?.str("disk_type")
            val label = multi?.takeIf { it.isNotBlank() }
                ?: rawType.takeIf { it.isNotBlank() } ?: "默认"
            val acc = map.getOrPut(type) { Acc(label = label) }
            if (o.str("type") == "radio") {
                acc.sizes.add(o.long("value"))
            } else {
                acc.input = true
                val minV = o.long("min_value")
                val maxV = o.long("max_value").let { if (it > 0) it else o.long("value") }
                if (minV > 0 && (acc.min == 0L || minV < acc.min)) acc.min = minV
                if (maxV > acc.max) acc.max = maxV
            }
        }
        return map.map { (value, acc) ->
            DiskTypeOption(
                value = value,
                label = acc.label,
                radioSizes = if (!acc.input) acc.sizes.distinct().sorted() else emptyList(),
                minSize = if (acc.input) acc.min else 0,
                maxSize = if (acc.input) acc.max else 0,
            )
        }
    }

    private fun parseQuotaOptions(el: JsonElement?): List<QuotaOption> {
        val arr = el as? JsonArray ?: return emptyList()
        return arr.mapNotNull { item ->
            val o = item as? JsonObject ?: return@mapNotNull null
            QuotaOption(num = o.int("num"), price = o.str("price").orEmpty())
        }.filter { it.num >= 0 }.sortedBy { it.num }
    }

    private fun parseLineConfig(el: JsonElement?): LineConfig? {
        val o = el as? JsonObject ?: return null
        if (o.isEmpty()) return null
        val (bwOptions, bwHint) = parseChoices(o["bw"], "M", zeroUnlimited = false)
        val (flowOptions, _) = parseChoices(o["flow"], "G", zeroUnlimited = true)
        val flowBws = mutableMapOf<String, List<LineChoice>>()
        (o["flow"] as? JsonArray)?.forEach { item ->
            val f = item as? JsonObject ?: return@forEach
            val value = f.str("value").orEmpty()
            if (value.isBlank()) return@forEach
            val choices = (f["bw"] as? JsonArray)?.mapNotNull { b ->
                val bo = b as? JsonObject ?: return@mapNotNull null
                val out = bo.str("out_bw").orEmpty().ifBlank { "0" }
                LineChoice(out, if (out == "0") "不限" else "${out}M")
            }?.distinctBy { it.value }.orEmpty()
            if (choices.isNotEmpty()) flowBws[value] = choices
        }
        val defenceOptions = (o["defence"] as? JsonArray)?.mapNotNull { item ->
            val d = item as? JsonObject ?: return@mapNotNull null
            val value = d.str("value").orEmpty()
            if (value.isBlank()) return@mapNotNull null
            LineChoice(value, d.str("desc").orEmpty().ifBlank { if (value == "0") "无防御" else "${value}G" })
        }.orEmpty()
        val (ipOptions, ipHint) = parseChoices(o["ip"], "个", zeroUnlimited = false)
        return LineConfig(
            billType = o.str("bill_type").orEmpty(),
            bwOptions = bwOptions,
            bwHint = bwHint,
            flowOptions = flowOptions,
            flowBws = flowBws,
            defenceOptions = defenceOptions,
            ipOptions = ipOptions,
            ipHint = ipHint,
        )
    }

    private fun parseChoices(el: JsonElement?, unit: String, zeroUnlimited: Boolean): Pair<List<LineChoice>, String> {
        val arr = el as? JsonArray ?: return emptyList<LineChoice>() to ""
        val objs = arr.mapNotNull { it as? JsonObject }
        if (objs.isEmpty()) return emptyList<LineChoice>() to ""
        if (objs.first().str("type") != "radio") {
            val minV = objs.mapNotNull { it.str("min_value")?.toLongOrNull() }.minOrNull() ?: 0L
            val maxV = objs.mapNotNull { it.str("max_value")?.toLongOrNull() ?: it.str("value")?.toLongOrNull() }.maxOrNull() ?: 0L
            val step = objs.first().str("step")?.toLongOrNull() ?: 0L
            val hint = buildString {
                if (maxV > 0) append("范围 ${minV}~${maxV}$unit")
                if (step > 1) append("，步长 $step")
            }
            return emptyList<LineChoice>() to hint
        }
        val list = objs.mapNotNull { o ->
            val v = o.str("value").orEmpty()
            if (v.isBlank()) return@mapNotNull null
            val label = if (zeroUnlimited && v == "0") "不限" else "$v$unit"
            LineChoice(v, label)
        }.distinctBy { it.value }
        return list to ""
    }

    private fun parsePrice(data: JsonElement?): OrderPrice? {
        val o = data as? JsonObject ?: return null
        val price = o.str("price") ?: return null
        return OrderPrice(
            price = price.ifBlank { "0.00" },
            description = o.str("description").orEmpty(),
            priceDifference = o.str("price_difference").orEmpty(),
        )
    }

    private fun parseDiskList(data: JsonElement?): List<DiskItem> =
        extractList(data).mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            DiskItem(
                id = o.long("id"),
                name = o.str("name").orEmpty().ifBlank { "磁盘#${o.long("id")}" },
                size = o.long("size"),
                type = o.str("type").orEmpty(),
                type2 = o.str("type2").orEmpty(),
                isFree = o.int("is_free") == 1,
                status = o.int("status"),
                createTime = o.long("create_time"),
            )
        }

    private fun parseBackupList(data: JsonElement?): List<SnapshotItem> =
        extractList(data).mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            SnapshotItem(
                id = o.long("id"),
                name = o.str("name").orEmpty(),
                createTime = o.long("create_time"),
                notes = o.str("notes").orEmpty(),
                status = o.int("status"),
            )
        }

    private fun parseTrafficList(data: JsonElement?): List<TrafficPackageItem> =
        extractList(data).mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            TrafficPackageItem(
                id = o.long("id"),
                name = o.str("name").orEmpty(),
                size = o.str("size").orEmpty(),
                used = o.str("used").orEmpty(),
                expireTime = o.long("expire_time"),
                expireWithReset = o.int("expire_with_reset") == 1,
                status = o.int("status"),
            )
        }

    private fun parseVpcList(data: JsonElement?): List<VpcItem> =
        extractList(data).mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val hostNames = (o["host"] as? JsonArray)?.mapNotNull { h ->
                (h as? JsonObject)?.str("name")?.takeIf { it.isNotBlank() }
            }.orEmpty()
            VpcItem(
                id = o.long("id"),
                name = o.str("name").orEmpty(),
                ips = o.str("ips").orEmpty(),
                hostNames = hostNames,
            )
        }

    private fun parseNatAclList(data: JsonElement?): List<NatAclItem> =
        extractList(data).mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            NatAclItem(
                id = o.long("id"),
                name = o.str("name").orEmpty(),
                ip = o.str("ip").orEmpty(),
                intPort = o.int("int_port"),
                protocol = o.int("protocol"),
            )
        }

    private fun parseNatWebList(data: JsonElement?): List<NatWebItem> =
        extractList(data).mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            NatWebItem(
                id = o.long("id"),
                domain = o.str("domain").orEmpty(),
                extPort = o.int("ext_port"),
                intPort = o.int("int_port"),
            )
        }

    private fun parseIpv6List(data: JsonElement?): List<String> =
        extractList(data).mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            o.str("ipv6").orEmpty().ifBlank { o.str("ip").orEmpty() }.takeIf { it.isNotBlank() }
        }

    private fun parseRecommendList(data: JsonElement?): List<RecommendItem> =
        extractList(data).mapNotNull { e ->
            val o = e as? JsonObject ?: return@mapNotNull null
            val id = o.long("id")
            if (id <= 0) return@mapNotNull null
            RecommendItem(
                id = id,
                name = o.str("name").orEmpty(),
                description = o.str("description").orEmpty(),
                cpu = o.str("cpu").orEmpty(),
                memory = o.str("memory").orEmpty(),
                systemDiskSize = o.str("system_disk_size").orEmpty(),
                dataDiskSize = o.str("data_disk_size").orEmpty(),
                bw = o.str("bw").orEmpty(),
                flow = o.str("flow").orEmpty(),
                peakDefence = o.str("peak_defence").orEmpty(),
                ipNum = o.str("ip_num").orEmpty(),
                current = o.str("is_current") == "1" || o.str("current") == "1",
            )
        }

    private fun parseRemote(o: JsonObject): RemoteInfo = RemoteInfo(
        rescue = o.str("rescue") == "1",
        username = o.str("username").orEmpty(),
        password = o.str("password").orEmpty(),
        port = o.str("port").orEmpty(),
        ipNum = o.str("ip_num").orEmpty(),
        panelPass = o.str("panel_pass").orEmpty(),
        vpcPrivateIp = o.str("vpc_private_ip").orEmpty(),
        systemDiskRealSize = o.str("system_disk_real_size").orEmpty(),
        simulatePhysicalMachine = o.int("simulate_physical_machine"),
    )

    private fun JsonObject.str(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.int(key: String): Int =
        (this[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0

    private fun JsonObject.long(key: String): Long =
        (this[key] as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: 0L

    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
}
