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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.ui.gateway.GatewayIcon
import com.mianyupro.client.core.ui.gateway.GatewayIconResolver
import com.mianyupro.client.core.ui.gateway.GatewayKind
import com.mianyupro.client.core.web.WebViewActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PayScreen(
    orderId: Long,
    onBack: () -> Unit,
    onPaid: () -> Unit,
    successMessage: String = "订单已支付，产品将自动开通。",
    viewModel: PayViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    val webLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK || result.resultCode == Activity.RESULT_CANCELED) {
            viewModel.pollUntilPaid()
        }
    }

    LaunchedEffect(orderId) { viewModel.load(orderId) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.html) {
        state.html?.let { html ->
            viewModel.consumeHtml()
            webLauncher.launch(WebViewActivity.newIntent(context as Activity, viewModel.baseUrl(), html))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("订单支付") },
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
                Text(state.message ?: "订单不可用")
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
                    Text("订单号：${order.id}", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("应付金额", style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.weight(1f))
                        Text(
                            "¥${order.amountUnpaid.ifBlank { order.amount }}",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (order.status != "Unpaid") {
                        Spacer(Modifier.height(6.dp))
                        Text("当前状态：${orderStatusText(order.status)}")
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("支付方式", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            if (order.type != "recharge") {
                GatewayRow(
                    kind = GatewayKind.BALANCE,
                    title = "余额支付",
                    selected = state.selectedGateway == "credit",
                    onClick = { viewModel.selectGateway("credit") },
                )
            }
            state.gateways.forEach { gateway ->
                GatewayRow(
                    kind = GatewayIconResolver.resolve(gateway.name, gateway.title),
                    title = gateway.title.ifBlank { gateway.name },
                    selected = state.selectedGateway == gateway.name,
                    onClick = { viewModel.selectGateway(gateway.name) },
                )
            }

            Spacer(Modifier.height(20.dp))
            Button(
                onClick = viewModel::pay,
                enabled = !state.paying && !state.polling && order.status == "Unpaid" &&
                    state.selectedGateway.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.paying || state.polling) {
                    CircularProgressIndicator(Modifier.height(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (order.status == "Unpaid") "确认支付" else "订单已处理")
                }
            }
        }
    }

    if (state.paid) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("支付成功") },
            text = { Text(successMessage) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearMessage()
                    viewModel.consumePaid()
                    onPaid()
                }) { Text("完成") }
            },
        )
    }
}

@Composable
private fun GatewayRow(
    kind: GatewayKind,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GatewayIcon(kind)
        Spacer(Modifier.padding(horizontal = 8.dp))
        Text(title, modifier = Modifier.weight(1f))
        RadioButton(selected = selected, onClick = onClick)
    }
}

fun orderStatusText(status: String): String = when (status) {
    "Unpaid" -> "未付款"
    "Paid" -> "已付款"
    "WaitUpload" -> "待上传凭证"
    "WaitReview" -> "待审核"
    "ReviewFail" -> "审核失败"
    "Cancelled", "Cancel" -> "已取消"
    "Refunded" -> "已退款"
    else -> status
}