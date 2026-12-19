package com.mianyupro.client.feature.commerce

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.ui.formatTimestamp
import com.mianyupro.client.core.ui.htmlToPlain
import com.mianyupro.client.core.ui.hostStatusText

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
    val snackbar = remember { SnackbarHostState() }
    var showGatewayDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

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

            Spacer(Modifier.height(20.dp))
            if (order.status == "Unpaid") {
                Button(
                    onClick = { onPay(order.id) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("去支付") }
                Spacer(Modifier.height(8.dp))
            }
            if (order.status == "Unpaid") {
                OutlinedButton(
                    onClick = { showGatewayDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("变更支付方式") }
                Spacer(Modifier.height(8.dp))
            }
            if (order.status == "Unpaid") {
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        RadioButton(
                            selected = state.order?.gatewaySign == "credit",
                            onClick = {
                                viewModel.changeGateway("credit")
                                showGatewayDialog = false
                            },
                        )
                        Text("余额支付")
                    }
                    state.gateways.forEach { gateway ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            RadioButton(
                                selected = state.order?.gatewaySign == gateway.name,
                                onClick = {
                                    viewModel.changeGateway(gateway.name)
                                    showGatewayDialog = false
                                },
                            )
                            Text(gateway.title.ifBlank { gateway.name })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGatewayDialog = false }) { Text("关闭") }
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
private fun InfoRow(label: String, value: String) {
    Spacer(Modifier.height(4.dp))
    Row {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}