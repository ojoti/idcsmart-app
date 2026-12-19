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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.plugin.WithdrawRecord
import com.mianyupro.client.core.plugin.WithdrawRuleData
import com.mianyupro.client.core.ui.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithdrawScreen(
    onBack: () -> Unit,
    viewModel: WithdrawViewModel = hiltViewModel(),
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
                title = { Text("余额提现") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::load) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.loading && state.rule == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        val rule = state.rule
        val prefix = state.currencyPrefix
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
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("提现规则", style = MaterialTheme.typography.titleSmall)
                    if (rule == null) {
                        Text(
                            "暂无法获取提现规则",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    } else {
                        WithdrawInfoRow("可提现余额", "$prefix${state.credit.ifBlank { "0.00" }}")
                        WithdrawInfoRow("提现限额", withdrawLimitText(rule))
                        WithdrawInfoRow("提现周期", withdrawCycleText(rule))
                        WithdrawInfoRow("手续费", withdrawFeeText(rule))
                        WithdrawInfoRow(
                            "处理方式",
                            if (rule.process == "auto") "自动打款" else "人工审核",
                        )
                        if (rule.status != 1) {
                            Text(
                                "站点当前未开启余额提现。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            if (rule != null && rule.status == 1) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("申请提现", style = MaterialTheme.typography.titleSmall)

                        Text("提现方式", style = MaterialTheme.typography.labelLarge)
                        if (rule.method.isEmpty()) {
                            Text(
                                "暂无可用的提现方式",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        } else {
                            rule.method.forEach { method ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.selectMethod(method.id) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = state.methodId == method.id,
                                        onClick = null,
                                    )
                                    Text(
                                        method.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        val amountValue = state.amount.toDoubleOrNull() ?: 0.0
                        val minValue = rule.min.toDoubleOrNull() ?: 0.0
                        val fee = estimateWithdrawFee(amountValue, rule)
                        val amountSupport = when {
                            amountValue <= 0 && minValue > 0 -> "最低提现 ${rule.min} 元"
                            amountValue <= 0 -> "请输入提现金额"
                            else -> "预计手续费 $prefix${formatWithdrawMoney(fee)}，实际到账 " +
                                "$prefix${formatWithdrawMoney((amountValue - fee).coerceAtLeast(0.0))}"
                        }
                        OutlinedTextField(
                            value = state.amount,
                            onValueChange = viewModel::setAmount,
                            label = { Text("提现金额") },
                            prefix = { Text(prefix) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            supportingText = { Text(amountSupport) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.cardNumber,
                            onValueChange = viewModel::setCardNumber,
                            label = { Text("银行卡号（选填）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.name,
                            onValueChange = viewModel::setName,
                            label = { Text("姓名（选填）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.account,
                            onValueChange = viewModel::setAccount,
                            label = { Text("收款账号（选填）") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.notes,
                            onValueChange = viewModel::setNotes,
                            label = { Text("备注（选填）") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = viewModel::submit,
                            enabled = !state.submitting,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (state.submitting) "提交中..." else "提交提现申请") }
                    }
                }
            }

            Card(Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        if (state.total > 0) "提现记录（${state.total}）" else "提现记录",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (state.records.isEmpty()) {
                        Text(
                            "暂无提现记录",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    } else {
                        state.records.forEachIndexed { index, record ->
                            if (index > 0) HorizontalDivider()
                            WithdrawRecordItem(record, prefix)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WithdrawRecordItem(record: WithdrawRecord, prefix: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                record.method.ifBlank { "提现" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            Text(
                withdrawStatusText(record.status),
                style = MaterialTheme.typography.bodySmall,
                color = withdrawStatusColor(record.status),
                fontWeight = FontWeight.SemiBold,
            )
        }
        WithdrawInfoRow("提现金额", "$prefix${record.amount}")
        if ((record.fee.toDoubleOrNull() ?: 0.0) > 0) {
            WithdrawInfoRow("手续费", "$prefix${record.fee}")
        }
        WithdrawInfoRow("实际到账", "$prefix${record.withdrawAmount}")
        val reason = record.reason.orEmpty()
        if (reason.isNotBlank()) {
            WithdrawInfoRow("驳回原因", reason, MaterialTheme.colorScheme.error)
        }
        Text(
            formatTimestamp(record.createTime),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
private fun WithdrawInfoRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
    Row(Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
        )
    }
}

private fun withdrawLimitText(rule: WithdrawRuleData): String {
    val min = rule.min.toDoubleOrNull() ?: 0.0
    val max = rule.max.toDoubleOrNull() ?: 0.0
    return when {
        min > 0 && max > 0 -> "¥${rule.min} ~ ¥${rule.max}"
        min > 0 -> "最低 ¥${rule.min}"
        max > 0 -> "最高 ¥${rule.max}"
        else -> "不限"
    }
}

private fun withdrawCycleText(rule: WithdrawRuleData): String {
    val cycle = when (rule.cycle) {
        "day" -> "每天"
        "week" -> "每周"
        "month" -> "每月"
        else -> rule.cycle
    }
    if (cycle.isBlank()) return "不限"
    val limit = rule.cycleLimit.toIntOrNull() ?: 0
    return if (limit > 0) "$cycle，最多 $limit 次" else "$cycle，不限次数"
}

private fun withdrawFeeText(rule: WithdrawRuleData): String = when (rule.withdrawFeeType) {
    "fixed" -> "固定 ${rule.withdrawFee} 元"
    "percent" -> if (rule.percentMin.isNotBlank() && (rule.percentMin.toDoubleOrNull() ?: 0.0) > 0) {
        "${rule.percent}%（最低 ${rule.percentMin} 元）"
    } else {
        "${rule.percent}%"
    }
    else -> "无"
}

private fun withdrawStatusText(status: Int): String = when (status) {
    0 -> "待审核"
    1 -> "待打款"
    2 -> "审核驳回"
    3 -> "已打款"
    else -> "状态 $status"
}

@Composable
private fun withdrawStatusColor(status: Int): Color = when (status) {
    2 -> MaterialTheme.colorScheme.error
    3 -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.tertiary
}
