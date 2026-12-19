package com.mianyupro.client.feature.commerce

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.ui.formatTimestamp

fun orderTypeText(type: String): String = when (type) {
    "new" -> "新购"
    "renew" -> "续费"
    "upgrade" -> "升降级"
    "change_billing_cycle" -> "计费周期变更"
    "on_demand" -> "按需计费"
    "combine" -> "合并订单"
    "recharge" -> "充值"
    "artificial" -> "人工订单"
    else -> ""
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersScreen(
    onOpen: (Long) -> Unit,
    onPay: (Long) -> Unit,
    viewModel: OrdersViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val orders = viewModel.filteredOrders()
    val snackbar = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showCombineDialog by remember { mutableStateOf(false) }

    val selectedOrders = state.orders.filter { it.id in state.selected }
    val canDelete = selectedOrders.isNotEmpty() && selectedOrders.all(::canDeleteOrder)
    val canCombine = selectedOrders.isNotEmpty() && selectedOrders.all(::canCombineOrder)

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (state.selecting) "已选择 ${state.selected.size} 项" else "订单")
                },
                navigationIcon = {
                    if (state.selecting) {
                        IconButton(onClick = viewModel::exitSelection) {
                            Icon(Icons.Filled.Close, contentDescription = "取消选择")
                        }
                    }
                },
                actions = {
                    if (orders.isNotEmpty() || state.selecting) {
                        TextButton(onClick = viewModel::toggleSelecting) {
                            Text(if (state.selecting) "完成" else "批量")
                        }
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
        bottomBar = {
            if (state.selecting) {
                Surface(tonalElevation = 3.dp, shadowElevation = 3.dp) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = { showCombineDialog = true },
                            enabled = canCombine && !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("合并按需支付") }
                        Button(
                            onClick = { showDeleteDialog = true },
                            enabled = canDelete && !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("删除") }
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            TabRow(selectedTabIndex = state.tab.ordinal) {
                OrderTab.entries.forEach { tab ->
                    Tab(
                        selected = state.tab == tab,
                        onClick = { viewModel.selectTab(tab) },
                        text = {
                            Text(
                                when (tab) {
                                    OrderTab.ALL -> "全部"
                                    OrderTab.UNPAID -> "未支付"
                                    OrderTab.PAID -> "已支付"
                                },
                            )
                        },
                    )
                }
            }
            if (state.loading && orders.isEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalArrangement = Arrangement.Center,
                ) { CircularProgressIndicator() }
                return@Column
            }
            if (orders.isEmpty()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    horizontalArrangement = Arrangement.Center,
                ) { Text("暂无订单") }
                return@Column
            }
            LazyColumn(Modifier.fillMaxSize()) {
                items(orders, key = { it.id }) { order ->
                    val isSelected = order.id in state.selected
                    Card(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .clickable {
                                if (state.selecting) viewModel.toggleSelected(order.id) else onOpen(order.id)
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (state.selecting) {
                                Checkbox(checked = isSelected, onCheckedChange = null)
                                Spacer(Modifier.padding(horizontal = 4.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "订单 #${order.id}",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    val typeText = orderTypeText(order.type)
                                    if (typeText.isNotBlank()) {
                                        Spacer(Modifier.padding(horizontal = 3.dp))
                                        Text(
                                            typeText,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                    Spacer(Modifier.weight(1f))
                                    Text(
                                        orderStatusText(order.status),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (order.status == "Unpaid") {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                val names = order.productNames.ifEmpty {
                                    order.items.map { it.productName }
                                }
                                if (names.isNotEmpty()) {
                                    Text(
                                        names.joinToString("、"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        formatTimestamp(order.createTime),
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        "¥${order.amount}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
                if (state.orders.size < state.total) {
                    item {
                        TextButton(
                            onClick = viewModel::loadMore,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("加载更多") }
                    }
                }
            }
        }
    }

    if (showCombineDialog) {
        AlertDialog(
            onDismissRequest = { showCombineDialog = false },
            title = { Text("合并按需支付") },
            text = {
                Text("将选中的 ${state.selected.size} 个按需计费未支付订单合并为一个新订单并前往支付，是否继续？")
            },
            confirmButton = {
                TextButton(onClick = {
                    showCombineDialog = false
                    viewModel.combineSelected(onPay)
                }) { Text("合并并支付") }
            },
            dismissButton = {
                TextButton(onClick = { showCombineDialog = false }) { Text("取消") }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除订单") },
            text = { Text("确定删除选中的 ${state.selected.size} 个订单吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.batchDelete()
                }) { Text("删除") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("取消") }
            },
        )
    }
}
