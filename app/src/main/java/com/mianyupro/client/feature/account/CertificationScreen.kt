package com.mianyupro.client.feature.account

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.plugin.CertCompanyInfo
import com.mianyupro.client.core.plugin.CertPersonInfo
import com.mianyupro.client.core.plugin.CertificationInfo
import com.mianyupro.client.core.ui.formatTimestamp
import com.mianyupro.client.core.web.WebViewActivity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificationScreen(
    onBack: () -> Unit,
    onStartForm: (String) -> Unit,
    viewModel: CertificationViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }

    val webLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { viewModel.onAuthReturn() }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.html) {
        state.html?.let { html ->
            viewModel.consumeHtml()
            webLauncher.launch(WebViewActivity.newIntent(context as Activity, viewModel.baseUrl(), html))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("实名认证") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::load, enabled = !state.loading) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.loading && state.info == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        val info = state.info
        if (info == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "暂无法获取实名认证信息",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            return@Scaffold
        }
        if (!info.open) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "站点尚未开启实名认证",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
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
            if (info.cannotBuyWhenUncertified) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    ),
                    glassTint = MaterialTheme.colorScheme.tertiaryContainer,
                ) {
                    Text(
                        "站点要求完成实名认证后才能购买产品，请先完成实名认证。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            val personStatus = info.person?.statusValue ?: 0
            val companyStatus = info.company?.statusValue ?: 0
            PersonCertCard(
                info = info,
                status = personStatus,
                continuing = state.continuing,
                onStart = { onStartForm("person") },
                onContinue = viewModel::continueAuth,
            )
            CompanyCertCard(
                info = info,
                personStatus = personStatus,
                status = companyStatus,
                continuing = state.continuing,
                onStart = { onStartForm("company") },
                onContinue = viewModel::continueAuth,
            )
        }
    }
}

@Composable
private fun PersonCertCard(
    info: CertificationInfo,
    status: Int,
    continuing: Boolean,
    onStart: () -> Unit,
    onContinue: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "个人实名认证",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                CertStatusBadge(status)
            }
            val person = info.person
            if (person != null && status > 0) {
                PersonInfoRows(person, info, status)
            }
            CertStatusActions(
                status = status,
                continuing = continuing,
                onStart = onStart,
                onContinue = onContinue,
            )
        }
    }
}

@Composable
private fun PersonInfoRows(person: CertPersonInfo, info: CertificationInfo, status: Int) {
    if (person.cardName.isNotBlank()) CertInfoRow("姓名", person.cardName)
    if (person.cardNumber.isNotBlank()) CertInfoRow("证件号码", person.cardNumber)
    if (person.createTime > 0) CertInfoRow("认证时间", formatTimestamp(person.createTime))
    if (info.showCertifyIdFlag && person.certifyId.isNotBlank()) {
        CertInfoRow("认证编号", person.certifyId)
    }
    if (status == 2 && person.authFail.isNotBlank()) {
        CertInfoRow("失败原因", person.authFail, MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun CompanyCertCard(
    info: CertificationInfo,
    personStatus: Int,
    status: Int,
    continuing: Boolean,
    onStart: () -> Unit,
    onContinue: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "企业实名认证",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                CertStatusBadge(status)
            }
            when {
                !info.companyOpen -> {
                    Text(
                        "站点未开启企业认证。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                info.needPerson && personStatus != 1 && status != 1 -> {
                    Text(
                        "请先完成个人实名认证后再进行企业认证。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                else -> {
                    val company = info.company
                    if (company != null && status > 0) {
                        CompanyInfoRows(company, info, status)
                    }
                    CertStatusActions(
                        status = status,
                        continuing = continuing,
                        onStart = onStart,
                        onContinue = onContinue,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompanyInfoRows(company: CertCompanyInfo, info: CertificationInfo, status: Int) {
    val name = company.certificationCompany.ifBlank { company.company }
    if (name.isNotBlank()) CertInfoRow("企业名称", name)
    if (company.companyOrganCode.isNotBlank()) {
        CertInfoRow("统一社会信用代码", company.companyOrganCode)
    }
    if (company.cardName.isNotBlank()) CertInfoRow("法人姓名", company.cardName)
    if (company.createTime > 0) CertInfoRow("认证时间", formatTimestamp(company.createTime))
    if (info.showCertifyIdFlag && company.certifyId.isNotBlank()) {
        CertInfoRow("认证编号", company.certifyId)
    }
    if (status == 2 && company.authFail.isNotBlank()) {
        CertInfoRow("失败原因", company.authFail, MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun CertStatusBadge(status: Int) {
    val (label, color) = when (status) {
        1 -> "已认证" to MaterialTheme.colorScheme.primary
        2 -> "未通过" to MaterialTheme.colorScheme.error
        3 -> "待审核" to MaterialTheme.colorScheme.tertiary
        4 -> "已提交资料" to MaterialTheme.colorScheme.tertiary
        else -> "未认证" to MaterialTheme.colorScheme.secondary
    }
    Text(
        label,
        style = MaterialTheme.typography.bodySmall,
        color = color,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun CertStatusActions(
    status: Int,
    continuing: Boolean,
    onStart: () -> Unit,
    onContinue: () -> Unit,
) {
    when (status) {
        0 -> Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("立即认证") }

        2 -> Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("重新认证") }

        4 -> {
            Button(
                onClick = onContinue,
                enabled = !continuing,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (continuing) "处理中..." else "继续验证") }
            TextButton(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("重新提交资料") }
        }

        3 -> Text(
            "资料审核中，请耐心等待",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.secondary,
        )
    }
}

@Composable
private fun CertInfoRow(label: String, value: String, valueColor: Color = Color.Unspecified) {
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
