@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.mianyupro.client.feature.host

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.ui.formatTimestamp

@Composable
fun HostAdvancedScreen(
    hostId: Long,
    productId: Long,
    prefix: String,
    onBack: () -> Unit,
    onOrderCreated: (Long) -> Unit,
    onOpenFlowPackets: () -> Unit,
    viewModel: HostAdvancedViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val section = state.section

    LaunchedEffect(hostId, productId, prefix) { viewModel.load(hostId, productId, prefix) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.pendingOrderId) {
        state.pendingOrderId?.let {
            viewModel.consumeOrder()
            onOrderCreated(it)
        }
    }
    BackHandler(enabled = section != null) { viewModel.closeSection() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(sectionTitle(section, state.isCloud)) },
                navigationIcon = {
                    IconButton(onClick = { if (section != null) viewModel.closeSection() else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (section != null) {
                        TextButton(
                            onClick = viewModel::refreshSection,
                            enabled = !state.busy && !state.sectionLoading,
                        ) { Text("刷新") }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                state.loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                section == null -> AdvancedHub(state, viewModel)
                state.sectionLoading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }

                else -> AdvancedSectionContent(state, viewModel, onOpenFlowPackets)
            }
        }
    }
}

private fun sectionTitle(section: AdvancedSection?, isCloud: Boolean): String = when {
    section == null -> "高级管理"
    section == AdvancedSection.CommonConfig && !isCloud -> "常用配置"
    else -> section.title
}

private fun sectionSubtitle(section: AdvancedSection, isCloud: Boolean): String = when (section) {
    AdvancedSection.Disk -> "挂载、卸载、扩容与购买数据盘"
    AdvancedSection.Snapshot -> "创建、还原、删除快照"
    AdvancedSection.Backup -> "创建、还原、删除备份"
    AdvancedSection.Quota -> "调整快照与备份数量"
    AdvancedSection.Traffic -> "查看与购买实例流量包"
    AdvancedSection.Vpc -> "创建、重命名、切换与删除 VPC"
    AdvancedSection.NatAcl -> "端口转发规则"
    AdvancedSection.NatWeb -> "域名建站映射"
    AdvancedSection.Ip -> "购买附加 IPv4、查看 IPv6"
    AdvancedSection.Defence -> "按 IP 升级防御峰值"
    AdvancedSection.CommonConfig ->
        if (isCloud) "CPU、内存、带宽、流量等配置升级" else "公网 IP、带宽、流量、防御与选配硬件"
    AdvancedSection.Recommend -> "切换推荐套餐配置"
    AdvancedSection.Remote ->
        if (isCloud) "远程登录信息与运行模式" else "远程登录信息与系统重装状态"
}

@Composable
private fun AdvancedHub(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    val cloudSections = listOf(
        AdvancedSection.Disk,
        AdvancedSection.Snapshot,
        AdvancedSection.Backup,
        AdvancedSection.Quota,
        AdvancedSection.Vpc,
        AdvancedSection.NatAcl,
        AdvancedSection.NatWeb,
        AdvancedSection.Ip,
        AdvancedSection.CommonConfig,
        AdvancedSection.Recommend,
        AdvancedSection.Defence,
        AdvancedSection.Traffic,
        AdvancedSection.Remote,
    )
    val dcimSections = listOf(
        AdvancedSection.CommonConfig,
        AdvancedSection.Defence,
        AdvancedSection.Remote,
    )
    val sections = if (state.isCloud) cloudSections else dcimSections
    val host = state.host
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        InfoCard("实例信息") {
            InfoRow("IP 地址", host.ip.ifBlank { "-" })
            if (state.isCloud) {
                InfoRow("规格", "CPU ${host.cpu.ifBlank { "-" }} 核 / 内存 ${host.memory.ifBlank { "-" }} GB")
                InfoRow(
                    "线路",
                    listOf(
                        host.lineName,
                        host.bw.takeIf { it.isNotBlank() && it != "0" }?.let { "${it}M" }.orEmpty(),
                    ).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { "-" },
                )
                InfoRow("防御峰值", host.peakDefence.ifBlank { "-" })
                InfoRow("附加 IPv4 / IPv6", "${host.ipNum} / ${host.ipv6Num}")
                InfoRow("快照 / 备份额度", "${host.snapNum} / ${host.backupNum}")
            } else {
                InfoRow("型号", host.modelName.ifBlank { "-" })
                InfoRow("处理器", host.modelCpu.ifBlank { "-" })
                InfoRow("内存", host.modelMemory.ifBlank { "-" })
                InfoRow("硬盘", host.modelDisk.ifBlank { "-" })
                InfoRow("带宽 / 防御", "${host.bw.ifBlank { "-" }}M / ${host.peakDefence.ifBlank { "-" }}G")
                InfoRow("公网 IP 数量", host.ipNum.toString())
            }
        }
        sections.forEach { section ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { vm.openSection(section) },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(sectionTitle(section, state.isCloud), style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            sectionSubtitle(section, state.isCloud),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Text(
                        "进入",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun AdvancedSectionContent(
    state: HostAdvancedUiState,
    vm: HostAdvancedViewModel,
    onOpenFlowPackets: () -> Unit,
) {
    when (state.section) {
        AdvancedSection.Disk -> DiskSection(state, vm)
        AdvancedSection.Snapshot -> BackupLikeSection(state, vm, backup = false)
        AdvancedSection.Backup -> BackupLikeSection(state, vm, backup = true)
        AdvancedSection.Quota -> QuotaSection(state, vm)
        AdvancedSection.Traffic -> TrafficSection(state, onOpenFlowPackets)
        AdvancedSection.Vpc -> VpcSection(state, vm)
        AdvancedSection.NatAcl -> NatAclSection(state, vm)
        AdvancedSection.NatWeb -> NatWebSection(state, vm)
        AdvancedSection.Ip -> IpSection(state, vm)
        AdvancedSection.Defence -> DefenceSection(state, vm)
        AdvancedSection.CommonConfig ->
            if (state.isCloud) CloudConfigSection(state, vm) else DcimConfigSection(state, vm)

        AdvancedSection.Recommend -> RecommendSection(state, vm)
        AdvancedSection.Remote -> RemoteSection(state, vm)
        null -> Unit
    }
}

// region Disk

private fun diskStatusText(status: Int): String = when (status) {
    0 -> "未挂载"
    1 -> "已挂载"
    2 -> "挂载中"
    3 -> "创建中"
    else -> "状态 $status"
}

@Composable
private fun DiskSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    var showBuy by remember { mutableStateOf(false) }
    var resizeDisk by remember { mutableStateOf<DiskItem?>(null) }
    SectionColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("磁盘列表（${state.disks.size}）", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Button(onClick = { vm.clearDiskPrice(); showBuy = true }, enabled = !state.busy) { Text("购买数据盘") }
        }
        if (state.disks.isEmpty()) {
            EmptyHint("暂无磁盘信息")
        }
        state.disks.forEach { disk ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(disk.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(
                            diskStatusText(disk.status),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    val parts = buildList {
                        add(if (disk.type2 == "system") "系统盘" else "数据盘")
                        add("${disk.size} GB")
                        if (disk.type.isNotBlank()) add(disk.type)
                        if (disk.isFree) add("免费盘")
                    }
                    Text(
                        parts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (disk.status == 0) {
                            OutlinedButton(onClick = { vm.mountDisk(disk.id) }, enabled = !state.busy) { Text("挂载") }
                        }
                        if (disk.status == 1) {
                            OutlinedButton(onClick = { vm.unmountDisk(disk.id) }, enabled = !state.busy) { Text("卸载") }
                            if (disk.type2 != "system" && !disk.isFree) {
                                OutlinedButton(
                                    onClick = { vm.clearResizePrice(); resizeDisk = disk },
                                    enabled = !state.busy,
                                ) { Text("扩容") }
                            }
                        }
                    }
                }
            }
        }
    }
    if (showBuy) {
        BuyDiskDialog(
            types = state.diskTypes,
            price = state.diskPrice,
            busy = state.busy,
            onDismiss = {
                showBuy = false
                vm.clearDiskPrice()
            },
            onPrice = { type, size -> vm.priceBuyDisk(type, size) },
            onOrder = { type, size -> vm.orderBuyDisk(type, size) },
        )
    }
    resizeDisk?.let { disk ->
        ResizeDiskDialog(
            disk = disk,
            price = state.resizePrice,
            busy = state.busy,
            onDismiss = {
                resizeDisk = null
                vm.clearResizePrice()
            },
            onPrice = { size -> vm.priceResizeDisk(disk.id, size) },
            onOrder = { size -> vm.orderResizeDisk(disk.id, size) },
        )
    }
}

@Composable
private fun BuyDiskDialog(
    types: List<DiskTypeOption>,
    price: OrderPrice?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onPrice: (String, Long) -> Unit,
    onOrder: (String, Long) -> Unit,
) {
    fun defaultSize(t: DiskTypeOption?): String = when {
        t == null -> ""
        t.radioSizes.isNotEmpty() -> t.radioSizes.first().toString()
        t.minSize > 0 -> t.minSize.toString()
        else -> ""
    }
    var type by remember(types) { mutableStateOf(types.firstOrNull()?.value ?: "") }
    var sizeText by remember(types) {
        mutableStateOf(defaultSize(types.firstOrNull { it.value == type } ?: types.firstOrNull()))
    }
    val selectedType = types.firstOrNull { it.value == type }
    val size = sizeText.toLongOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("购买数据盘") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("磁盘类型", style = MaterialTheme.typography.labelMedium)
                if (types.isNotEmpty()) {
                    ChoiceChips(types.map { it.value to it.label }, type) { selected ->
                        type = selected
                        sizeText = defaultSize(types.firstOrNull { it.value == selected })
                    }
                } else {
                    OutlinedTextField(
                        value = type,
                        onValueChange = { type = it },
                        label = { Text("磁盘类型（留空默认）") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (selectedType != null && selectedType.radioSizes.isNotEmpty()) {
                    Text("容量（GB）", style = MaterialTheme.typography.labelMedium)
                    ChoiceChips(selectedType.radioSizes.map { it.toString() to "${it}G" }, sizeText) { sizeText = it }
                } else {
                    OutlinedTextField(
                        value = sizeText,
                        onValueChange = { sizeText = it.filter(Char::isDigit) },
                        label = { Text("容量（GB）") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (selectedType != null && (selectedType.minSize > 0 || selectedType.maxSize > 0)) {
                        Text(
                            "范围 ${selectedType.minSize}~${selectedType.maxSize} GB",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                PriceCard(price)
            }
        },
        confirmButton = {
            Row {
                TextButton(
                    onClick = { if (size != null) onPrice(type, size) },
                    enabled = !busy && (size ?: 0) > 0,
                ) { Text("查询价格") }
                TextButton(
                    onClick = { if (size != null) onOrder(type, size) },
                    enabled = !busy && (size ?: 0) > 0,
                ) { Text("创建订单") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun ResizeDiskDialog(
    disk: DiskItem,
    price: OrderPrice?,
    busy: Boolean,
    onDismiss: () -> Unit,
    onPrice: (Long) -> Unit,
    onOrder: (Long) -> Unit,
) {
    var sizeText by remember(disk.id) { mutableStateOf(disk.size.toString()) }
    val size = sizeText.toLongOrNull()
    val valid = size != null && size > disk.size
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("扩容磁盘") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${disk.name}（当前 ${disk.size} GB）", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = sizeText,
                    onValueChange = { sizeText = it.filter(Char::isDigit) },
                    label = { Text("扩容后容量（GB）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (!valid) {
                    Text(
                        "新容量需大于当前容量 ${disk.size} GB",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                PriceCard(price)
            }
        },
        confirmButton = {
            Row {
                TextButton(onClick = { if (size != null) onPrice(size) }, enabled = !busy && valid) { Text("查询价格") }
                TextButton(onClick = { if (size != null) onOrder(size) }, enabled = !busy && valid) { Text("创建订单") }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

// endregion

// region Snapshot / Backup

@Composable
private fun BackupLikeSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel, backup: Boolean) {
    val items = if (backup) state.backups else state.snapshots
    val label = if (backup) "备份" else "快照"
    var showCreate by remember { mutableStateOf(false) }
    var restoreId by remember { mutableStateOf<Long?>(null) }
    var deleteId by remember { mutableStateOf<Long?>(null) }
    SectionColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${label}列表（${items.size}）", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Button(onClick = { showCreate = true }, enabled = !state.busy) { Text("新建$label") }
        }
        if (items.isEmpty()) {
            EmptyHint("暂无$label")
        }
        items.forEach { item ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(item.name.ifBlank { "#${item.id}" }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(
                            if (item.status == 1) "创建成功" else "创建中",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    Text(
                        formatTimestamp(item.createTime),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    if (item.notes.isNotBlank()) Text(item.notes, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { restoreId = item.id }, enabled = !state.busy) { Text("还原") }
                        OutlinedButton(onClick = { deleteId = item.id }, enabled = !state.busy) { Text("删除") }
                    }
                }
            }
        }
    }
    if (showCreate) {
        CreateBackupDialog(
            label = label,
            disks = state.disks,
            busy = state.busy,
            onDismiss = { showCreate = false },
            onConfirm = { name, diskId ->
                showCreate = false
                if (backup) vm.createBackup(name, diskId) else vm.createSnapshot(name, diskId)
            },
        )
    }
    restoreId?.let { id ->
        ConfirmDialog(
            title = "还原$label",
            text = "确定要将当前实例还原到该${label}吗？此操作可能导致数据丢失。",
            confirmText = "确认还原",
            onDismiss = { restoreId = null },
            onConfirm = {
                restoreId = null
                if (backup) vm.restoreBackup(id) else vm.restoreSnapshot(id)
            },
        )
    }
    deleteId?.let { id ->
        ConfirmDialog(
            title = "删除$label",
            text = "确定删除该${label}吗？删除后不可恢复。",
            confirmText = "确认删除",
            onDismiss = { deleteId = null },
            onConfirm = {
                deleteId = null
                if (backup) vm.deleteBackup(id) else vm.deleteSnapshot(id)
            },
        )
    }
}

@Composable
private fun CreateBackupDialog(
    label: String,
    disks: List<DiskItem>,
    busy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String, Long) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var diskId by remember(disks) {
        mutableStateOf(disks.firstOrNull { it.type2 == "system" }?.id ?: disks.firstOrNull()?.id ?: 0L)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建$label") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("${label}名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("选择磁盘", style = MaterialTheme.typography.labelMedium)
                if (disks.isEmpty()) {
                    Text(
                        "暂无可选磁盘，请返回刷新后重试。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                disks.forEach { disk ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { diskId = disk.id },
                    ) {
                        RadioButton(selected = diskId == disk.id, onClick = { diskId = disk.id })
                        Text(
                            "${disk.name}（${if (disk.type2 == "system") "系统盘" else "数据盘"} ${disk.size}G）",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim(), diskId) },
                enabled = !busy && name.isNotBlank() && diskId > 0,
            ) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

// endregion

// region Quota / Traffic

@Composable
private fun QuotaSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    val isSnap = state.quotaType == "snap"
    val options = if (isSnap) state.snapQuotaOptions else state.backupQuotaOptions
    val current = if (isSnap) state.host.snapNum else state.host.backupNum
    val label = if (isSnap) "快照" else "备份"
    var selectedNum by remember(state.quotaType, options) {
        mutableStateOf(
            options.firstOrNull { it.num == current }?.num
                ?: options.firstOrNull { it.num > current }?.num
                ?: options.firstOrNull()?.num,
        )
    }
    var manualNum by remember(state.quotaType, current) { mutableStateOf(current.toString()) }
    val target = if (options.isNotEmpty()) selectedNum else manualNum.toIntOrNull()
    SectionColumn {
        ChoiceChips(listOf("snap" to "快照额度", "backup" to "备份额度"), state.quotaType) { vm.setQuotaType(it) }
        Text("当前${label}数量：$current", style = MaterialTheme.typography.bodyMedium)
        if (options.isNotEmpty()) {
            Text("选择目标${label}数量", style = MaterialTheme.typography.labelMedium)
            options.forEach { opt ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedNum = opt.num },
                ) {
                    RadioButton(selected = selectedNum == opt.num, onClick = { selectedNum = opt.num })
                    Text("${opt.num} 个", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    if (opt.price.isNotBlank()) {
                        Text("¥${opt.price}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = manualNum,
                onValueChange = { manualNum = it.filter(Char::isDigit) },
                label = { Text("目标${label}数量") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { target?.let { vm.priceQuota(state.quotaType, it) } },
                enabled = !state.busy && (target ?: 0) >= 0 && target != null,
            ) { Text("查询价格") }
            Button(
                onClick = { target?.let { vm.orderQuota(state.quotaType, it) } },
                enabled = !state.busy && (target ?: 0) >= 0 && target != null,
            ) { Text("创建订单") }
        }
        PriceCard(state.quotaPrice)
    }
}

@Composable
private fun TrafficSection(state: HostAdvancedUiState, onOpenFlowPackets: () -> Unit) {
    SectionColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("流量包（${state.traffic.size}）", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Button(onClick = onOpenFlowPackets, enabled = !state.busy) { Text("购买流量包") }
        }
        if (state.traffic.isEmpty()) {
            EmptyHint("暂无流量包")
        }
        state.traffic.forEach { pkg ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(pkg.name.ifBlank { "#${pkg.id}" }, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(
                            if (pkg.status == 1) "有效" else "已失效",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (pkg.status == 1) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
                    Text("总量 ${pkg.size} GB · 已用 ${pkg.used} GB", style = MaterialTheme.typography.bodySmall)
                    val expireText = if (pkg.expireTime <= 0) {
                        "永不过期"
                    } else {
                        formatTimestamp(pkg.expireTime) + if (pkg.expireWithReset) "（随流量重置）" else ""
                    }
                    Text("到期时间：$expireText", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

// endregion

// region VPC / NAT

@Composable
private fun VpcSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<VpcItem?>(null) }
    var deleteTarget by remember { mutableStateOf<VpcItem?>(null) }
    var switchTarget by remember { mutableStateOf<VpcItem?>(null) }
    SectionColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("VPC 网络（${state.vpcs.size}）", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Button(onClick = { showCreate = true }, enabled = !state.busy) { Text("新建 VPC") }
        }
        if (state.vpcs.isEmpty()) EmptyHint("暂无 VPC 网络")
        state.vpcs.forEach { vpc ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(vpc.name.ifBlank { "#${vpc.id}" }, style = MaterialTheme.typography.titleSmall)
                    Text("网段：${vpc.ips.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
                    if (vpc.hostNames.isNotEmpty()) {
                        Text(
                            "已绑定实例：${vpc.hostNames.joinToString("、")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    OutlinedButton(
                        onClick = { switchTarget = vpc },
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("切换到此网络") }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { renameTarget = vpc },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("重命名") }
                        OutlinedButton(
                            onClick = { deleteTarget = vpc },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("删除") }
                    }
                }
            }
        }
        Text(
            "说明：切换 VPC 网络需要实例处于关机状态，处理可能需要数分钟。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
    if (showCreate) {
        CreateVpcDialog(
            busy = state.busy,
            onDismiss = { showCreate = false },
            onConfirm = { name, ips ->
                showCreate = false
                vm.createVpc(name, ips)
            },
        )
    }
    renameTarget?.let { vpc ->
        SingleInputDialog(
            title = "重命名 VPC",
            label = "VPC 名称",
            initial = vpc.name,
            onDismiss = { renameTarget = null },
            onConfirm = { name ->
                renameTarget = null
                vm.renameVpc(vpc.id, name)
            },
        )
    }
    switchTarget?.let { vpc ->
        ConfirmDialog(
            title = "切换 VPC 网络",
            text = "确定将实例切换到 VPC「${vpc.name.ifBlank { "#${vpc.id}" }}」吗？切换过程可能需要数分钟。",
            confirmText = "确认切换",
            onDismiss = { switchTarget = null },
            onConfirm = {
                switchTarget = null
                vm.switchVpc(vpc.id)
            },
        )
    }
    deleteTarget?.let { vpc ->
        ConfirmDialog(
            title = "删除 VPC 网络",
            text = "确定删除 VPC「${vpc.name.ifBlank { "#${vpc.id}" }}」吗？",
            confirmText = "确认删除",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                vm.deleteVpc(vpc.id)
            },
        )
    }
}

@Composable
private fun CreateVpcDialog(busy: Boolean, onDismiss: () -> Unit, onConfirm: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var ips by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建 VPC 网络") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ips,
                    onValueChange = { ips = it },
                    label = { Text("网段（留空由系统分配）") },
                    placeholder = { Text("如 10.0.0.0/16") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(name.trim(), ips.trim()) },
                enabled = !busy && name.isNotBlank(),
            ) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun NatAclSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    var showCreate by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<NatAclItem?>(null) }
    SectionColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("NAT 转发（${state.natAcls.size}）", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Button(onClick = { showCreate = true }, enabled = !state.busy) { Text("新建转发") }
        }
        if (state.host.natAclLimit > 0) {
            Text(
                "数量限制：${state.natAcls.size}/${state.host.natAclLimit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        if (state.natAcls.isEmpty()) EmptyHint("暂无 NAT 转发规则")
        state.natAcls.forEach { item ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.name.ifBlank { "#${item.id}" }, style = MaterialTheme.typography.titleSmall)
                    val protocolText = when (item.protocol) {
                        1 -> "TCP"
                        2 -> "UDP"
                        3 -> "TCP+UDP"
                        else -> "协议 ${item.protocol}"
                    }
                    Text(
                        "外部 ${item.ip.ifBlank { "-" }} → 内部端口 ${item.intPort} · $protocolText",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    OutlinedButton(onClick = { deleteTarget = item }, enabled = !state.busy) { Text("删除") }
                }
            }
        }
    }
    if (showCreate) {
        NatAclDialog(
            busy = state.busy,
            onDismiss = { showCreate = false },
            onConfirm = { name, intPort, protocol, extPort ->
                showCreate = false
                vm.createNatAcl(name, intPort, protocol, extPort)
            },
        )
    }
    deleteTarget?.let { item ->
        ConfirmDialog(
            title = "删除 NAT 转发",
            text = "确定删除转发规则「${item.name.ifBlank { "#${item.id}" }}」吗？",
            confirmText = "确认删除",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                vm.deleteNatAcl(item.id)
            },
        )
    }
}

@Composable
private fun NatAclDialog(busy: Boolean, onDismiss: () -> Unit, onConfirm: (String, Int, Int, Int?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var intPort by remember { mutableStateOf("") }
    var extPort by remember { mutableStateOf("") }
    var protocol by remember { mutableStateOf(1) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建 NAT 转发") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = intPort,
                    onValueChange = { intPort = it.filter(Char::isDigit) },
                    label = { Text("内部端口") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = extPort,
                    onValueChange = { extPort = it.filter(Char::isDigit) },
                    label = { Text("外部端口（留空自动分配）") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("协议", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "TCP", 2 to "UDP", 3 to "TCP+UDP").forEach { (value, label) ->
                        FilterChip(
                            selected = protocol == value,
                            onClick = { protocol = value },
                            label = { Text(label) },
                        )
                    }
                }
            }
        },
        confirmButton = {
            val port = intPort.toIntOrNull()
            TextButton(
                onClick = { if (port != null) onConfirm(name.trim(), port, protocol, extPort.toIntOrNull()) },
                enabled = !busy && name.isNotBlank() && port != null && port in 1..65535,
            ) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun NatWebSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    var showCreate by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<NatWebItem?>(null) }
    SectionColumn {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("NAT 建站（${state.natWebs.size}）", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Button(onClick = { showCreate = true }, enabled = !state.busy) { Text("新建建站") }
        }
        if (state.host.natWebLimit > 0) {
            Text(
                "数量限制：${state.natWebs.size}/${state.host.natWebLimit}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        if (state.natWebs.isEmpty()) EmptyHint("暂无 NAT 建站规则")
        state.natWebs.forEach { item ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.domain.ifBlank { "#${item.id}" }, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "外部端口 ${item.extPort} → 内部端口 ${item.intPort}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    OutlinedButton(onClick = { deleteTarget = item }, enabled = !state.busy) { Text("删除") }
                }
            }
        }
    }
    if (showCreate) {
        NatWebDialog(
            busy = state.busy,
            onDismiss = { showCreate = false },
            onConfirm = { domain, intPort ->
                showCreate = false
                vm.createNatWeb(domain, intPort)
            },
        )
    }
    deleteTarget?.let { item ->
        ConfirmDialog(
            title = "删除 NAT 建站",
            text = "确定删除建站规则「${item.domain.ifBlank { "#${item.id}" }}」吗？",
            confirmText = "确认删除",
            onDismiss = { deleteTarget = null },
            onConfirm = {
                deleteTarget = null
                vm.deleteNatWeb(item.id)
            },
        )
    }
}

@Composable
private fun NatWebDialog(busy: Boolean, onDismiss: () -> Unit, onConfirm: (String, Int) -> Unit) {
    var domain by remember { mutableStateOf("") }
    var intPort by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("新建 NAT 建站") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = domain,
                    onValueChange = { domain = it },
                    label = { Text("域名") },
                    placeholder = { Text("如 example.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = intPort,
                    onValueChange = { intPort = it.filter(Char::isDigit) },
                    label = { Text("内部端口") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            val port = intPort.toIntOrNull()
            TextButton(
                onClick = { if (port != null) onConfirm(domain.trim(), port) },
                enabled = !busy && domain.isNotBlank() && port != null && port in 1..65535,
            ) { Text("创建") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

// endregion

// region IP / Defence

@Composable
private fun IpSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    val current = state.host.ipNum
    var ipNumText by remember(state.hostId) { mutableStateOf(current.toString()) }
    val target = ipNumText.toIntOrNull()
    val changed = target != null && target != current
    SectionColumn {
        Text("附加 IPv4", style = MaterialTheme.typography.titleSmall)
        Text(
            "当前附加 IPv4 数量：$current（填写调整后的目标总数，0 表示不保留附加 IPv4）",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        OutlinedTextField(
            value = ipNumText,
            onValueChange = { ipNumText = it.filter(Char::isDigit) },
            label = { Text("附加 IPv4 数量") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { target?.let { vm.priceIpNum(it) } },
                enabled = !state.busy && changed,
            ) { Text("查询价格") }
            Button(
                onClick = { target?.let { vm.orderIpNum(it) } },
                enabled = !state.busy && changed,
            ) { Text("创建订单") }
        }
        PriceCard(state.ipPrice)

        Spacer(Modifier.height(4.dp))
        Text("IPv6 地址（${state.ipv6.size}）", style = MaterialTheme.typography.titleSmall)
        if (state.ipv6.isEmpty()) {
            EmptyHint("暂无 IPv6 地址")
        }
        state.ipv6.forEach { addr ->
            Card(Modifier.fillMaxWidth()) {
                Text(addr, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun DefenceSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    val candidates = vm.defenceIpCandidates()
    var selectedPeak by remember(state.defenceIp, state.defenceOptions) { mutableStateOf<String?>(null) }
    SectionColumn {
        Text("选择 IP", style = MaterialTheme.typography.titleSmall)
        if (candidates.isEmpty()) {
            EmptyHint("暂无可用于升级防御的 IP 地址")
        } else {
            ChoiceChips(candidates.map { it to it }, state.defenceIp) { vm.selectDefenceIp(it) }
        }
        if (state.defenceIp.isNotBlank()) {
            Text(
                "当前防御峰值：${state.defenceCurrent.ifBlank { "未知" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        if (state.defenceOptions.isNotEmpty()) {
            Text("升级到防御峰值", style = MaterialTheme.typography.titleSmall)
            state.defenceOptions.forEach { opt ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedPeak = opt.value },
                ) {
                    RadioButton(selected = selectedPeak == opt.value, onClick = { selectedPeak = opt.value })
                    Text(opt.desc, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else if (state.defenceIp.isNotBlank()) {
            EmptyHint("该 IP 暂无可选防御配置")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { selectedPeak?.let { vm.priceDefence(it) } },
                enabled = !state.busy && selectedPeak != null,
            ) { Text("查询价格") }
            Button(
                onClick = { selectedPeak?.let { vm.orderDefence(it) } },
                enabled = !state.busy && selectedPeak != null,
            ) { Text("创建订单") }
        }
        PriceCard(state.defencePrice)
    }
}

// endregion

// region Common config

@Composable
private fun CloudConfigSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    val host = state.host
    val lc = state.lineConfig
    val bwOptions = lc?.bwOptions.orEmpty()
    val flowOptions = lc?.flowOptions.orEmpty()
    val defenceOptions = lc?.defenceOptions.orEmpty()
    var cpu by remember(state.hostId) { mutableStateOf(host.cpu) }
    var memory by remember(state.hostId) { mutableStateOf(host.memory) }
    var bw by remember(state.hostId) {
        mutableStateOf(
            if (bwOptions.isNotEmpty()) {
                bwOptions.firstOrNull { it.value == host.bw }?.value ?: ""
            } else {
                host.bw.takeIf { it.isNotBlank() && it.all(Char::isDigit) }.orEmpty()
            },
        )
    }
    var flow by remember(state.hostId) { mutableStateOf("") }
    var peak by remember(state.hostId) {
        mutableStateOf(defenceOptions.firstOrNull { it.value == host.peakDefence }?.value ?: "")
    }
    val cpuValue = cpu.toIntOrNull()
    val memoryValue = memory.toIntOrNull()
    val valid = cpuValue != null && cpuValue > 0 && memoryValue != null && memoryValue > 0
    SectionColumn {
        InfoCard("当前配置") {
            InfoRow("CPU / 内存", "${host.cpu.ifBlank { "-" }} 核 / ${host.memory.ifBlank { "-" }} GB")
            InfoRow(
                "线路 / 计费",
                listOf(host.lineName, lc?.billType?.takeIf { it.isNotBlank() } ?: host.billType)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { "-" },
            )
            InfoRow("带宽 / 流量", "${host.bw.ifBlank { "-" }} / ${host.peakDefence.ifBlank { "-" }} 防御")
        }
        Text("CPU 与内存", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = cpu,
                onValueChange = { cpu = it.filter(Char::isDigit) },
                label = { Text("CPU（核）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = memory,
                onValueChange = { memory = it.filter(Char::isDigit) },
                label = { Text("内存（GB）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        if (bwOptions.isNotEmpty()) {
            Text("带宽", style = MaterialTheme.typography.titleSmall)
            ChoiceChips(listOf("" to "不修改") + bwOptions.map { it.value to it.label }, bw) { bw = it }
        } else if (lc != null) {
            Text("带宽", style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = bw,
                onValueChange = { bw = it.filter(Char::isDigit) },
                label = { Text("带宽（M，留空不修改）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            if (lc.bwHint.isNotBlank()) {
                Text(lc.bwHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
        if (flowOptions.isNotEmpty()) {
            Text("流量", style = MaterialTheme.typography.titleSmall)
            ChoiceChips(listOf("" to "不修改") + flowOptions.map { it.value to it.label }, flow) { flow = it }
        }
        if (defenceOptions.isNotEmpty()) {
            Text("防御峰值", style = MaterialTheme.typography.titleSmall)
            ChoiceChips(listOf("" to "不修改") + defenceOptions.map { it.value to it.label }, peak) { peak = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { vm.priceCloudConfig(cpu, memory, bw.ifBlank { null }, flow.ifBlank { null }, peak.ifBlank { null }) },
                enabled = !state.busy && valid,
            ) { Text("查询价格") }
            Button(
                onClick = { vm.orderCloudConfig(cpu, memory, bw.ifBlank { null }, flow.ifBlank { null }, peak.ifBlank { null }) },
                enabled = !state.busy && valid,
            ) { Text("创建订单") }
        }
        PriceCard(state.configPrice)
        Text(
            "说明：未改动的配置项按原值提交不产生差价；创建订单后跳转支付。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

private fun hardwareCounts(options: List<OptionalOption>, current: Map<Long, Int>): Map<Long, Int> =
    options.associate { it.id to (current[it.id] ?: 0) }

private fun adjustCount(map: Map<Long, Int>, id: Long, delta: Int): Map<Long, Int> =
    map + (id to ((map[id] ?: 0) + delta).coerceAtLeast(0))

@Composable
private fun DcimConfigSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    val host = state.host
    val lc = state.lineConfig
    val bwOptions = lc?.bwOptions.orEmpty()
    val flowOptions = lc?.flowOptions.orEmpty()
    val defenceOptions = lc?.defenceOptions.orEmpty()
    var ipNum by remember(state.hostId) { mutableStateOf(host.ipNum.toString()) }
    var bw by remember(state.hostId) {
        mutableStateOf(
            if (bwOptions.isNotEmpty()) {
                bwOptions.firstOrNull { it.value == host.bw }?.value ?: ""
            } else {
                host.bw.takeIf { it.isNotBlank() && it.all(Char::isDigit) }.orEmpty()
            },
        )
    }
    var flow by remember(state.hostId) { mutableStateOf("") }
    var peak by remember(state.hostId) {
        mutableStateOf(
            if (defenceOptions.isNotEmpty()) {
                defenceOptions.firstOrNull { it.value == host.peakDefence }?.value ?: ""
            } else {
                host.peakDefence.takeIf { it.isNotBlank() && it.all(Char::isDigit) }.orEmpty()
            },
        )
    }
    var memCounts by remember(state.hostId) { mutableStateOf(hardwareCounts(host.optionalMemory, host.currentMemory)) }
    var diskCounts by remember(state.hostId) { mutableStateOf(hardwareCounts(host.optionalDisk, host.currentDisk)) }
    var gpuCounts by remember(state.hostId) { mutableStateOf(hardwareCounts(host.optionalGpu, host.currentGpu)) }
    val hasFlexible = host.optionalMemory.isNotEmpty() || host.optionalDisk.isNotEmpty() || host.optionalGpu.isNotEmpty()
    val ipNumValue = ipNum.toIntOrNull()
    val valid = (ipNumValue != null && ipNumValue > 0) ||
        bw.isNotBlank() || flow.isNotBlank() || peak.isNotBlank()
    val submitIp = ipNum.takeIf { it.isNotBlank() }
    val submitBw = bw.takeIf { it.isNotBlank() }
    val submitFlow = flow.takeIf { it.isNotBlank() }
    val submitPeak = peak.takeIf { it.isNotBlank() }

    fun price() {
        vm.priceDcimConfig(submitIp, submitBw, submitFlow, submitPeak, memCounts, diskCounts, gpuCounts)
    }

    fun order() {
        vm.orderDcimConfig(submitIp, submitBw, submitFlow, submitPeak, memCounts, diskCounts, gpuCounts)
    }

    SectionColumn {
        InfoCard("当前配置") {
            InfoRow("型号", host.modelName.ifBlank { "-" })
            InfoRow("处理器 / 内存", "${host.modelCpu.ifBlank { "-" }} / ${host.modelMemory.ifBlank { "-" }}")
            InfoRow("硬盘 / 显卡", "${host.modelDisk.ifBlank { "-" }} / ${host.modelGpu.ifBlank { "-" }}")
            InfoRow("公网 IP / 带宽", "${host.ipNum} / ${host.bw.ifBlank { "-" }}")
            InfoRow(
                "线路 / 计费",
                listOf(host.lineName, lc?.billType?.takeIf { it.isNotBlank() } ?: host.billType)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { "-" },
            )
        }
        Text("网络配置", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = ipNum,
            onValueChange = { ipNum = it.filter(Char::isDigit) },
            label = { Text("公网 IP 数量") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        if (bwOptions.isNotEmpty()) {
            Text("带宽", style = MaterialTheme.typography.labelMedium)
            ChoiceChips(listOf("" to "不修改") + bwOptions.map { it.value to it.label }, bw) { bw = it }
        } else {
            OutlinedTextField(
                value = bw,
                onValueChange = { bw = it.filter(Char::isDigit) },
                label = { Text("带宽（M，留空不修改）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
            if (lc?.bwHint?.isNotBlank() == true) {
                Text(lc.bwHint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
        }
        if (flowOptions.isNotEmpty()) {
            Text("流量", style = MaterialTheme.typography.labelMedium)
            ChoiceChips(listOf("" to "不修改") + flowOptions.map { it.value to it.label }, flow) { flow = it }
        }
        if (defenceOptions.isNotEmpty()) {
            Text("防御峰值", style = MaterialTheme.typography.labelMedium)
            ChoiceChips(listOf("" to "不修改") + defenceOptions.map { it.value to it.label }, peak) { peak = it }
        } else {
            OutlinedTextField(
                value = peak,
                onValueChange = { peak = it.filter(Char::isDigit) },
                label = { Text("防御峰值（G，留空不修改）") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (hasFlexible) {
            if (host.optionalMemory.isNotEmpty()) {
                HardwareGroup(
                    title = "内存",
                    options = host.optionalMemory,
                    counts = memCounts,
                    maxNum = host.maxMemoryNum,
                    minOf = { 0 },
                    onChange = { id, delta -> memCounts = adjustCount(memCounts, id, delta) },
                )
            }
            if (host.optionalDisk.isNotEmpty()) {
                HardwareGroup(
                    title = "硬盘",
                    options = host.optionalDisk,
                    counts = diskCounts,
                    maxNum = host.maxDiskNum,
                    minOf = { id -> host.currentDisk[id] ?: 0 },
                    onChange = { id, delta -> diskCounts = adjustCount(diskCounts, id, delta) },
                )
            }
            if (host.optionalGpu.isNotEmpty()) {
                HardwareGroup(
                    title = "显卡",
                    options = host.optionalGpu,
                    counts = gpuCounts,
                    maxNum = host.maxGpuNum,
                    minOf = { 0 },
                    onChange = { id, delta -> gpuCounts = adjustCount(gpuCounts, id, delta) },
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = ::price, enabled = !state.busy && valid) { Text("查询价格") }
            Button(onClick = ::order, enabled = !state.busy && valid) { Text("创建订单") }
        }
        PriceCard(state.configPrice)
        Text(
            "说明：公网 IP 数量为调整后的总数；选配硬盘仅支持增加。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
private fun HardwareGroup(
    title: String,
    options: List<OptionalOption>,
    counts: Map<Long, Int>,
    maxNum: Int,
    minOf: (Long) -> Int,
    onChange: (Long, Int) -> Unit,
) {
    val total = counts.values.sum()
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                if (maxNum > 0) "$title（已选 $total / 最多 $maxNum）" else "$title（已选 $total）",
                style = MaterialTheme.typography.labelMedium,
            )
            options.forEach { opt ->
                val count = counts[opt.id] ?: 0
                val min = minOf(opt.id)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(opt.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    OutlinedButton(
                        onClick = { onChange(opt.id, -1) },
                        enabled = count > min,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) { Text("-") }
                    Text(
                        count.toString(),
                        modifier = Modifier.padding(horizontal = 12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedButton(
                        onClick = { onChange(opt.id, 1) },
                        enabled = maxNum <= 0 || total < maxNum,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    ) { Text("+") }
                }
            }
        }
    }
}

// endregion

// region Recommend / Remote

@Composable
private fun RecommendSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    var selectedId by remember { mutableStateOf<Long?>(null) }
    SectionColumn {
        if (state.recommend.isEmpty()) {
            EmptyHint("暂无可升级的推荐套餐")
        }
        state.recommend.forEach { item ->
            val selected = selectedId == item.id
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = !state.busy) { selectedId = item.id },
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selected, onClick = { selectedId = item.id })
                        Text(item.name.ifBlank { "套餐#${item.id}" }, style = MaterialTheme.typography.titleSmall)
                    }
                    if (item.description.isNotBlank()) {
                        Text(
                            item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Text(
                        listOfNotNull(
                            item.cpu.takeIf { it.isNotBlank() }?.let { "CPU $it 核" },
                            item.memory.takeIf { it.isNotBlank() }?.let { "内存 $it GB" },
                            item.systemDiskSize.takeIf { it.isNotBlank() && it != "0" }?.let { "系统盘 $it GB" },
                            item.dataDiskSize.takeIf { it.isNotBlank() && it != "0" }?.let { "数据盘 $it GB" },
                            item.bw.takeIf { it.isNotBlank() && it != "0" }?.let { "带宽 $it M" },
                            item.flow.takeIf { it.isNotBlank() && it != "0" }?.let { "流量 $it G" },
                            item.peakDefence.takeIf { it.isNotBlank() }?.let { "防御 $it G" },
                            item.ipNum.takeIf { it.isNotBlank() && it != "0" }?.let { "IP $it 个" },
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (selected) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { vm.selectRecommend(item.id) },
                                enabled = !state.busy,
                            ) { Text("查询价格") }
                            Button(
                                onClick = { vm.orderRecommend(item.id) },
                                enabled = !state.busy,
                            ) { Text("创建订单") }
                        }
                        PriceCard(state.recommendPrice)
                    }
                }
            }
        }
        if (state.recommend.isNotEmpty()) {
            Text(
                "说明：切换到目标套餐将按剩余时长计算差价。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun RemoteSection(state: HostAdvancedUiState, vm: HostAdvancedViewModel) {
    val remote = state.remote
    SectionColumn {
        if (remote == null) {
            EmptyHint("暂无远程连接信息")
        } else {
            if (remote.rescue) {
                Card(Modifier.fillMaxWidth()) {
                    Text(
                        "实例当前处于救援模式",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            InfoCard("连接信息") {
                InfoRow("用户名", remote.username.ifBlank { "-" })
                InfoRow("密码", remote.password.ifBlank { "-" })
                InfoRow("端口", remote.port.ifBlank { "-" })
                if (remote.ipNum.isNotBlank()) InfoRow("IP 数量", remote.ipNum)
                if (remote.vpcPrivateIp.isNotBlank()) InfoRow("VPC 内网 IP", remote.vpcPrivateIp)
                if (remote.panelPass.isNotBlank()) InfoRow("面板密码", remote.panelPass)
                if (remote.systemDiskRealSize.isNotBlank()) InfoRow("系统盘实际大小", "${remote.systemDiskRealSize}GB")
            }
            if (state.isCloud && state.host.simulatePhysicalMachineEnable) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("运行模式", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (remote.simulatePhysicalMachine == 1) "当前：模拟物理机运行" else "当前：普通云主机运行",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        OutlinedButton(
                            onClick = { vm.toggleSimulatePhysical(remote.simulatePhysicalMachine != 1) },
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (remote.simulatePhysicalMachine == 1) "关闭模拟物理机运行" else "开启模拟物理机运行")
                        }
                    }
                }
            }
            if (!state.isCloud) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("系统重装状态", style = MaterialTheme.typography.titleSmall)
                        if (state.reinstallStatus.isNotBlank()) {
                            Text(
                                state.reinstallStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        OutlinedButton(
                            onClick = vm::queryReinstallStatus,
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("查询重装状态") }
                    }
                }
            }
        }
    }
}

// endregion

// region Shared UI helpers

@Composable
private fun SectionColumn(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

@Composable
private fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.width(112.dp),
        )
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun EmptyHint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
}

@Composable
private fun PriceCard(price: OrderPrice?) {
    if (price == null) return
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("应付金额：", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                Text("¥${price.price}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (price.priceDifference.isNotBlank() && price.priceDifference != price.price) {
                Text("差价：¥${price.priceDifference}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            if (price.description.isNotBlank()) {
                Text(price.description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String = "确认",
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(confirmText) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun SingleInputDialog(
    title: String,
    label: String,
    initial: String = "",
    confirmText: String = "确定",
    keyboardType: KeyboardType = KeyboardType.Text,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(value.trim()) }, enabled = value.isNotBlank()) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun ChoiceChips(
    options: List<Pair<String, String>>,
    selected: String?,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label) },
            )
        }
    }
}

// endregion
