package com.mianyupro.client.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.account.ApiKeyItem
import com.mianyupro.client.core.account.CreatedApiKey
import com.mianyupro.client.core.ui.formatTimestamp
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiKeysScreen(
    onBack: () -> Unit,
    viewModel: ApiKeysViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    var showCreate by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var whitelistTarget by remember { mutableStateOf<ApiKeyItem?>(null) }
    var deleteTarget by remember { mutableStateOf<ApiKeyItem?>(null) }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    fun copyText(label: String, value: String) {
        clipboard.setText(AnnotatedString(value))
        scope.launch { snackbar.showSnackbar("已复制$label") }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("API 密钥") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    if (state.createApi && !state.loading) {
                        IconButton(onClick = {
                            createName = ""
                            showCreate = true
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = "创建 API 密钥")
                        }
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
            if (state.loading && state.keys.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                return@Box
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "hint") {
                    Text(
                        if (!state.createApi) {
                            "当前 API 密钥数量已达上限，如需更多请删除旧密钥。"
                        } else {
                            "API 密钥用于通过接口访问站点，请妥善保管 Token 与私钥。"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                if (state.keys.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            "暂无 API 密钥",
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                } else {
                    items(state.keys, key = { it.id }) { item ->
                        ApiKeyCard(
                            item = item,
                            onWhitelist = { whitelistTarget = item },
                            onDelete = { deleteTarget = item },
                        )
                    }
                }
            }
        }
    }

    if (showCreate) {
        AlertDialog(
            onDismissRequest = { if (!state.creating) showCreate = false },
            title = { Text("创建 API 密钥") },
            text = {
                OutlinedTextField(
                    value = createName,
                    onValueChange = { createName = it.take(10) },
                    label = { Text("密钥名称") },
                    supportingText = { Text("${createName.trim().length}/10") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCreate = false
                        viewModel.create(createName)
                    },
                    enabled = createName.isNotBlank() && !state.creating,
                ) { Text(if (state.creating) "创建中..." else "创建") }
            },
            dismissButton = {
                TextButton(onClick = { showCreate = false }, enabled = !state.creating) { Text("取消") }
            },
        )
    }

    state.created?.let { created ->
        CreatedKeyDialog(
            created = created,
            onCopy = ::copyText,
            onDismiss = viewModel::dismissCreated,
        )
    }

    whitelistTarget?.let { target ->
        WhitelistDialog(
            target = target,
            saving = state.savingWhitelist,
            onConfirm = { enabled, ip ->
                whitelistTarget = null
                viewModel.updateWhitelist(target.id, enabled, ip)
            },
            onDismiss = { whitelistTarget = null },
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!state.deleting) deleteTarget = null },
            title = { Text("删除 API 密钥") },
            text = { Text("确定删除「${target.name.ifBlank { "未命名" }}」吗？删除后使用该密钥的接口调用将立即失效。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        viewModel.delete(target.id)
                    },
                    enabled = !state.deleting,
                ) { Text(if (state.deleting) "删除中..." else "删除") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }, enabled = !state.deleting) { Text("取消") }
            },
        )
    }
}

@Composable
private fun ApiKeyCard(
    item: ApiKeyItem,
    onWhitelist: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.name.ifBlank { "未命名" },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    if (item.status == 1) "白名单已开启" else "白名单未开启",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.status == 1) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.secondary
                    },
                )
            }
            Text(
                "Token：${item.token}",
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.secondary,
            )
            Text(
                "创建时间：${formatTimestamp(item.createTime)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            if (item.status == 1 && item.ip.isNotBlank()) {
                Text(
                    "白名单 IP：\n${item.ip.replace("\r\n", "\n").trim()}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onWhitelist) { Text("白名单设置") }
                TextButton(onClick = onDelete) {
                    Text("删除", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun CreatedKeyDialog(
    created: CreatedApiKey,
    onCopy: (label: String, value: String) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("密钥创建成功") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    "请立即保存以下信息，私钥仅显示一次。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                CopyableField("名称", created.name, onCopy)
                CopyableField("Token", created.token, onCopy)
                CopyableField("私钥", created.privateKey, onCopy)
                CopyableField("API 地址", created.apiUrl, onCopy)
                Text(
                    "创建时间：${formatTimestamp(created.createTime)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("我已保存") }
        },
    )
}

@Composable
private fun CopyableField(
    label: String,
    value: String,
    onCopy: (label: String, value: String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.secondary,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { onCopy(label, value) }, enabled = value.isNotBlank()) {
                Text("复制")
            }
        }
    }
}

@Composable
private fun WhitelistDialog(
    target: ApiKeyItem,
    saving: Boolean,
    onConfirm: (enabled: Boolean, ip: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var enabled by remember(target.id) { mutableStateOf(target.status == 1) }
    var ips by remember(target.id) { mutableStateOf(target.ip.replace("\r\n", "\n").trim()) }
    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("白名单设置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "启用 IP 白名单",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                if (enabled) {
                    OutlinedTextField(
                        value = ips,
                        onValueChange = { ips = it },
                        label = { Text("IP 白名单（每行一个）") },
                        supportingText = { Text("支持 IPv4 / IPv6，每行填写一个地址") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    Text(
                        "关闭后不限制访问 IP。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(enabled, ips) },
                enabled = !saving && (!enabled || ips.isNotBlank()),
            ) { Text(if (saving) "保存中..." else "保存") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("取消") }
        },
    )
}
