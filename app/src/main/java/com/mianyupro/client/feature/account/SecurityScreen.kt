package com.mianyupro.client.feature.account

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
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityScreen(
    onBack: () -> Unit,
    onOpenPassword: () -> Unit,
    onOpenPhone: () -> Unit,
    onOpenEmail: () -> Unit,
    onOpenOperatePassword: () -> Unit,
    viewModel: SecurityViewModel = hiltViewModel(),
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
                title = { Text("安全设置") },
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
        val passwordBlocked = "password" in state.prohibited
        val phoneBlocked = "phone" in state.prohibited && account?.hasPhone == true
        val emailBlocked = "email" in state.prohibited && !account?.email.isNullOrBlank()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column {
                    MenuRow(
                        title = "修改登录密码",
                        subtitle = if (passwordBlocked) "站点已禁止修改密码" else "使用旧密码或验证码修改登录密码",
                        enabled = !passwordBlocked,
                        onClick = onOpenPassword,
                    )
                    HorizontalDivider()
                    MenuRow(
                        title = "修改手机号",
                        subtitle = when {
                            phoneBlocked -> "站点已禁止修改手机号"
                            account?.hasPhone == true -> "已绑定 ${account.phoneDisplay}"
                            else -> "未绑定手机号，点击绑定"
                        },
                        enabled = !phoneBlocked,
                        onClick = onOpenPhone,
                    )
                    HorizontalDivider()
                    MenuRow(
                        title = "修改邮箱",
                        subtitle = when {
                            emailBlocked -> "站点已禁止修改邮箱"
                            !account?.email.isNullOrBlank() -> "已绑定 ${account?.email}"
                            else -> "未绑定邮箱，点击绑定"
                        },
                        enabled = !emailBlocked,
                        onClick = onOpenEmail,
                    )
                    HorizontalDivider()
                    MenuRow(
                        title = "操作密码",
                        subtitle = if (account?.setOperatePassword == true) {
                            "已设置，用于敏感操作的安全验证"
                        } else {
                            "未设置，设置后可用于敏感操作的安全验证"
                        },
                        onClick = onOpenOperatePassword,
                    )
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("应用锁", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            when {
                                state.appLockEnabled -> "已开启，每次打开 App 需验证指纹、面容或锁屏密码"
                                !state.appLockAvailable -> "设备未设置锁屏密码，暂不可用"
                                else -> "开启后打开 App 时需验证指纹、面容或锁屏密码"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Switch(
                        checked = state.appLockEnabled,
                        onCheckedChange = viewModel::setAppLock,
                        enabled = state.appLockAvailable || state.appLockEnabled,
                    )
                }
            }
            Text(
                "请妥善保管您的账号密码与验证信息，避免向他人泄露。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}
