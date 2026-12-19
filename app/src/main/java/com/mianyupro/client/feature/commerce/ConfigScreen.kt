package com.mianyupro.client.feature.commerce

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(
    productId: Long,
    onBack: () -> Unit,
    onOrderCreated: (Long) -> Unit,
    onAddedToCart: () -> Unit,
    viewModel: ConfigViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var dialogIndex by remember { mutableStateOf<Int?>(null) }
    var selfDropdownId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(productId) { viewModel.load(productId) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.createdOrderId) {
        state.createdOrderId?.let {
            viewModel.consumeOrder()
            onOrderCreated(it)
        }
    }
    LaunchedEffect(state.addedToCart) {
        if (state.addedToCart) {
            viewModel.consumeAdded()
            onAddedToCart()
        }
    }

    Scaffold(
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text(state.productName.ifBlank { "配置" }) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            if (!state.loading && state.productId > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = viewModel::addToCart,
                        enabled = !state.calculating,
                        modifier = Modifier.weight(1f),
                    ) { Text("加入购物车") }
                    Button(
                        onClick = viewModel::buyNow,
                        enabled = !state.calculating,
                        modifier = Modifier.weight(1f),
                    ) { Text("立即购买") }
                }
            }
        },
    ) { padding ->
        if (state.loading) {
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            state.fields.forEachIndexed { index, field ->
                when (field.kind) {
                    ConfigFieldKind.SELECT,
                    ConfigFieldKind.AREA,
                    ConfigFieldKind.IMAGE,
                    -> {
                        val selected = field.choices.firstOrNull { it.id == field.selectedId }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { dialogIndex = index }
                                .padding(vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                field.option.optionName,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                selected?.label ?: "请选择",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (field.option.description.isNotBlank()) {
                            Text(
                                field.option.description,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }

                    ConfigFieldKind.QUANTITY -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                field.option.optionName,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { viewModel.setQuantity(index, field.quantity - 1) },
                                enabled = field.quantity > field.minQuantity,
                            ) { Icon(Icons.Filled.Remove, contentDescription = "减少") }
                            Text("${field.quantity}${field.unit}")
                            IconButton(
                                onClick = { viewModel.setQuantity(index, field.quantity + 1) },
                                enabled = field.quantity < field.maxQuantity,
                            ) { Icon(Icons.Filled.Add, contentDescription = "增加") }
                        }
                        Text(
                            "范围 ${field.minQuantity}-${field.maxQuantity}${field.unit}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }

                    ConfigFieldKind.TEXT -> {
                        OutlinedTextField(
                            value = field.text,
                            onValueChange = { viewModel.setText(index, it) },
                            label = { Text(field.option.optionName) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                        )
                    }
                }
            }

            if (state.selfFields.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                state.selfFields.forEach { field ->
                    when (field.fieldType) {
                        "explain" -> Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                        ) {
                            if (field.fieldName.isNotBlank()) {
                                Text(field.fieldName, style = MaterialTheme.typography.bodyLarge)
                            }
                            if (field.description.isNotBlank()) {
                                Text(
                                    field.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                )
                            }
                            if (field.explainContent.isNotBlank()) {
                                Text(field.explainContent, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        "tickbox" -> {
                            val checked = state.selfValues[field.id] == "1"
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.setSelfValue(field.id, if (checked) "0" else "1") }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        viewModel.setSelfValue(field.id, if (it) "1" else "0")
                                    },
                                )
                                Column {
                                    Text(
                                        field.fieldName + if (field.required) " *" else "",
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                    if (field.description.isNotBlank()) {
                                        Text(
                                            field.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                            }
                        }

                        "dropdown" -> {
                            val selected = state.selfValues[field.id].orEmpty()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selfDropdownId = field.id }
                                    .padding(vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    field.fieldName + if (field.required) " *" else "",
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    selected.ifBlank { "请选择" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (field.description.isNotBlank()) {
                                Text(field.description, style = MaterialTheme.typography.bodySmall)
                            }
                        }

                        else -> {
                            val isPassword = field.fieldType == "password"
                            val isMultiline = field.fieldType == "textarea"
                            OutlinedTextField(
                                value = state.selfValues[field.id].orEmpty(),
                                onValueChange = { viewModel.setSelfValue(field.id, it) },
                                label = { Text(field.fieldName + if (field.required) " *" else "") },
                                supportingText = if (field.description.isNotBlank()) {
                                    { Text(field.description) }
                                } else {
                                    null
                                },
                                singleLine = !isMultiline,
                                minLines = if (isMultiline) 3 else 1,
                                visualTransformation = if (isPassword) {
                                    PasswordVisualTransformation()
                                } else {
                                    VisualTransformation.None
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = if (field.fieldType == "link") {
                                        KeyboardType.Uri
                                    } else {
                                        KeyboardType.Text
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("购买周期", style = MaterialTheme.typography.bodyLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.cycles.forEach { cycle ->
                    FilterChip(
                        selected = state.cycle == cycle.billingcycle,
                        onClick = { viewModel.setCycle(cycle.billingcycle) },
                        label = { Text(cycle.nameZh.ifBlank { cycle.billingcycle }) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text("优惠码", style = MaterialTheme.typography.bodyLarge)
            if (state.promoCode.isNotBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "已使用：${state.promoCode}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = viewModel::removePromo) { Text("移除") }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = state.promoInput,
                        onValueChange = viewModel::setPromoInput,
                        label = { Text("输入优惠码") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = viewModel::applyPromo,
                        enabled = !state.applyingPromo && state.promoInput.isNotBlank(),
                    ) { Text(if (state.applyingPromo) "验证中…" else "应用") }
                }
            }

            Spacer(Modifier.height(12.dp))
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("合计", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.weight(1f))
                        if (state.calculating) {
                            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                        } else {
                            Text(
                                "¥${state.price?.priceTotal ?: "--"}",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    val promoDiscount = state.price?.pricePromoCodeDiscount
                    if (!promoDiscount.isNullOrBlank() && promoDiscount != "0" && promoDiscount != "0.00") {
                        Spacer(Modifier.height(4.dp))
                        Row {
                            Text(
                                "优惠码抵扣",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                "-¥$promoDiscount",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    state.price?.preview?.forEach { item ->
                        if (item.price != "0" && item.price != "0.00") {
                            Spacer(Modifier.height(4.dp))
                            Row {
                                Text(
                                    "${item.name}: ${item.value}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Text("¥${item.price}", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    dialogIndex?.let { index ->
        val field = state.fields.getOrNull(index)
        if (field != null) {
            AlertDialog(
                onDismissRequest = { dialogIndex = null },
                title = { Text(field.option.optionName) },
                text = {
                    Column(Modifier.verticalScroll(rememberScrollState())) {
                        field.choices.forEach { choice ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.selectChoice(index, choice.id)
                                        dialogIndex = null
                                    }
                                    .padding(vertical = 6.dp),
                            ) {
                                RadioButton(
                                    selected = field.selectedId == choice.id,
                                    onClick = {
                                        viewModel.selectChoice(index, choice.id)
                                        dialogIndex = null
                                    },
                                )
                                Column {
                                    Text(choice.label)
                                    if (choice.hint.isNotBlank()) {
                                        Text(
                                            choice.hint,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { dialogIndex = null }) { Text("关闭") }
                },
            )
        }
        selfDropdownId?.let { fieldId ->
            val field = state.selfFields.firstOrNull { it.id == fieldId }
            if (field != null) {
                val options = field.options
                val selected = state.selfValues[fieldId].orEmpty()
                AlertDialog(
                    onDismissRequest = { selfDropdownId = null },
                    title = { Text(field.fieldName) },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            options.forEach { option ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            viewModel.setSelfValue(fieldId, option)
                                            selfDropdownId = null
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(
                                        selected = option == selected,
                                        onClick = {
                                            viewModel.setSelfValue(fieldId, option)
                                            selfDropdownId = null
                                        },
                                    )
                                    Text(option, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { selfDropdownId = null }) { Text("关闭") }
                    },
                )
            }
        }
    }
}