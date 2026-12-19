package com.mianyupro.client.feature.account

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mianyupro.client.core.account.Country
import com.mianyupro.client.core.account.SecurityVerifyData
import com.mianyupro.client.core.auth.CaptchaImage
import com.mianyupro.client.core.network.ApiResponse
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SendCodeButton(
    needCaptcha: Boolean,
    loadCaptcha: suspend () -> CaptchaImage,
    onSend: suspend (captcha: String?, token: String?) -> ApiResponse<*>,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onSent: () -> Unit = {},
) {
    var sending by remember { mutableStateOf(false) }
    var cooldown by remember { mutableStateOf(0) }
    var loadingCaptcha by remember { mutableStateOf(false) }
    var showDialog by remember { mutableStateOf(false) }
    var captcha by remember { mutableStateOf<CaptchaImage?>(null) }
    var captchaInput by remember { mutableStateOf("") }
    var dialogError by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(cooldown) {
        if (cooldown > 0) {
            delay(1000)
            cooldown -= 1
        }
    }

    suspend fun refreshCaptcha() {
        runCatching { loadCaptcha() }
            .onSuccess {
                captcha = it
                captchaInput = ""
            }
            .onFailure { dialogError = it.message ?: "获取图形验证码失败" }
    }

    suspend fun doSend(code: String?, token: String?, fromDialog: Boolean) {
        if (sending) return
        sending = true
        val result = runCatching { onSend(code, token) }
        sending = false
        result.onSuccess { response ->
            if (response.status == 200) {
                showDialog = false
                captcha = null
                captchaInput = ""
                dialogError = null
                cooldown = 60
                onMessage("验证码已发送")
                onSent()
            } else {
                val msg = response.msg.ifBlank { "发送失败" }
                if (fromDialog) {
                    dialogError = msg
                    refreshCaptcha()
                } else {
                    onMessage(msg)
                }
            }
        }.onFailure { e ->
            val msg = e.message ?: "网络异常"
            if (fromDialog) dialogError = msg else onMessage(msg)
        }
    }

    fun start() {
        if (sending || loadingCaptcha || cooldown > 0 || !enabled) return
        if (needCaptcha) {
            scope.launch {
                loadingCaptcha = true
                captcha = null
                captchaInput = ""
                dialogError = null
                showDialog = true
                val result = runCatching { loadCaptcha() }
                loadingCaptcha = false
                result.onSuccess { captcha = it }
                    .onFailure {
                        dialogError = it.message ?: "获取图形验证码失败"
                    }
            }
        } else {
            scope.launch { doSend(null, null, fromDialog = false) }
        }
    }

    TextButton(
        onClick = ::start,
        enabled = enabled && !sending && !loadingCaptcha && cooldown == 0,
        modifier = modifier,
    ) {
        Text(
            when {
                sending || loadingCaptcha -> "发送中..."
                cooldown > 0 -> "${cooldown}s 后重发"
                else -> "发送验证码"
            },
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { if (!sending) showDialog = false },
            title = { Text("图形验证码") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CaptchaImageView(
                        base64 = captcha?.base64,
                        onRefresh = { scope.launch { refreshCaptcha() } },
                    )
                    OutlinedTextField(
                        value = captchaInput,
                        onValueChange = {
                            captchaInput = it
                            dialogError = null
                        },
                        label = { Text("请输入图形码") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    dialogError?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Text(
                        "点击图片可刷新，输入后点击“确认发送”。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { doSend(captchaInput.trim(), captcha?.token, fromDialog = true) }
                    },
                    enabled = !sending && !loadingCaptcha && captchaInput.isNotBlank() && captcha != null,
                ) { Text(if (sending) "发送中..." else "确认发送") }
            },
            dismissButton = {
                TextButton(onClick = { if (!sending) showDialog = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun CaptchaImageView(base64: String?, onRefresh: () -> Unit) {
    val bitmap = remember(base64) {
        base64?.let { raw ->
            runCatching {
                val data = raw.substringAfter("base64,", raw)
                val bytes = Base64.decode(data, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "图形验证码",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .pointerInput(Unit) { detectTapGestures { onRefresh() } },
            )
        } else {
            CircularProgressIndicator(Modifier.size(24.dp))
        }
    }
}

@Composable
fun CountryPickerDialog(
    countries: List<Country>,
    onSelect: (Country) -> Unit,
    onDismiss: () -> Unit,
) {
    var keyword by remember { mutableStateOf("") }
    val filtered = remember(countries, keyword) {
        val k = keyword.trim().lowercase()
        if (k.isBlank()) countries
        else countries.filter {
            it.nameZh.lowercase().contains(k) ||
                it.name.lowercase().contains(k) ||
                it.iso.lowercase().contains(k) ||
                it.phoneCodeText.contains(k) ||
                it.displayName.lowercase().contains(k)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择国家/地区") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = keyword,
                    onValueChange = { keyword = it },
                    label = { Text("搜索名称 / 区号") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (filtered.isEmpty()) {
                    Text("未找到匹配的国家/地区", style = MaterialTheme.typography.bodySmall)
                } else {
                    LazyColumn(Modifier.heightIn(max = 320.dp)) {
                        items(filtered, key = { it.id }) { country ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(country) }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    country.displayName,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "+${country.phoneCodeText}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("关闭") } },
    )
}

@Composable
fun SecurityVerifyDialog(
    data: SecurityVerifyData,
    sending: Boolean,
    needCodeCaptcha: Boolean,
    loadCaptcha: suspend () -> CaptchaImage,
    sendCode: suspend (method: String, account: String, captcha: String?, token: String?) -> ApiResponse<*>,
    onSubmit: (method: String, value: String, certifyId: String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember(data) {
        mutableStateOf(
            data.availableMethods.firstOrNull { it.value == "operate_password" }?.value
                ?: data.availableMethods.firstOrNull()?.value.orEmpty(),
        )
    }
    var value by remember { mutableStateOf("") }
    var certifyId by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    val selectedMethod = data.availableMethods.firstOrNull { it.value == selected }

    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        title = { Text("安全验证") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("为保障账户安全，请选择一种方式完成验证：", style = MaterialTheme.typography.bodySmall)
                data.availableMethods.forEach { method ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selected = method.value
                                value = ""
                                message = null
                            },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selected == method.value,
                            onClick = {
                                selected = method.value
                                value = ""
                                message = null
                            },
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                method.label.ifBlank { securityMethodLabel(method.value) },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            if (method.account.isNotBlank()) {
                                Text(
                                    "接收账号：${method.account}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            if (method.tip.isNotBlank()) {
                                Text(
                                    method.tip,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                        }
                    }
                }
                when (selected) {
                    "operate_password" -> OutlinedTextField(
                        value = value,
                        onValueChange = {
                            value = it
                            message = null
                        },
                        label = { Text("操作密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    "email_code", "phone_code" -> Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = {
                                value = it
                                message = null
                            },
                            label = { Text("验证码") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        SendCodeButton(
                            needCaptcha = needCodeCaptcha,
                            loadCaptcha = loadCaptcha,
                            onSend = { captcha, token ->
                                sendCode(selected, selectedMethod?.account.orEmpty(), captcha, token)
                            },
                            onMessage = { message = it },
                        )
                    }

                    "certification" -> OutlinedTextField(
                        value = certifyId,
                        onValueChange = {
                            certifyId = it
                            message = null
                        },
                        label = { Text("实名认证 ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    else -> Text(
                        "暂不支持该验证方式，请选择其他方式或联系管理员。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                message?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        },
        confirmButton = {
            val canSubmit = when (selected) {
                "certification" -> certifyId.isNotBlank()
                "operate_password", "email_code", "phone_code" -> value.isNotBlank()
                else -> false
            }
            TextButton(
                onClick = {
                    if (selected == "certification") {
                        onSubmit(selected, "", certifyId.trim())
                    } else {
                        onSubmit(selected, value.trim(), null)
                    }
                },
                enabled = !sending && canSubmit,
            ) { Text(if (sending) "验证中..." else "确认") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !sending) { Text("取消") }
        },
    )
}

@Composable
fun MenuRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val clickable = enabled && onClick != null
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (clickable) Modifier.clickable(onClick = onClick!!) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.secondary,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onClick != null && enabled) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

fun securityMethodLabel(value: String, fallback: String = ""): String = when (value) {
    "operate_password" -> "操作密码"
    "email_code" -> "邮箱验证码"
    "phone_code" -> "手机验证码"
    "certification" -> "实名认证"
    else -> fallback.ifBlank { value }
}

fun creditTypeLabel(type: String): String = when (type) {
    "Artificial" -> "人工调整"
    "Recharge" -> "充值"
    "Applied" -> "应用至订单"
    "Refund" -> "退款"
    "Withdraw" -> "提现"
    "DeveloperWithdraw" -> "开发者提现"
    "Overpayment" -> "超额支付"
    "Underpayment" -> "差额补缴"
    else -> type
}

fun transactionTypeLabel(type: String): String = when (type) {
    "new" -> "新购"
    "renew" -> "续费"
    "upgrade" -> "升降级"
    "artificial" -> "人工调整"
    else -> type
}

fun noticeMethodLabel(method: String): String = when (method) {
    "all" -> "全部"
    "email" -> "邮件"
    "sms" -> "短信"
    else -> method
}
