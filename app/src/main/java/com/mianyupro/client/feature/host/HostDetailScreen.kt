package com.mianyupro.client.feature.host

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
    viewModel: HostDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var showNotesDialog by remember { mutableStateOf(false) }
    var notesInput by remember { mutableStateOf("") }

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

            if (state.prefix != null) {
                Button(
                    onClick = { onManage(host.id, host.productId, state.prefix!!) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("管理 / 控制台") }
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
