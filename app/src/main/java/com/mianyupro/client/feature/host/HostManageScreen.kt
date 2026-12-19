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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.ui.formatTimestamp
import com.mianyupro.client.core.web.WebViewActivity

private fun cloudStatusText(status: String?): String = when (status) {
    "pending" -> "开通中"
    "on" -> "运行中"
    "off" -> "已关机"
    "suspend" -> "已暂停"
    "operating" -> "操作中"
    "fault" -> "故障"
    else -> status.orEmpty().ifBlank { "未知" }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HostManageScreen(
    hostId: Long,
    productId: Long,
    prefix: String,
    onBack: () -> Unit,
    onAdvanced: () -> Unit,
    viewModel: HostManageViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    var showResetDialog by remember { mutableStateOf(false) }
    var showRescueDialog by remember { mutableStateOf(false) }
    var showReinstallDialog by remember { mutableStateOf(false) }

    val webLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {}

    LaunchedEffect(hostId, productId, prefix) { viewModel.load(hostId, productId, prefix) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.vncUrl) {
        state.vncUrl?.let { url ->
            viewModel.consumeVnc()
            webLauncher.launch(WebViewActivity.newIntent(context as Activity, url))        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("主机管理") },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("实例状态", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(2.dp))
                        Text(
                            cloudStatusText(state.status?.status),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (!state.status?.desc.isNullOrBlank()) {
                            Text(state.status?.desc.orEmpty(), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    OutlinedButton(onClick = viewModel::refreshStatus, enabled = !state.busy) { Text("刷新") }
                }
            }

            if (state.cpuUsage != null || state.memoryUsage != null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("实时监控", style = MaterialTheme.typography.titleSmall)
                        Row {
                            Text("CPU 使用率：", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                            Text(state.cpuUsage?.let { "$it%" } ?: "-", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row {
                            Text("内存使用率：", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                            Text(
                                state.memoryUsage?.let { if (it.toDoubleOrNull() != null && it.toDouble() >= 0) "$it%" else it } ?: "-",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            state.flow?.let { flow ->
                val total = (flow["total"] as? kotlinx.serialization.json.JsonPrimitive)?.content
                val used = (flow["used"] as? kotlinx.serialization.json.JsonPrimitive)?.content
                val leave = (flow["leave"] as? kotlinx.serialization.json.JsonPrimitive)?.content
                if (!total.isNullOrBlank() || !used.isNullOrBlank()) {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("流量", style = MaterialTheme.typography.titleSmall)
                            Text("总量：${total ?: "-"}    已用：${used ?: "-"}    剩余：${leave ?: "-"}", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            if (prefix == "remf_cloud" || prefix == "remf_dcim") {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onAdvanced),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("高级管理", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (prefix == "remf_cloud") {
                                    "磁盘、快照、备份、VPC/NAT、防御、配置升级等"
                                } else {
                                    "常用配置、防御升级、远程连接等"
                                },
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

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("电源与操作", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.power("on") },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("开机") }
                        Button(
                            onClick = { viewModel.power("off") },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("关机") }
                        Button(
                            onClick = { viewModel.power("reboot") },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("重启") }
                    }
                    if (prefix != "remf_dcim") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { viewModel.power("hard_off") },
                                enabled = !state.busy,
                                modifier = Modifier.weight(1f),
                            ) { Text("强制关机") }
                            OutlinedButton(
                                onClick = { viewModel.power("hard_reboot") },
                                enabled = !state.busy,
                                modifier = Modifier.weight(1f),
                            ) { Text("强制重启") }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = viewModel::vnc,
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("VNC 控制台") }
                        OutlinedButton(
                            onClick = { showResetDialog = true },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("重置密码") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { showReinstallDialog = true },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("重装系统") }
                        OutlinedButton(
                            onClick = { showRescueDialog = true },
                            enabled = !state.busy,
                            modifier = Modifier.weight(1f),
                        ) { Text("救援模式") }
                    }
                    OutlinedButton(
                        onClick = viewModel::exitRescue,
                        enabled = !state.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("退出救援模式") }
                    if (prefix == "remf_dcim") {
                        OutlinedButton(
                            onClick = viewModel::restartVnc,
                            enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("重启 VNC") }
                    }
                }
            }

            if (state.ips.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("IP 地址", style = MaterialTheme.typography.titleSmall)
                        state.ips.forEach { ip ->
                            Column {
                                Text(ip.ip, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                if (ip.gateway.isNotBlank() || ip.subnetMask.isNotBlank()) {
                                    Text(
                                        "掩码 ${ip.subnetMask.ifBlank { "-" }}  网关 ${ip.gateway.ifBlank { "-" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.logs.isNotEmpty()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("操作日志", style = MaterialTheme.typography.titleSmall)
                        state.logs.forEach { log ->
                            Column {
                                Text(log.description, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    formatTimestamp(log.createTime),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (state.showOperatePassword) {
        OperatePasswordDialog(
            onDismiss = viewModel::dismissOperatePassword,
            onConfirm = viewModel::submitOperatePassword,
        )
    }

    if (showResetDialog) {
        PasswordInputDialog(
            title = "重置密码",
            confirmText = "确认重置",
            onDismiss = { showResetDialog = false },
            onConfirm = { pw ->
                showResetDialog = false
                viewModel.resetPassword(pw)
            },
        )
    }

    if (showRescueDialog) {
        RescueDialog(
            onDismiss = { showRescueDialog = false },
            onConfirm = { type, pw ->
                showRescueDialog = false
                viewModel.rescue(type, pw)
            },
        )
    }

    if (showReinstallDialog) {
        ReinstallDialog(
            images = state.images.map { it.name to it.images }.flatMap { (group, items) -> items.map { "$group · ${it.name}" to it.id } },
            onDismiss = { showReinstallDialog = false },
            onConfirm = { imageId, pw, port, format ->
                showReinstallDialog = false
                viewModel.reinstall(imageId, pw, port, format)
            },
        )
    }
}

@Composable
private fun OperatePasswordDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("需要操作密码") },
        text = {
            Column {
                Text("该操作需要验证操作密码（未设置可在「我的-安全」中设置）。", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("操作密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password) }, enabled = password.isNotBlank()) { Text("验证") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun PasswordInputDialog(
    title: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("新密码") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(password) }, enabled = password.isNotBlank()) { Text(confirmText) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun RescueDialog(onDismiss: () -> Unit, onConfirm: (type: String, password: String) -> Unit) {
    var type by remember { mutableStateOf("2") }
    var password by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("救援模式") },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { type = "2" }) {
                    RadioButton(selected = type == "2", onClick = { type = "2" })
                    Text("Linux 救援系统")
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { type = "1" }) {
                    RadioButton(selected = type == "1", onClick = { type = "1" })
                    Text("Windows 救援系统")
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("救援系统临时密码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(type, password) }, enabled = password.isNotBlank()) { Text("进入救援") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}

@Composable
private fun ReinstallDialog(
    images: List<Pair<String, Long>>,
    onDismiss: () -> Unit,
    onConfirm: (imageId: Long, password: String, port: String, formatDataDisk: Boolean) -> Unit,
) {
    var selectedId by remember { mutableStateOf(images.firstOrNull()?.second ?: 0L) }
    var password by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("22") }
    var formatDataDisk by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("重装系统") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (images.isEmpty()) {
                    Text("暂无可选镜像，请稍后再试或在网页管理页操作。", style = MaterialTheme.typography.bodySmall)
                } else {
                    Text("选择系统镜像", style = MaterialTheme.typography.labelMedium)
                    images.forEach { (label, id) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedId = id },
                        ) {
                            RadioButton(selected = selectedId == id, onClick = { selectedId = id })
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("新密码") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { port = it },
                    label = { Text("端口") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = formatDataDisk, onCheckedChange = { formatDataDisk = it })
                    Text("格式化数据盘", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selectedId, password, port, formatDataDisk) },
                enabled = selectedId > 0 && password.isNotBlank() && port.isNotBlank(),
            ) { Text("确认重装") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } },
    )
}
