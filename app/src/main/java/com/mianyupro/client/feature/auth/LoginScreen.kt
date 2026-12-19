package com.mianyupro.client.feature.auth

import android.app.Activity
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.R
import com.mianyupro.client.core.auth.AuthRepository
import com.mianyupro.client.core.web.WebViewActivity

@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onRegister: () -> Unit,
    onResetPassword: () -> Unit,
    viewModel: LoginViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var showUrlDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val webLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { viewModel.onCertificationPageReturned() }

    LaunchedEffect(state.done) {
        if (state.done) onLoggedIn()
    }
    LaunchedEffect(state.certifyUrl) {
        state.certifyUrl?.let { url ->
            viewModel.consumeCertifyUrl()
            webLauncher.launch(WebViewActivity.newIntent(context as Activity, url))
        }
    }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    androidx.compose.material3.Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(48.dp))
            Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_logo_placeholder),
                contentDescription = "logo",
                modifier = Modifier
                    .size(88.dp)
                    .pointerInput(Unit) {
                        detectTapGestures(onLongPress = { showUrlDialog = true })
                    },
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = state.siteName.ifBlank { "客户中心" },
                style = MaterialTheme.typography.headlineSmall,
            )
            Spacer(Modifier.height(24.dp))

            TabRow(selectedTabIndex = if (state.codeMode) 1 else 0) {
                Tab(
                    selected = !state.codeMode,
                    onClick = { viewModel.setCodeMode(false) },
                    text = { Text("密码登录") },
                )
                Tab(
                    selected = state.codeMode,
                    onClick = { viewModel.setCodeMode(true) },
                    text = { Text("验证码登录") },
                )
            }
            Spacer(Modifier.height(16.dp))

            OutlinedTextField(
                value = state.account,
                onValueChange = viewModel::setAccount,
                label = { Text("手机号或邮箱") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))

            if (state.codeMode) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.code,
                        onValueChange = viewModel::setCode,
                        label = { Text("验证码") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = viewModel::sendLoginCode) { Text("发送验证码") }
                }
            } else {
                OutlinedTextField(
                    value = state.password,
                    onValueChange = viewModel::setPassword,
                    label = { Text("密码") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = state.remember, onCheckedChange = viewModel::setRemember)
                    Text("记住登录状态")
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onResetPassword) { Text("忘记密码") }
                }
            }

            state.captcha?.let { captcha ->
                CaptchaCard(
                    captchaBase64 = captcha.base64,
                    input = state.captchaInput,
                    onInput = viewModel::setCaptchaInput,
                    onRefresh = viewModel::refreshCaptcha,
                )
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = viewModel::submit,
                enabled = !state.loading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (state.loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(if (state.codeMode) "验证码登录" else "登录")
                }
            }
            Spacer(Modifier.height(8.dp))
            TextButton(onClick = onRegister) { Text("没有账号？立即注册") }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showUrlDialog) {
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showUrlDialog = false },
            title = { Text("服务器地址（调试）") },
            text = {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("例如 http://192.168.3.29/") },
                    singleLine = true,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (url.isNotBlank()) viewModel.overrideBaseUrl(url)
                    showUrlDialog = false
                }) { Text("保存") }
            },
            dismissButton = {
                TextButton(onClick = { showUrlDialog = false }) { Text("取消") }
            },
        )
    }

    if (state.verifyMethods.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = viewModel::dismissVerify,
            title = { Text("安全验证") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text("异地登录需要安全验证")
                    Spacer(Modifier.height(8.dp))
                    state.verifyMethods.forEach { method ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .pointerInput(method.value) {
                                    detectTapGestures { viewModel.selectVerifyMethod(method) }
                                },
                        ) {
                            RadioButton(
                                selected = state.verifyMethod?.value == method.value,
                                onClick = { viewModel.selectVerifyMethod(method) },
                            )
                            Column {
                                Text(method.label)
                                if (method.tip.isNotBlank()) {
                                    Text(
                                        method.tip,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (state.verifyMethod?.value == AuthRepository.METHOD_CERTIFICATION) {
                        Text(
                            "实名验证：点击下方按钮打开验证页面，完成验证后会自动确认登录状态。",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (state.certStatus.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                state.certStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (state.certPolling) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                                Text("正在等待验证结果…", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = viewModel::startCertification,
                            enabled = !state.certCreating && !state.loading && !state.certPolling,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                when {
                                    state.certCreating -> "正在创建…"
                                    state.certifyId != null -> "重新发起实名验证"
                                    else -> "开始实名验证"
                                },
                            )
                        }
                        if (state.certifyId != null && !state.certPolling) {
                            TextButton(
                                onClick = viewModel::refreshCertificationStatus,
                                enabled = !state.loading,
                            ) { Text("刷新验证状态") }
                        }
                        state.captcha?.let { captcha ->
                            CaptchaCard(
                                captchaBase64 = captcha.base64,
                                input = state.captchaInput,
                                onInput = viewModel::setCaptchaInput,
                                onRefresh = viewModel::refreshCaptcha,
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = state.verifyValue,
                            onValueChange = viewModel::setVerifyValue,
                            label = {
                                Text(
                                    if (state.verifyMethod?.value == "operate_password") "操作密码"
                                    else "验证码",
                                )
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (state.verifyMethod?.value == "email_code" ||
                            state.verifyMethod?.value == "phone_code"
                        ) {
                            TextButton(onClick = viewModel::sendVerifyCode) {
                                Text(if (state.codeSent) "重新发送验证码" else "发送验证码")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                if (state.verifyMethod?.value == AuthRepository.METHOD_CERTIFICATION) {
                    TextButton(
                        onClick = viewModel::submitVerify,
                        enabled = state.certifyId != null && !state.loading && !state.certPolling,
                    ) { Text("提交验证") }
                } else {
                    TextButton(onClick = viewModel::submitVerify) { Text("提交验证") }
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissVerify) { Text("取消") }
            },
        )
    }
}

@Composable
private fun CaptchaCard(
    captchaBase64: String,
    input: String,
    onInput: (String) -> Unit,
    onRefresh: () -> Unit,
) {
    val bitmap = remember(captchaBase64) {
        runCatching {
            val raw = captchaBase64.substringAfter("base64,", captchaBase64)
            val bytes = Base64.decode(raw, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
    Card(modifier = Modifier
        .fillMaxWidth()
        .padding(top = 12.dp)) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            bitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "图形验证码",
                    modifier = Modifier
                        .size(width = 120.dp, height = 44.dp)
                        .pointerInput(Unit) { detectTapGestures { onRefresh() } },
                )
            }
            OutlinedTextField(
                value = input,
                onValueChange = onInput,
                label = { Text("图形码") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}