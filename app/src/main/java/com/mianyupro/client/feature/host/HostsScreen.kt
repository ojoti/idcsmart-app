package com.mianyupro.client.feature.host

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.host.HostItem
import com.mianyupro.client.core.ui.formatTimestamp
import com.mianyupro.client.core.ui.hostStatusText

fun hostStatusColor(status: String): Color = when (status) {
    "Active" -> Color(0xFF2E7D32)
    "Suspended" -> Color(0xFFE65100)
    "Unpaid" -> Color(0xFFC62828)
    "Pending" -> Color(0xFF1565C0)
    "Deleted", "Failed", "Cancelled" -> Color(0xFF757575)
    else -> Color(0xFF424242)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostsScreen(
    onOpen: (HostItem) -> Unit,
    onOpenCatalog: (() -> Unit)? = null,
    onOpenFlowPackets: (() -> Unit)? = null,
    viewModel: HostsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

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
                title = { Text("我的产品") },
                actions = {
                    if (onOpenFlowPackets != null) {
                        TextButton(onClick = onOpenFlowPackets) { Text("流量包") }
                    }
                    if (onOpenCatalog != null) {
                        TextButton(onClick = onOpenCatalog) { Text("订购") }
                    }
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            item {
                OutlinedTextField(
                    value = state.keywords,
                    onValueChange = viewModel::setKeywords,
                    label = { Text("搜索商品 / 标识 / IP") },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf<Pair<String?, String>>(
                        null to "全部",
                        "Active" to "使用中",
                        "Suspended" to "已暂停",
                    ).forEach { (value, label) ->
                        FilterChip(
                            selected = state.status == value,
                            onClick = { viewModel.selectStatus(value) },
                            label = { Text(label) },
                        )
                    }
                }
            }
            if (state.loading && state.hosts.isEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) { CircularProgressIndicator() }
                }
            }
            if (!state.loading && state.hosts.isEmpty()) {
                item {
                    Text(
                        "暂无产品",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            items(state.hosts, key = { it.id }) { host ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clickable { onOpen(host) },
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                host.productName,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                hostStatusText(host.status),
                                style = MaterialTheme.typography.labelMedium,
                                color = hostStatusColor(host.status),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            host.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        if (host.dedicateIp.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text("IP：${host.dedicateIp}", style = MaterialTheme.typography.bodySmall)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row {
                            Text(
                                "到期：${formatTimestamp(host.dueTime)}",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "续费 ¥${host.renewAmount}${if (host.billingCycle.isNotBlank()) " / ${host.billingCycle}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            if (state.hosts.isNotEmpty() && state.hosts.size < state.total) {
                item {
                    TextButton(
                        onClick = viewModel::loadMore,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("加载更多") }
                }
            }
            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}
