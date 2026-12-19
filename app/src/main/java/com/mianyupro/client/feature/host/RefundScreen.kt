package com.mianyupro.client.feature.host

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.plugin.textValue
import com.mianyupro.client.core.ui.formatTimestamp
import com.mianyupro.client.feature.account.SecurityVerifyDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RefundScreen(
    hostId: Long,
    billingCycle: String,
    onBack: () -> Unit,
    viewModel: RefundViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showCancelDialog by remember { mutableStateOf(false) }

    LaunchedEffect(hostId, billingCycle) { viewModel.load(hostId, billingCycle) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("停用 / 退款") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.loading && state.page == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        val page = state.page
        val record = state.record
        val onDemand = state.billingCycle == "on_demand"
        val refundAmount = page?.host?.amount?.textValue()?.toDoubleOrNull()
        val canApply = page != null &&
            (record == null || record.status == "Reject" || record.status == "Cancelled")

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (page == null) {
                Text(
                    "暂无法获取停用信息",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            if (record != null) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("停用申请", style = MaterialTheme.typography.titleSmall)
                        RefundInfoRow("状态", refundStatusText(record.status), refundStatusColor(record.status))
                        RefundInfoRow("停用方式", refundTypeText(record.type))
                        RefundInfoRow("退款金额", refundAmountText(record.amount.textValue()))
                        if (record.suspendReason.isNotBlank()) {
                            RefundInfoRow("停用原因", record.suspendReason)
                        }
                        RefundInfoRow("申请时间", formatTimestamp(record.createTime))
                        val rejectReason = record.rejectReason.orEmpty()
                        if (rejectReason.isNotBlank()) {
                            RefundInfoRow("驳回原因", rejectReason, MaterialTheme.colorScheme.error)
                        }
                        if (record.status in listOf("Pending", "Suspending", "Suspend")) {
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                enabled = !state.cancelling,
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(if (state.cancelling) "取消中..." else "取消停用申请") }
                        }
                    }
                }
            }

            if (page != null && canApply) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("申请停用", style = MaterialTheme.typography.titleSmall)

                        when {
                            page.allowRefund == 0 || page.host?.amount == null -> {
                                Text(
                                    "该产品不支持自助退款，提交后将仅停用产品，不产生退款。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }

                            refundAmount != null && refundAmount > 0 -> {
                                Text(
                                    "预计退款金额：¥${page.host?.amount?.textValue()}（退回至账户余额）",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }

                            else -> {
                                Text(
                                    "本次停用不产生退款。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }

                        page.host?.let { info ->
                            if (info.createTime > 0) {
                                RefundInfoRow("订购时间", formatTimestamp(info.createTime))
                            }
                            val paid = info.firstPaymentAmount?.textValue().orEmpty()
                            if (paid.isNotBlank() && paid.toDoubleOrNull() != null) {
                                RefundInfoRow("订购金额", "¥$paid")
                            }
                        }

                        HorizontalDivider()
                        Text("停用方式", style = MaterialTheme.typography.titleSmall)
                        if (onDemand) {
                            Text(
                                "按需计费产品提交后将立即停用，并按实际使用情况结算费用。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        } else {
                            listOf(
                                "Expire" to ("到期停用" to "产品到期后停用，不立即中断服务"),
                                "Immediate" to ("立即停用" to "立即停用产品，并按规则计算退款"),
                            ).forEach { (value, labels) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.setType(value) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = state.type == value,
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
                        }

                        HorizontalDivider()
                        Text("停用原因", style = MaterialTheme.typography.titleSmall)
                        if (page.reasonCustom == 1) {
                            OutlinedTextField(
                                value = state.reasonText,
                                onValueChange = viewModel::setReasonText,
                                label = { Text("停用原因") },
                                placeholder = { Text("请说明您停用产品的原因") },
                                minLines = 3,
                                supportingText = { Text("${state.reasonText.length}/500") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        } else if (page.reasons.isEmpty()) {
                            Text(
                                "暂无可选停用原因",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        } else {
                            page.reasons.forEach { reason ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.toggleReason(reason.id) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = reason.id in state.selectedReasonIds,
                                        onCheckedChange = null,
                                    )
                                    Text(
                                        reason.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = viewModel::submit,
                            enabled = !state.submitting,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (state.submitting) "提交中..." else "提交停用申请") }
                    }
                }
            }
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("取消停用申请") },
            text = { Text("确定取消该停用申请吗？取消后产品将恢复正常。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelDialog = false
                        viewModel.cancel()
                    },
                    enabled = !state.cancelling,
                ) { Text("确认取消") }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("返回") }
            },
        )
    }

    state.verifyData?.let { data ->
        SecurityVerifyDialog(
            data = data,
            sending = state.submitting,
            needCodeCaptcha = state.common.captchaSecurityVerifyRequired,
            loadCaptcha = viewModel::fetchCaptcha,
            sendCode = viewModel::sendSecurityVerifyCode,
            onSubmit = viewModel::submitWithVerify,
            onDismiss = viewModel::dismissVerify,
        )
    }
}

private fun refundStatusText(status: String): String = when (status) {
    "Pending" -> "待审核"
    "Suspending" -> "待停用"
    "Suspend" -> "停用中"
    "Suspended" -> "已停用"
    "Refund" -> "已退款"
    "Reject" -> "审核驳回"
    "Cancelled" -> "已取消"
    else -> status
}

@Composable
private fun refundStatusColor(status: String): Color = when (status) {
    "Reject" -> MaterialTheme.colorScheme.error
    "Cancelled" -> MaterialTheme.colorScheme.secondary
    "Pending", "Suspending", "Suspend" -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}

private fun refundTypeText(type: String): String = when (type) {
    "Expire" -> "到期停用"
    "Immediate" -> "立即停用"
    else -> type
}

private fun refundAmountText(raw: String): String {
    val value = raw.toDoubleOrNull() ?: return "无需退款"
    return if (value > 0) "¥$raw" else "无需退款"
}

@Composable
private fun RefundInfoRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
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
            fontWeight = if (valueColor != Color.Unspecified) FontWeight.SemiBold else null,
        )
    }
}
