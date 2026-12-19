package com.mianyupro.client.feature.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.account.AccountDetail
import com.mianyupro.client.core.ui.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(
    onOpenProfile: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenBalance: () -> Unit,
    onOpenTransactions: () -> Unit,
    onOpenTrafficWarning: () -> Unit,
    onOpenApiKeys: () -> Unit,
    onOpenSshKeys: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenFiles: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenAnnouncements: () -> Unit,
    onOpenNews: () -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenConsult: () -> Unit,
    onOpenCertification: () -> Unit,
    onOpenSubAccounts: () -> Unit,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var showLogoutDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("我的") },
                actions = {
                    IconButton(onClick = viewModel::refresh, enabled = !state.loading) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.loading && state.account == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        val account = state.account
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                AccountHeaderCard(account = account, onClick = onOpenProfile)
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        MenuRow(
                            title = "账户资料",
                            subtitle = "昵称、公司、国家/地区、语言、通知方式",
                            onClick = onOpenProfile,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "安全设置",
                            subtitle = "修改密码、手机、邮箱、操作密码",
                            onClick = onOpenSecurity,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "界面效果",
                            subtitle = "液态玻璃档位，自动检测或手动指定",
                            onClick = onOpenAppearance,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "实名认证",
                            subtitle = "个人 / 企业实名认证",
                            onClick = onOpenCertification,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "子账户",
                            subtitle = "创建和管理子账户，分配权限与可见产品",
                            onClick = onOpenSubAccounts,
                        )
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        MenuRow(
                            title = "余额中心",
                            subtitle = account?.let {
                                "可用余额 ${it.currencyPrefix}${it.credit} · 冻结 ${it.currencyPrefix}${it.freezeCredit}"
                            } ?: "充值、余额提醒与冻结记录",
                            onClick = onOpenBalance,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "交易记录",
                            subtitle = "查看消费与支付流水",
                            onClick = onOpenTransactions,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "流量预警",
                            subtitle = "云主机 / 独立服务器流量提醒设置",
                            onClick = onOpenTrafficWarning,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "API 密钥",
                            subtitle = "管理 API 密钥与 IP 白名单",
                            onClick = onOpenApiKeys,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "SSH 密钥",
                            subtitle = "管理重装系统时使用的 SSH 公钥",
                            onClick = onOpenSshKeys,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "操作日志",
                            subtitle = "查看系统与 API 操作日志",
                            onClick = onOpenLogs,
                        )
                    }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column {
                        MenuRow(
                            title = "文件下载",
                            subtitle = "下载站点提供的安装包与资料",
                            onClick = onOpenFiles,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "帮助中心",
                            subtitle = "常见问题与使用文档",
                            onClick = onOpenHelp,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "公告",
                            subtitle = "查看站点最新公告",
                            onClick = onOpenAnnouncements,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "新闻动态",
                            subtitle = "了解产品与行业资讯",
                            onClick = onOpenNews,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "意见反馈",
                            subtitle = "提交建议或使用中遇到的问题",
                            onClick = onOpenFeedback,
                        )
                        HorizontalDivider()
                        MenuRow(
                            title = "方案咨询",
                            subtitle = "咨询定制方案与商务合作",
                            onClick = onOpenConsult,
                        )
                    }
                }
            }
            item {
                OutlinedButton(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("退出登录") }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("退出登录") },
            text = { Text("确定要退出当前账号吗？") },
            confirmButton = {
                TextButton(onClick = {
                    showLogoutDialog = false
                    viewModel.logout()
                }) { Text("退出") }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun AccountHeaderCard(account: AccountDetail?, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        account?.username?.ifBlank { "未设置昵称" } ?: "-",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        account?.email?.ifBlank { "未绑定邮箱" } ?: "-",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (account != null && account.hasPhone) {
                        Text(
                            account.phoneDisplay,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                TextButton(onClick = onClick) { Text("编辑资料") }
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${account?.currencyPrefix ?: "¥"}${account?.credit ?: "0.00"}",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "可用余额",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "${account?.currencyPrefix ?: "¥"}${account?.totalCredit ?: "0.00"}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        "累计充值",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        formatTimestamp(account?.registerTime ?: 0),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "注册时间",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
        }
    }
}
