package com.mianyupro.client.feature.commerce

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.ui.formatTimestamp
import com.mianyupro.client.core.ui.gateway.GatewayIcon
import com.mianyupro.client.core.ui.gateway.GatewayIconResolver
import com.mianyupro.client.core.ui.gateway.GatewayKind
import com.mianyupro.client.core.ui.hostStatusText
import com.mianyupro.client.core.ui.htmlToPlain
import com.mianyupro.client.core.web.WebViewActivity

private val voucherStatuses = setOf("WaitUpload", "WaitReview", "ReviewFail")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    orderId: Long,
    onBack: () -> Unit,
    onPay: (Long) -> Unit,
    onDeleted: () -> Unit,
    viewModel: OrderDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var showGatewayDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showBankDialog by remember { mutableStateOf(false) }

    val voucherPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { viewModel.addVoucher(it) } }
    val webLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {}

    LaunchedEffect(orderId) { viewModel.load(orderId) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.deleted) {
        if (state.deleted) onDeleted()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("订单详情") },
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
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        val order = state.order
        if (order == null) {
            Column(Modifier.padding(padding).padding(24.dp)) {
                Text(state.message ?: "订单不存在")
            }
            return@Scaffold
        }
        val existingVouchers = order.vouchers()
        val typeText = orderTypeText(order.type)

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row {
                        Text("状态", modifier = Modifier.weight(1f))
                        Text(orderStatusText(order.status))
                    }
                    InfoRow("订单号", "#${order.id}")
                    if (typeText.isNotBlank()) InfoRow("订单类型", typeText)
                    InfoRow("下单时间", formatTimestamp(order.createTime))
                    if (order.payTime > 0) InfoRow("支付时间", formatTimestamp(order.payTime))
                    InfoRow("订单金额", "¥${order.amount}")
                    InfoRow("未付金额", "¥${order.amountUnpaid}")
                    if (order.credit.isNotBlank() && order.credit != "0.00") {
                        InfoRow("使用余额", "¥${order.credit}")
                    }
                    if (order.gateway.isNotBlank()) InfoRow("支付方式", order.gateway)
                    if (order.reviewFailReason.isNotBlank()) {
                        InfoRow("审核失败原因", order.reviewFailReason)
                    }
                }
            }

            if (order.items.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text("商品明细", style = MaterialTheme.typography.titleSmall)
                        order.items.forEach { item ->
                            Spacer(Modifier.height(8.dp))
                            Text(item.productName, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                htmlToPlain(item.description),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Row {
                                Text(
                                    "¥${item.amount}",
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (item.hostStatus.isNotBlank()) {
                                    Text(
                                        hostStatusText(item.hostStatus),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.transactions.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text("交易记录", style = MaterialTheme.typography.titleSmall)
                        state.transactions.forEach { tx ->
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    val title = tx.description.ifBlank {
                                        tx.productName.ifBlank { "订单交易" }
                                    }
                                    Text(
                                        title,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    if (tx.hostName.isNotBlank() || tx.productName.isNotBlank()) {
                                        val sub = listOf(tx.productName, tx.hostName)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · ")
                                        Text(
                                            sub,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                    Text(
                                        formatTimestamp(tx.createTime),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                Text(
                                    "¥${tx.amount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }

            if (order.status in voucherStatuses || existingVouchers.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Text("支付凭证", style = MaterialTheme.typography.titleSmall)
                        if (order.status in voucherStatuses && existingVouchers.isEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (order.status == "ReviewFail") {
                                    "审核未通过，请重新上传支付凭证。"
                                } else {
                                    "请上传线下转账凭证（支持 jpg / png / pdf）。"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        existingVouchers.forEach { item ->
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = item.url.isNotBlank()) {
                                        webLauncher.launch(
                                            WebViewActivity.newIntent(context as Activity, item.url),
                                        )
                                    },
                            ) {
                                Icon(
                                    Icons.Filled.AttachFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    item.name.ifBlank { "查看凭证" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                        state.pendingVouchers.forEach { pending ->
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.AttachFile,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "待提交：${pending.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(onClick = { viewModel.removePendingVoucher(pending.saveName) }) {
                                    Text("移除")
                                }
                            }
                        }
                        if (order.status in voucherStatuses) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        voucherPicker.launch(arrayOf("image/*", "application/pdf"))
                                    },
                                    enabled = !state.uploading && !state.submittingVoucher,
                                ) {
                                    Text(if (state.uploading) "上传中…" else "添加凭证")
                                }
                                Button(
                                    onClick = viewModel::submitVouchers,
                                    enabled = !state.uploading && !state.submittingVoucher &&
                                        (state.pendingVouchers.isNotEmpty() || existingVouchers.isNotEmpty()),
                                ) {
                                    Text(if (state.submittingVoucher) "提交中…" else "提交凭证")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            val hasBankGateway = state.gateways.any { it.name == "UserCustom" }
            val canChangeGateway = order.status == "Unpaid" ||
                (order.gatewaySign == "UserCustom" && order.status in voucherStatuses)
            if (order.status == "Unpaid") {
                Button(
                    onClick = { onPay(order.id) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("去支付") }
                Spacer(Modifier.height(8.dp))
                if (hasBankGateway) {
                    OutlinedButton(
                        onClick = { showBankDialog = true },
                        enabled = !state.submittingApplication,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (state.submittingApplication) "提交中…" else "银行转账 / 线下支付")
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }
            if (canChangeGateway) {
                OutlinedButton(
                    onClick = { showGatewayDialog = true },
                    enabled = !state.changingGateway,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("变更支付方式") }
                Spacer(Modifier.height(8.dp))
            }
            if (canDeleteOrder(order)) {
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("删除订单") }
            }
        }
    }

    if (showGatewayDialog) {
        AlertDialog(
            onDismissRequest = { showGatewayDialog = false },
            title = { Text("变更支付方式") },
            text = {
                Column {
                    GatewayOptionRow(
                        kind = GatewayKind.BALANCE,
                        title = "余额支付",
                        selected = state.order?.gatewaySign == "credit",
                        onClick = {
                            viewModel.changeGateway("credit")
                            showGatewayDialog = false
                        },
                    )
                    state.gateways.forEach { gateway ->
                        GatewayOptionRow(
                            kind = GatewayIconResolver.resolve(gateway.name, gateway.title),
                            title = gateway.title.ifBlank { gateway.name },
                            selected = state.order?.gatewaySign == gateway.name,
                            onClick = {
                                viewModel.changeGateway(gateway.name)
                                showGatewayDialog = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGatewayDialog = false }) { Text("关闭") }
            },
        )
    }

    if (showBankDialog) {
        AlertDialog(
            onDismissRequest = { showBankDialog = false },
            title = { Text("银行转账 / 线下支付") },
            text = { Text("将订单支付方式变更为线下支付，提交后请上传转账凭证等待审核。是否继续？") },
            confirmButton = {
                TextButton(onClick = {
                    showBankDialog = false
                    viewModel.submitApplication()
                }) { Text("确认提交") }
            },
            dismissButton = {
                TextButton(onClick = { showBankDialog = false }) { Text("取消") }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除订单") },
            text = { Text("确定删除该订单吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.delete()
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun GatewayOptionRow(
    kind: GatewayKind,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(4.dp))
        GatewayIcon(kind)
        Spacer(Modifier.width(8.dp))
        Text(title)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Spacer(Modifier.height(4.dp))
    Row {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
