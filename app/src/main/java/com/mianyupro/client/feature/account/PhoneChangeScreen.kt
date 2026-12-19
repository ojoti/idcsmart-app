package com.mianyupro.client.feature.account

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhoneChangeScreen(
    onBack: () -> Unit,
    viewModel: PhoneChangeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showCountryPicker by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.done) {
        if (state.done) {
            viewModel.consumeDone()
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("修改手机号") },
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
        if (state.blocked) {
            Text(
                "站点已禁止修改手机号，请联系管理员。",
                modifier = Modifier
                    .padding(padding)
                    .padding(16.dp),
                color = MaterialTheme.colorScheme.error,
            )
            return@Scaffold
        }
        val hasPhone = account?.hasPhone == true
        val country = state.countries.firstOrNull { it.phoneCodeInt == state.newPhoneCode }
        val countryText = country?.displayName ?: "区号 +${state.newPhoneCode}"
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state.step) {
                1 -> {
                    Text("第 1 步 / 共 2 步：验证原手机", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "验证码将发送至当前绑定手机：${account?.phoneDisplay.orEmpty()}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = state.oldCode,
                            onValueChange = viewModel::setOldCode,
                            label = { Text("验证码") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        SendCodeButton(
                            needCaptcha = state.common.captchaVerifyRequired,
                            loadCaptcha = viewModel::fetchCaptcha,
                            onSend = viewModel::sendOldCode,
                            onMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
                        )
                    }
                    Button(
                        onClick = viewModel::verifyOld,
                        enabled = !state.verifying,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (state.verifying) "验证中..." else "下一步") }
                }

                else -> {
                    if (hasPhone) {
                        Text("第 2 步 / 共 2 步：绑定新手机", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "验证原手机通过后，请在 5 分钟内完成新手机绑定。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    } else {
                        Text("绑定手机号", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "当前未绑定手机号，请直接绑定新手机。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = state.countries.isNotEmpty()) { showCountryPicker = true },
                        shape = MaterialTheme.shapes.small,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        color = MaterialTheme.colorScheme.surface,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "国家/地区",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                                Text(countryText, style = MaterialTheme.typography.bodyLarge)
                            }
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                    OutlinedTextField(
                        value = state.newPhone,
                        onValueChange = viewModel::setNewPhone,
                        label = { Text("新手机号") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = state.newCode,
                            onValueChange = viewModel::setNewCode,
                            label = { Text("验证码") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        SendCodeButton(
                            needCaptcha = state.common.captchaUpdateRequired,
                            loadCaptcha = viewModel::fetchCaptcha,
                            onSend = viewModel::sendUpdateCode,
                            onMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
                        )
                    }
                    Button(
                        onClick = viewModel::submit,
                        enabled = !state.submitting,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (state.submitting) "提交中..." else "确认修改") }
                }
            }
        }
    }

    if (showCountryPicker) {
        CountryPickerDialog(
            countries = state.countries,
            onSelect = {
                viewModel.selectPhoneCode(it.phoneCodeInt)
                showCountryPicker = false
            },
            onDismiss = { showCountryPicker = false },
        )
    }
}
