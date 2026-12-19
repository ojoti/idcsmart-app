@file:OptIn(ExperimentalMaterial3Api::class)

package com.mianyupro.client.feature.flowpacket

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.ui.formatTimestamp
import com.mianyupro.client.core.ui.hostStatusText
import java.util.Locale

@Composable
fun FlowPacketScreen(
    presetHostId: Long?,
    presetHostLabel: String?,
    startBuy: Boolean,
    onBack: () -> Unit,
    onOrderCreated: (orderId: Long, hostId: Long) -> Unit,
    viewModel: FlowPacketViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(presetHostId, presetHostLabel, startBuy) {
        viewModel.start(presetHostId, presetHostLabel, startBuy)
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.outcome) {
        state.outcome?.let {
            viewModel.consumeOutcome()
            onOrderCreated(it.orderId, it.hostId)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("流量包") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (!state.loading && !state.unavailable) {
                        TextButton(onClick = viewModel::refresh) { Text("刷新") }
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

                state.unavailable -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "流量包功能暂不可用（服务端未安装或未启用流量包插件）",
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                else -> Column(Modifier.fillMaxSize()) {
                    TabRow(selectedTabIndex = state.tab) {
                        Tab(
                            selected = state.tab == 0,
                            onClick = { viewModel.selectTab(0) },
                            text = { Text("我的流量包") },
                        )
                        Tab(
                            selected = state.tab == 1,
                            onClick = { viewModel.selectTab(1) },
                            text = { Text("购买流量包") },
                        )
                    }
                    if (state.tab == 0) {
                        MineTab(state)
                    } else {
                        BuyTab(state, viewModel)
                    }
                }
            }
        }
    }

    state.dialogPacket?.let { offer ->
        FlowPurchaseDialog(
            offer = offer,
            state = state,
            onClose = viewModel::closePurchase,
            onRefreshCaptcha = viewModel::refreshCaptcha,
            onConfirm = { capacity, captcha -> viewModel.buy(capacity, captcha) },
        )
    }
}

@Composable
private fun MineTab(state: FlowPacketUiState) {
    if (state.mineLoading && state.mine.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.mine.isEmpty()) {
            Text(
                if (state.mineLoading) "加载中..." else "暂无流量包",
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        }
        state.mine.forEach { group ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                group.productName.ifBlank { "产品 #${group.hostId}" },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (group.hostName.isNotBlank()) {
                                Text(
                                    group.hostName + (if (group.dedicateIp.isNotBlank()) " · ${group.dedicateIp}" else ""),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                        Text(
                            hostStatusText(group.hostStatus),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (group.hostStatus == "Active") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        )
                    }
                    Text(
                        "有效流量合计 ${formatGb(group.totalGb)} GB",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    group.packets.forEachIndexed { index, packet ->
                        if (index > 0) HorizontalDivider()
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    packet.packetName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    if (packet.active) "有效" else "已过期",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (packet.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                                )
                            }
                            Text(
                                "${formatGb(packet.sizeGb)} GB · " +
                                    if (packet.dueTime <= 0) "永不过期" else "到期 ${formatTimestamp(packet.dueTime)}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (packet.createTime > 0) {
                                Text(
                                    "发放时间：${formatTimestamp(packet.createTime)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuyTab(state: FlowPacketUiState, vm: FlowPacketViewModel) {
    val hostId = state.selectedHostId
    if (hostId == null) {
        HostPicker(state, vm)
        return
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "当前产品：${state.selectedHostLabel.ifBlank { "产品 #$hostId" }}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    "选择要购买流量包的产品",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            TextButton(onClick = vm::clearHost) { Text("更换产品") }
        }
        if (state.captchaRequired) {
            Text(
                "您有较多未支付的流量包订单，购买时需要输入图形验证码。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        when {
            state.packetsLoading -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.Center,
            ) { CircularProgressIndicator() }

            state.packets.isEmpty() -> Text(
                "该产品暂无可购买的流量包",
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(vertical = 24.dp),
            )

            else -> state.packets.forEach { offer ->
                OfferCard(offer = offer, buying = state.buying) { vm.openPurchase(offer) }
            }
        }
    }
}

@Composable
private fun HostPicker(state: FlowPacketUiState, vm: FlowPacketViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.hostsLoading && state.hosts.isEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalArrangement = Arrangement.Center,
            ) { CircularProgressIndicator() }
        } else if (state.hosts.isEmpty()) {
            Text(
                "暂无可购买流量包的产品",
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(vertical = 24.dp),
            )
        } else {
            Text("请选择要购买流量包的产品", style = MaterialTheme.typography.titleSmall)
            state.hosts.forEach { host ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.selectHost(host) },
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                host.productName.ifBlank { "产品 #${host.id}" },
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                hostStatusText(host.status),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (host.status == "Active") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                            )
                        }
                        if (host.name.isNotBlank()) {
                            Text(host.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                        }
                        if (host.ip.isNotBlank()) {
                            Text("IP：${host.ip}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfferCard(offer: FlowPacketOffer, buying: Boolean, onBuy: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    offer.name,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (offer.isTotalBilling) "¥${formatPrice(offer.price)}/GB" else "¥${formatPrice(offer.price)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                if (offer.isTotalBilling) {
                    "自定义容量 ${offer.minCapacity} ~ ${offer.maxCapacity} GB（按所选容量计费）"
                } else {
                    "${offer.capacity} GB"
                },
                style = MaterialTheme.typography.bodySmall,
            )
            Text("有效期：${offer.validText}", style = MaterialTheme.typography.bodySmall)
            if (offer.monthlyLimit > 0) {
                val monthText = buildString {
                    append("每月限购 ${offer.monthlyLimit} 次，本月已购 ${offer.monthlyCount} 次")
                    when {
                        offer.monthlyReached -> append("（已达上限）")
                        offer.monthlyLeft > 0 -> append("，剩余 ${offer.monthlyLeft} 次")
                    }
                }
                Text(
                    monthText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (offer.monthlyReached) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                )
            }
            if (offer.stockEnabled) {
                Text(
                    if (offer.soldOut) "库存不足" else "库存 ${offer.stock}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (offer.soldOut) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                )
            }
            if (offer.description.isNotBlank()) {
                Text(offer.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(
                    onClick = onBuy,
                    enabled = !buying && !offer.soldOut && !offer.monthlyReached,
                ) {
                    Text(
                        when {
                            offer.soldOut -> "已售罄"
                            offer.monthlyReached -> "已达限购"
                            else -> "购买"
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FlowPurchaseDialog(
    offer: FlowPacketOffer,
    state: FlowPacketUiState,
    onClose: () -> Unit,
    onRefreshCaptcha: () -> Unit,
    onConfirm: (selectedCapacity: Int?, captchaCode: String?) -> Unit,
) {
    val defaultCapacity = if (offer.minCapacity > 0) offer.minCapacity else offer.capacity
    var capacityInput by remember(offer.id) { mutableStateOf(defaultCapacity.toString()) }
    var captchaInput by remember(state.captcha?.token, offer.id) { mutableStateOf("") }

    val capacity = capacityInput.trim().toIntOrNull()
    val capacityValid = !offer.isTotalBilling ||
        (capacity != null && capacity > 0 && capacity >= offer.minCapacity && capacity <= offer.maxCapacity)
    val captchaOk = !state.captchaRequired || (captchaInput.isNotBlank() && state.captcha?.token != null)
    val totalText = when {
        !offer.isTotalBilling -> "¥${formatPrice(offer.price)}"
        capacityValid -> "¥${formatPrice(offer.price * (capacity ?: 0))}"
        else -> "--"
    }

    AlertDialog(
        onDismissRequest = { if (!state.buying) onClose() },
        title = { Text(offer.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (offer.isTotalBilling) {
                    OutlinedTextField(
                        value = capacityInput,
                        onValueChange = { input -> capacityInput = input.filter { it.isDigit() }.take(9) },
                        label = { Text("购买容量（GB）") },
                        supportingText = { Text("可选范围 ${offer.minCapacity} ~ ${offer.maxCapacity} GB") },
                        isError = capacityInput.isNotBlank() && !capacityValid,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("单价：¥${formatPrice(offer.price)}/GB", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("容量：${offer.capacity} GB")
                }
                Text("有效期：${offer.validText}", style = MaterialTheme.typography.bodySmall)
                Text(
                    "应付金额：$totalText",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (state.captchaRequired) {
                    CaptchaInput(
                        captchaBase64 = state.captcha?.base64,
                        input = captchaInput,
                        onInput = { captchaInput = it },
                        onRefresh = onRefreshCaptcha,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        if (offer.isTotalBilling) capacity else null,
                        captchaInput.trim().ifBlank { null },
                    )
                },
                enabled = !state.buying && capacityValid && captchaOk,
            ) { Text(if (state.buying) "提交中..." else "确认购买") }
        },
        dismissButton = {
            TextButton(onClick = onClose, enabled = !state.buying) { Text("取消") }
        },
    )
}

@Composable
private fun CaptchaInput(
    captchaBase64: String?,
    input: String,
    onInput: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val bitmap = remember(captchaBase64) {
        captchaBase64?.let { raw ->
            runCatching {
                val data = raw.substringAfter("base64,", raw)
                val bytes = Base64.decode(data, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("请输入图形验证码", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "图形验证码",
                    modifier = Modifier
                        .size(width = 120.dp, height = 44.dp)
                        .pointerInput(Unit) { detectTapGestures { onRefresh() } },
                )
            } else {
                TextButton(onClick = onRefresh) { Text("获取验证码") }
            }
            OutlinedTextField(
                value = input,
                onValueChange = onInput,
                label = { Text("图形码") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
        Text("看不清？点击图片刷新", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
    }
}

private fun formatPrice(value: Double): String = String.format(Locale.CHINA, "%.2f", value)

private fun formatGb(value: Double): String {
    val asLong = value.toLong()
    return if (value == asLong.toDouble()) {
        asLong.toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}
