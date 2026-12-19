package com.mianyupro.client.feature.account

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.plugin.AuthNode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubAccountFormScreen(
    accountId: Long?,
    onBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: SubAccountFormViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(accountId) { viewModel.load(accountId) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.saved) {
        if (state.saved) {
            viewModel.consumeSaved()
            onSaved()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (accountId == null) "新增子账户" else "编辑子账户") },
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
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
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("基本信息", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = state.username,
                        onValueChange = viewModel::setUsername,
                        label = { Text("账户名称") },
                        enabled = accountId == null,
                        singleLine = true,
                        supportingText = { Text("账户名称创建后不可修改") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = state.email,
                        onValueChange = viewModel::setEmail,
                        label = { Text("邮箱（与手机号至少填一项）") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = state.phone,
                        onValueChange = viewModel::setPhone,
                        label = { Text("手机号（与邮箱至少填一项）") },
                        prefix = { Text("+${state.phoneCode} ") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "手机区号 +${state.phoneCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = viewModel::openCountryPicker,
                            enabled = state.countries.isNotEmpty(),
                        ) { Text("选择区号") }
                    }
                    OutlinedTextField(
                        value = state.password,
                        onValueChange = viewModel::setPassword,
                        label = { Text(if (accountId == null) "登录密码" else "新密码（留空则不修改）") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        supportingText = { Text("6~32 位字符，不能包含空格或中文") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("可见产品", style = MaterialTheme.typography.titleSmall)
                    listOf(
                        "module" to ("产品类型" to "按模块类型开放产品"),
                        "host" to ("具体产品" to "仅开放勾选的产品"),
                    ).forEach { (value, labels) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setVisibleProduct(value) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = state.visibleProduct == value,
                                onClick = null,
                            )
                            Column(Modifier.weight(1f)) {
                                Text(labels.first, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    labels.second,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                    if (state.visibleProduct == "module") {
                        if (state.modules.isEmpty()) {
                            Text(
                                "暂无可选的产品类型",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        } else {
                            state.modules.forEach { module ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.toggleModule(module.name) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = module.name in state.selectedModules,
                                        onCheckedChange = null,
                                    )
                                    Text(
                                        module.displayName.ifBlank { module.name },
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    } else {
                        if (state.hosts.isEmpty()) {
                            Text(
                                "暂无可选的产品",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        } else {
                            state.hosts.forEach { host ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.toggleHost(host.id) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = host.id in state.selectedHostIds,
                                        onCheckedChange = null,
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            host.productName.ifBlank { "产品 #${host.id}" },
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        Text(
                                            listOf(host.name, host.id.toString())
                                                .filter { it.isNotBlank() }
                                                .joinToString(" · "),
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

            Card(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("操作权限", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "「概要」为基础必选权限，其余权限可按需勾选。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    if (state.authTree.isEmpty()) {
                        Text(
                            "暂无可分配的权限",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    } else {
                        state.authTree.forEach { node ->
                            AuthNodeRow(
                                node = node,
                                depth = 0,
                                selected = state.selectedAuth,
                                requiredId = state.requiredAuthId,
                                onToggle = viewModel::toggleAuth,
                            )
                        }
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("通知设置", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "选择子账户需要接收的通知类型。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    SUB_ACCOUNT_NOTICE_OPTIONS.forEach { (value, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleNotice(value) }
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(
                                checked = value in state.notice,
                                onCheckedChange = null,
                            )
                            Text(label, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Button(
                onClick = viewModel::submit,
                enabled = !state.submitting,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (state.submitting) "保存中..." else "保存") }
        }
    }

    if (state.showCountryPicker) {
        CountryPickerDialog(
            countries = state.countries,
            onSelect = viewModel::selectCountry,
            onDismiss = viewModel::closeCountryPicker,
        )
    }
}

@Composable
private fun AuthNodeRow(
    node: AuthNode,
    depth: Int,
    selected: Set<Long>,
    requiredId: Long?,
    onToggle: (Long) -> Unit,
) {
    val checkState = authCheckState(node, selected)
    val locked = node.id == requiredId
    val isBranch = node.child.isNotEmpty()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (depth * 16).dp)
            .clickable(enabled = !locked) { onToggle(node.id) }
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checkState == AuthCheckState.Checked,
            onCheckedChange = null,
            enabled = !locked,
        )
        Text(
            node.title.ifBlank { "权限 #${node.id}" },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBranch) FontWeight.SemiBold else null,
            color = if (locked) MaterialTheme.colorScheme.secondary else Color.Unspecified,
            modifier = Modifier.weight(1f),
        )
        if (locked) {
            Text(
                "必选",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        } else if (checkState == AuthCheckState.Indeterminate) {
            Text(
                "部分",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.tertiary,
            )
        }
    }
    node.child.forEach { child ->
        AuthNodeRow(
            node = child,
            depth = depth + 1,
            selected = selected,
            requiredId = requiredId,
            onToggle = onToggle,
        )
    }
}
