package com.mianyupro.client.feature.account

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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.ui.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BalanceScreen(
    onBack: () -> Unit,
    onRecharge: () -> Unit,
    onWithdraw: () -> Unit,
    onCreditRecords: () -> Unit,
    viewModel: BalanceViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("余额中心") },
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
        val account = state.account
        val prefix = account?.currencyPrefix?.ifBlank { state.common.prefix } ?: state.common.prefix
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
                    Text(
                        "可用余额",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(
                        "$prefix${account?.credit ?: "0.00"}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    HorizontalDivider()
                    Row(Modifier.fillMaxWidth()) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "冻结金额",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                "$prefix${account?.freezeCredit ?: "0.00"}",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        Column(Modifier.weight(1f)) {
                            Text(
                                "累计充值",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                "$prefix${account?.totalCredit ?: "0.00"}",
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                    }
                    if (state.common.rechargeEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onRecharge, modifier = Modifier.weight(1f)) {
                                Text("充值")
                            }
                            OutlinedButton(onClick = onWithdraw, modifier = Modifier.weight(1f)) {
                                Text("提现")
                            }
                        }
                    } else {
                        OutlinedButton(onClick = onWithdraw, modifier = Modifier.fillMaxWidth()) {
                            Text("提现")
                        }
                        Text(
                            "站点当前未开启在线充值。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    OutlinedButton(onClick = onCreditRecords, modifier = Modifier.fillMaxWidth()) {
                        Text("余额变更记录")
                    }
                }
            }

            if (state.common.balanceNoticeVisible) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("余额不足提醒", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "可用余额低于设定金额时，通过已绑定的邮箱或手机号提醒。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            Switch(
                                checked = state.remindOpen,
                                onCheckedChange = viewModel::setRemindOpen,
                            )
                        }
                        OutlinedTextField(
                            value = state.remindAmount,
                            onValueChange = viewModel::setRemindAmount,
                            label = { Text("提醒金额") },
                            prefix = { Text(prefix) },
                            singleLine = true,
                            enabled = state.remindOpen,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = viewModel::saveRemind,
                            enabled = !state.savingRemind,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (state.savingRemind) "保存中..." else "保存提醒设置") }
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text("冻结记录", style = MaterialTheme.typography.titleSmall)
                    if (state.freezes.isEmpty()) {
                        Text(
                            "暂无冻结记录",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    } else {
                        state.freezes.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider()
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "$prefix${item.amount}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    formatTimestamp(item.createTime),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            if (item.clientNotes.isNotBlank()) {
                                Text(
                                    item.clientNotes,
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
