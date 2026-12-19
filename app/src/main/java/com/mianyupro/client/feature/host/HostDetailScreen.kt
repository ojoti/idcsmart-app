package com.mianyupro.client.feature.host

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.ui.formatTimestamp
import com.mianyupro.client.core.ui.hostStatusText
import com.mianyupro.client.core.web.WebViewActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostDetailScreen(
    hostId: Long,
    module: String?,
    onBack: () -> Unit,
    onManage: (hostId: Long, productId: Long, prefix: String) -> Unit,
    onPay: (Long) -> Unit,
    onUpgrade: (hostId: Long, productId: Long) -> Unit,
    onRefund: (hostId: Long, billingCycle: String) -> Unit,
    viewModel: HostDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var showNotesDialog by remember { mutableStateOf(false) }
    var notesInput by remember { mutableStateOf("") }
    var showAutoReleaseDialog by remember { mutableStateOf(false) }
    var showCancelConvertDialog by remember { mutableStateOf(false) }
    var renewCycle by remember { mutableStateOf("") }
    var durationSelection by remember { mutableStateOf(0L) }

    val webLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {}

    LaunchedEffect(hostId, module) { viewModel.load(hostId, module) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.viewHtml) {
        state.viewHtml?.let { html ->
            viewModel.consumeView()
            webLauncher.launch(WebViewActivity.newIntent(context as Activity, viewModel.baseUrl(), html))
        }
    }
    LaunchedEffect(state.renewOptions) {
        state.renewOptions?.let { options ->
            if (options.none { it.billingCycle == renewCycle }) {
                renewCycle = options.firstOrNull()?.billingCycle.orEmpty()
            }
        }
    }
    LaunchedEffect(state.convertDurations) {
        state.convertDurations?.let { options ->
            if (options.none { it.id == durationSelection }) {
                durationSelection = options.firstOrNull()?.id ?: 0L
            }
        }
    }
    LaunchedEffect(state.pendingOrderId) {
        state.pendingOrderId?.let { orderId ->
            viewModel.consumePendingOrder()
            onPay(orderId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("产品详情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.loading) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        val host = state.host
        if (host == null) {
            Text("产品不存在", modifier = Modifier.padding(padding).padding(24.dp))
            return@Scaffold
        }
        val busy = state.loadingAction != null
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text(host.productName, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(host.name, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            hostStatusText(host.status),
                            color = hostStatusColor(host.status),
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (host.status == "Suspended" && host.suspendReason.isNotBlank()) {
                            Spacer(Modifier.height(0.dp))
                            Text("（${host.suspendReason}）", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    InfoRow("计费周期", host.billingCycleName.ifBlank { host.billingCycle })
                    InfoRow("到期时间", formatTimestamp(host.dueTime))
                    if (host.nextPaymentTime > 0) {
                        InfoRow("下次扣费时间", formatTimestamp(host.nextPaymentTime))
                    }
                    InfoRow("开通时间", formatTimestamp(host.activeTime))
                    InfoRow("续费金额", "¥${host.renewAmount}")
                    InfoRow("订购金额", "¥${host.firstPaymentAmount}")
                    if (host.autoReleaseTime > 0) {
                        InfoRow("自动释放时间", formatTimestamp(host.autoReleaseTime))
                    }
                    val ipText = state.ip?.let { ip ->
                        listOf(ip.dedicateIp, ip.assignIp).filter { it.isNotBlank() }.joinToString(", ")
                    }.orEmpty().ifBlank { state.ip?.dedicateIp.orEmpty() }
                    if (ipText.isNotBlank()) InfoRow("IP 地址", ipText)
                    state.specific?.let { s ->
                        val region = listOf(s.country, s.area, s.city).filter { it.isNotBlank() }.joinToString(" ")
                        if (region.isNotBlank()) InfoRow("地区", region)
                    }
                    InfoRow("备注", host.notes.ifBlank { "无" })
                }
            }

            val autoRenew = state.autoRenew
            if (autoRenew != null && host.billingCycle != "onetime" && host.billingCycle != "on_demand") {
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("自动续费", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "开启后产品到期时自动从余额扣费续费",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        if (state.loadingAction == "auto_renew") {
                            CircularProgressIndicator(
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(20.dp),
                                strokeWidth = 2.dp,
                            )
                        }
                        Switch(
                            checked = autoRenew,
                            onCheckedChange = { viewModel.setAutoRenew(it) },
                            enabled = !busy,
                        )
                    }
                }
            }

            if (state.promoCodes.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("优惠码", style = MaterialTheme.typography.titleSmall)
                        state.promoCodes.forEach { code ->
                            Text(code, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (host.changeBillingCycleId > 0) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("计费转换申请", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "已申请到期后转为按需计费。",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        OutlinedButton(
                            onClick = { showCancelConvertDialog = true },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(if (state.loadingAction == "cancel_to_on_demand") "取消中…" else "取消转按需")
                        }
                    }
                }
            }

            if (state.prefix != null) {
                Button(
                    onClick = { onManage(host.id, host.productId, state.prefix!!) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("管理 / 控制台") }
            }

            val cycle = host.billingCycle
            val status = host.status
            val onDemand = host.productOnDemand
            val canRenew = (status == "Active" || status == "Suspended") &&
                cycle != "onetime" && cycle != "on_demand" &&
                host.changeBillingCycleId == 0L &&
                host.renewForbidden == 0
            val canUpgrade = status == "Active" && cycle != "on_demand" && host.mode != "only_api"
            val canToRecurring = cycle == "on_demand" &&
                (status == "Active" || status == "Grace") &&
                host.autoReleaseTime == 0L &&
                host.payType == "recurring_prepayment_on_demand" &&
                (onDemand?.onDemandToDuration ?: 0) == 1
            val canToOnDemand = cycle == "recurring_prepayment" &&
                status == "Active" &&
                host.changeBillingCycleId == 0L &&
                (onDemand?.durationToOnDemand ?: 0) == 1
            val canAutoRelease = cycle == "on_demand" &&
                status == "Active" &&
                (onDemand?.clientAutoDelete ?: 0) == 1
            val canRefund = status == "Active" || status == "Pending" ||
                (cycle == "on_demand" && status == "Grace")

            if (canRenew) {
                OutlinedButton(
                    onClick = viewModel::loadRenewOptions,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (state.loadingAction == "renew") "加载中…" else "续费") }
            }
            if (canUpgrade) {
                OutlinedButton(
                    onClick = { onUpgrade(host.id, host.productId) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("升级 / 降级") }
            }
            if (canToRecurring) {
                OutlinedButton(
                    onClick = viewModel::loadOnDemandDurations,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (state.loadingAction == "to_recurring") "加载中…" else "转为包年包月") }
            }
            if (canToOnDemand) {
                OutlinedButton(
                    onClick = viewModel::loadToOnDemandPrice,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (state.loadingAction == "to_on_demand") "加载中…" else "转为按需计费") }
            }
            if (canAutoRelease) {
                OutlinedButton(
                    onClick = { showAutoReleaseDialog = true },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("自动释放设置") }
            }
            if (canRefund) {
                OutlinedButton(
                    onClick = { onRefund(host.id, cycle) },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("停用 / 退款") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = {
                        notesInput = host.notes
                        showNotesDialog = true
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                ) { Text("编辑备注") }
                OutlinedButton(
                    onClick = viewModel::requestView,
                    modifier = Modifier.weight(1f),
                    enabled = !state.saving,
                ) { Text("网页管理页") }
            }

            if (host.status == "Active" || host.status == "Suspended") {
                OutlinedButton(
                    onClick = viewModel::toggleSuspend,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.saving,
                ) { Text(if (host.status == "Suspended") "解除暂停" else "暂停产品") }
            }
        }
    }

    if (showNotesDialog) {
        AlertDialog(
            onDismissRequest = { showNotesDialog = false },
            title = { Text("编辑备注") },
            text = {
                OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it },
                    label = { Text("备注") },
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showNotesDialog = false
                    viewModel.updateNotes(notesInput)
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showNotesDialog = false }) { Text("取消") }
            },
        )
    }

    state.renewOptions?.let { options ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRenew,
            title = { Text("续费") },
            text = {
                Column(
                    Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    options.forEach { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { renewCycle = option.billingCycle }
                                .padding(vertical = 4.dp),
                        ) {
                            RadioButton(
                                selected = renewCycle == option.billingCycle,
                                onClick = null,
                            )
                            Text(
                                option.nameShow.ifBlank { option.billingCycle },
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                "¥${option.price}",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.submitRenew(renewCycle) },
                    enabled = renewCycle.isNotBlank() && state.loadingAction == null,
                ) {
                    Text(if (state.loadingAction == "renew_submit") "提交中…" else "创建续费订单")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissRenew) { Text("取消") }
            },
        )
    }

    state.convertDurations?.let { options ->
        AlertDialog(
            onDismissRequest = viewModel::dismissConvert,
            title = { Text("转为包年包月") },
            text = {
                Column(
                    Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    options.forEach { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { durationSelection = option.id }
                                .padding(vertical = 4.dp),
                        ) {
                            RadioButton(
                                selected = durationSelection == option.id,
                                onClick = null,
                            )
                            Text(
                                option.nameShow.ifBlank { option.billingCycle },
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                "¥${option.price}",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.submitOnDemandToRecurring(durationSelection) },
                    enabled = durationSelection > 0 && state.loadingAction == null,
                ) {
                    Text(if (state.loadingAction == "to_recurring_submit") "提交中…" else "创建转换订单")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissConvert) { Text("取消") }
            },
        )
    }

    state.onDemandPrice?.let { price ->
        AlertDialog(
            onDismissRequest = viewModel::dismissToOnDemandPrice,
            title = { Text("转为按需计费") },
            text = {
                Column {
                    Text("转换为按需计费后，产品将按实际使用情况计费，到期后可转为包年包月或设置自动释放。")
                    Spacer(Modifier.height(10.dp))
                    PriceRow("当前计费周期", price.billingCycleName.ifBlank { price.billingCycle })
                    PriceRow("按需单价", "¥${price.onDemandPrice}")
                    if (price.baseRenewPrice.isNotBlank()) {
                        PriceRow("基础续费金额", "¥${price.baseRenewPrice}")
                    }
                    if (price.keepTimePrice.isNotBlank()) {
                        PriceRow("保留时长价格", "¥${price.keepTimePrice}")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = viewModel::submitToOnDemand,
                    enabled = state.loadingAction == null,
                ) {
                    Text(if (state.loadingAction == "to_on_demand_submit") "提交中…" else "确认转换")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissToOnDemandPrice) { Text("取消") }
            },
        )
    }

    if (showAutoReleaseDialog) {
        val host = state.host
        AlertDialog(
            onDismissRequest = { showAutoReleaseDialog = false },
            title = { Text("自动释放设置") },
            text = {
                Column {
                    Text(
                        "开启后，产品将在指定时间自动释放删除，请谨慎操作。当前：" +
                            if (host != null && host.autoReleaseTime > 0) {
                                formatTimestamp(host.autoReleaseTime)
                            } else {
                                "未设置"
                            },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    listOf(1, 3, 7, 30).forEach { days ->
                        OutlinedButton(
                            onClick = {
                                showAutoReleaseDialog = false
                                val target = System.currentTimeMillis() / 1000 + days * 86400L
                                viewModel.setAutoRelease(target)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = state.loadingAction == null,
                        ) { Text("${days} 天后自动释放") }
                        Spacer(Modifier.height(6.dp))
                    }
                    if (host != null && host.autoReleaseTime > 0) {
                        OutlinedButton(
                            onClick = {
                                showAutoReleaseDialog = false
                                viewModel.setAutoRelease(0)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = state.loadingAction == null,
                        ) { Text("取消自动释放") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAutoReleaseDialog = false }) { Text("关闭") }
            },
        )
    }

    if (showCancelConvertDialog) {
        AlertDialog(
            onDismissRequest = { showCancelConvertDialog = false },
            title = { Text("取消转按需") },
            text = { Text("确定取消到期后转为按需计费的申请吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showCancelConvertDialog = false
                    viewModel.cancelToOnDemand()
                }) { Text("确认取消") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConvertDialog = false }) { Text("返回") }
            },
        )
    }
}

@Composable
private fun PriceRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
