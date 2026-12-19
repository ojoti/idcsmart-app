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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.ui.gateway.GatewayIcon
import com.mianyupro.client.core.ui.gateway.GatewayIconResolver
import com.mianyupro.client.core.ui.htmlToPlain

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RechargeScreen(
    onBack: () -> Unit,
    onCreated: (Long) -> Unit,
    onOpenCardRecharge: () -> Unit,
    viewModel: RechargeViewModel = hiltViewModel(),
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
    LaunchedEffect(state.createdOrderId) {
        state.createdOrderId?.let { id ->
            viewModel.consumeCreated()
            onCreated(id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("余额充值") },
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
        val prefix = state.account?.currencyPrefix?.ifBlank { state.common.prefix } ?: state.common.prefix
        val min = state.common.rechargeMinAmount
        val max = state.common.rechargeMaxAmount
        val limitText = if (min > 0.0 || max > 0.0) {
            "单笔限额：" +
                (if (min > 0.0) formatMoney(min) else "不限") +
                " ~ " +
                (if (max > 0.0) formatMoney(max) else "不限") +
                " ${state.common.suffix}".trimEnd()
        } else {
            ""
        }
        val moneyNotice = htmlToPlain(state.common.rechargeMoneyNoticeText)
        val payNotice = htmlToPlain(state.common.rechargePayNoticeText)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.account?.let { account ->
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "当前余额",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                "$prefix${account.credit}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
            if (state.cardRechargeEnabled) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenCardRecharge),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("卡密充值", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "使用卡号卡密直接充值余额，查看卡密充值记录",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
            OutlinedTextField(
                value = state.amount,
                onValueChange = viewModel::setAmount,
                label = { Text("充值金额") },
                prefix = { Text(prefix) },
                suffix = if (state.common.suffix.isNotBlank()) {
                    { Text(state.common.suffix) }
                } else {
                    null
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                supportingText = if (limitText.isNotBlank()) {
                    { Text(limitText) }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (moneyNotice.isNotBlank()) {
                Text(
                    moneyNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text("支付方式", style = MaterialTheme.typography.titleSmall)
            if (state.gateways.isEmpty()) {
                Text(
                    "暂无可用的支付方式，请联系管理员。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        state.gateways.forEachIndexed { index, gateway ->
                            if (index > 0) HorizontalDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectGateway(gateway.name) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = state.selectedGateway == gateway.name,
                                    onClick = { viewModel.selectGateway(gateway.name) },
                                )
                                GatewayIcon(
                                    kind = GatewayIconResolver.resolve(gateway.name, gateway.title),
                                    modifier = Modifier.padding(end = 10.dp),
                                )
                                Text(
                                    gateway.title.ifBlank { gateway.name },
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                            }
                        }
                    }
                }
            }
            if (payNotice.isNotBlank()) {
                Text(
                    payNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Button(
                onClick = viewModel::submit,
                enabled = !state.submitting,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (state.submitting) "提交中..." else "确认充值") }
        }
    }
}
