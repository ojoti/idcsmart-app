package com.mianyupro.client.feature.account

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.plugin.CertCustomField

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificationFormScreen(
    type: String,
    onBack: () -> Unit,
    onSubmitted: () -> Unit,
    onGoPay: (Long) -> Unit,
    viewModel: CertificationViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var pickSlot by remember { mutableStateOf<String?>(null) }
    var showCardTypeDialog by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val slot = pickSlot
        pickSlot = null
        if (uri != null && slot != null) viewModel.uploadFile(slot, uri)
    }

    fun launchPicker(slot: String, accept: String) {
        if (state.uploadingSlot != null) return
        pickSlot = slot
        picker.launch(accept)
    }

    LaunchedEffect(type) { viewModel.openForm(type) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.submitted) {
        if (state.submitted) {
            viewModel.consumeSubmitted()
            onSubmitted()
        }
    }
    LaunchedEffect(state.payOrderId) {
        state.payOrderId?.let { id ->
            viewModel.consumePayOrder()
            onGoPay(id)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (type == "company") "企业实名认证" else "个人实名认证") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (state.formLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }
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
            if (state.step == 0) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("选择认证方式", style = MaterialTheme.typography.titleSmall)
                        if (state.plugins.isEmpty()) {
                            Text(
                                "暂无可用的实名认证接口",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        } else {
                            state.plugins.forEach { plugin ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.selectPlugin(plugin.name) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = state.pluginName == plugin.name,
                                        onClick = null,
                                    )
                                    Text(
                                        plugin.title.ifBlank { plugin.name },
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                            Text(
                                "部分认证接口按次收费，下一步将校验认证订单与费用；提交资料后按接口要求完成实名验证。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                        Button(
                            onClick = viewModel::proceed,
                            enabled = state.pluginName.isNotBlank() && !state.proceeding,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text(if (state.proceeding) "处理中..." else "下一步") }
                    }
                }
            } else {
                val pluginTitle = state.plugins.firstOrNull { it.name == state.pluginName }
                    ?.title?.ifBlank { state.pluginName } ?: state.pluginName
                Card(Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "认证方式",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                            Text(
                                pluginTitle.ifBlank { "-" },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        TextButton(onClick = viewModel::backToSelect) { Text("更换") }
                    }
                }

                if (type == "company") {
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("企业资料", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(
                                value = state.company,
                                onValueChange = viewModel::setCompany,
                                label = { Text("企业名称") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.companyOrganCode,
                                onValueChange = viewModel::setCompanyOrganCode,
                                label = { Text("统一社会信用代码") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (state.info?.authTemplate == true) {
                                Text("认证身份", style = MaterialTheme.typography.labelLarge)
                                listOf(
                                    1 to ("法人" to "由法定代表人本人办理认证"),
                                    2 to ("法人代表" to "由授权委托人办理认证，需上传授权委托书"),
                                ).forEach { (value, labels) ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.setLegalPersonType(value) }
                                            .padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        RadioButton(
                                            selected = state.legalPersonType == value,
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
                                if (state.legalPersonType == 2) {
                                    UploadField(
                                        label = "授权委托书",
                                        buttonText = "上传授权委托书",
                                        value = state.uploads["auth_letter"],
                                        uploading = state.uploadingSlot == "auth_letter",
                                        uploadEnabled = state.uploadingSlot == null,
                                        onPick = { launchPicker("auth_letter", "*/*") },
                                        onRemove = { viewModel.removeUpload("auth_letter") },
                                    )
                                    val templateUrl = state.info?.authTemplateUrl.orEmpty()
                                    if (templateUrl.isNotBlank()) {
                                        TextButton(
                                            onClick = {
                                                val url = if (templateUrl.startsWith("http", ignoreCase = true)) {
                                                    templateUrl
                                                } else {
                                                    viewModel.baseUrl().trimEnd('/') + "/" +
                                                        templateUrl.trimStart('/')
                                                }
                                                runCatching {
                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                }
                                            },
                                        ) { Text("点击下载授权模板") }
                                    }
                                }
                            }
                            if (state.info?.uploadRequired == true) {
                                UploadField(
                                    label = "营业执照",
                                    buttonText = "上传营业执照",
                                    value = state.uploads["img_three"],
                                    uploading = state.uploadingSlot == "img_three",
                                    uploadEnabled = state.uploadingSlot == null,
                                    onPick = { launchPicker("img_three", "image/*") },
                                    onRemove = { viewModel.removeUpload("img_three") },
                                )
                            }
                        }
                    }
                } else {
                    Card(Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("个人资料", style = MaterialTheme.typography.titleSmall)
                            OutlinedTextField(
                                value = state.cardName,
                                onValueChange = viewModel::setCardName,
                                label = { Text("姓名") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            PickerField(
                                label = "证件类型",
                                value = cardTypeLabel(state.cardType),
                                onClick = { showCardTypeDialog = true },
                            )
                            OutlinedTextField(
                                value = state.cardNumber,
                                onValueChange = viewModel::setCardNumber,
                                label = { Text("证件号码") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = state.phone,
                                onValueChange = viewModel::setPhone,
                                label = { Text("手机号（选填）") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (state.info?.uploadRequired == true) {
                                UploadField(
                                    label = "身份证人像页",
                                    buttonText = "上传身份证人像页",
                                    value = state.uploads["img_one"],
                                    uploading = state.uploadingSlot == "img_one",
                                    uploadEnabled = state.uploadingSlot == null,
                                    onPick = { launchPicker("img_one", "image/*") },
                                    onRemove = { viewModel.removeUpload("img_one") },
                                )
                                UploadField(
                                    label = "身份证国徽页",
                                    buttonText = "上传身份证国徽页",
                                    value = state.uploads["img_two"],
                                    uploading = state.uploadingSlot == "img_two",
                                    uploadEnabled = state.uploadingSlot == null,
                                    onPick = { launchPicker("img_two", "image/*") },
                                    onRemove = { viewModel.removeUpload("img_two") },
                                )
                            }
                        }
                    }
                }

                CustomFieldsSection(state = state, viewModel = viewModel, launchPicker = ::launchPicker)

                Button(
                    onClick = viewModel::submit,
                    enabled = !state.submitting && state.uploadingSlot == null,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (state.submitting) "提交中..." else "提交认证") }
            }
        }
    }

    if (showCardTypeDialog) {
        AlertDialog(
            onDismissRequest = { showCardTypeDialog = false },
            title = { Text("证件类型") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    (1..8).forEach { id ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setCardType(id)
                                    showCardTypeDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = state.cardType == id, onClick = null)
                            Text(cardTypeLabel(id), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCardTypeDialog = false }) { Text("取消") }
            },
        )
    }
}

@Composable
private fun PickerField(label: String, value: String, onClick: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
            Text(value.ifBlank { "请选择" }, modifier = Modifier.weight(1f))
            Text("选择")
        }
    }
}

@Composable
private fun UploadField(
    label: String,
    buttonText: String,
    value: String?,
    uploading: Boolean,
    uploadEnabled: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        if (!value.isNullOrBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    value.substringAfterLast("^", value),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRemove, enabled = !uploading) { Text("移除") }
                TextButton(onClick = onPick, enabled = uploadEnabled) { Text("重新选择") }
            }
        } else {
            OutlinedButton(
                onClick = onPick,
                enabled = uploadEnabled,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (uploading) "上传中..." else buttonText) }
        }
    }
}

@Composable
private fun CustomFieldsSection(
    state: CertificationUiState,
    viewModel: CertificationViewModel,
    launchPicker: (String, String) -> Unit,
) {
    if (state.customFields.isEmpty()) return
    var selectField by remember { mutableStateOf<CertCustomField?>(null) }
    Card(Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("其他资料", style = MaterialTheme.typography.titleSmall)
            state.customFields.forEach { field ->
                val label = field.title + if (field.requiredFlag) " *" else ""
                when (field.type) {
                    "select" -> {
                        val current = state.customValues[field.field].orEmpty()
                        val labelText = field.optionPairs.firstOrNull { it.first == current }?.second ?: current
                        PickerField(
                            label = label,
                            value = labelText.ifBlank { "请选择" },
                            onClick = { selectField = field },
                        )
                    }

                    "file" -> {
                        val slot = "custom:${field.field}"
                        val value = state.customValues[field.field].orEmpty()
                        UploadField(
                            label = label,
                            buttonText = "上传${field.title}",
                            value = value.takeIf { it.isNotBlank() },
                            uploading = state.uploadingSlot == slot,
                            uploadEnabled = state.uploadingSlot == null,
                            onPick = { launchPicker(slot, "*/*") },
                            onRemove = { viewModel.removeUpload(slot) },
                        )
                    }

                    else -> {
                        OutlinedTextField(
                            value = state.customValues[field.field].orEmpty(),
                            onValueChange = { viewModel.setCustomValue(field.field, it) },
                            label = { Text(label) },
                            supportingText = if (field.tip.isNotBlank()) {
                                { Text(field.tip) }
                            } else {
                                null
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
    selectField?.let { field ->
        AlertDialog(
            onDismissRequest = { selectField = null },
            title = { Text(field.title.ifBlank { "请选择" }) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    field.optionPairs.forEach { (key, name) ->
                        val selected = state.customValues[field.field].orEmpty() == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setCustomValue(field.field, key)
                                    selectField = null
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Text(
                                name.ifBlank { key },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectField = null }) { Text("取消") }
            },
        )
    }
}

private fun cardTypeLabel(type: Int): String = when (type) {
    1 -> "身份证"
    2 -> "港澳通行证"
    3 -> "台湾通行证"
    4 -> "港澳居住证"
    5 -> "台湾居住证"
    6 -> "海外护照"
    7 -> "中国以外驾照"
    8 -> "其他"
    else -> "其他"
}
