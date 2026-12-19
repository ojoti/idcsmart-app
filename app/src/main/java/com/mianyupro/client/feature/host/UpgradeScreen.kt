package com.mianyupro.client.feature.host

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.host.HostRepository
import com.mianyupro.client.core.host.UpgradeProduct
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import javax.inject.Inject

data class RecommendConfig(
    val id: Long,
    val name: String,
    val summary: String,
)

sealed interface UpgradeConfigState {
    data class Recommend(val options: List<RecommendConfig>) : UpgradeConfigState
    data class Custom(val defaultConfig: JsonObject, val summary: String) : UpgradeConfigState
}

data class UpgradeUiState(
    val loading: Boolean = true,
    val products: List<UpgradeProduct> = emptyList(),
    val selectedProductId: Long = 0,
    val configLoading: Boolean = false,
    val config: UpgradeConfigState? = null,
    val selectedRecommendId: Long = 0,
    val pricing: Boolean = false,
    val priceRows: List<Pair<String, String>> = emptyList(),
    val amount: String = "",
    val orderBody: JsonObject? = null,
    val ordering: Boolean = false,
    val createdOrderId: Long? = null,
    val message: String? = null,
)

@HiltViewModel
class UpgradeViewModel @Inject constructor(
    private val repository: HostRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(UpgradeUiState())
    val state: StateFlow<UpgradeUiState> = _state.asStateFlow()

    private var hostId: Long = 0

    fun load(id: Long) {
        hostId = id
        viewModelScope.launch {
            _state.update {
                UpgradeUiState(loading = true)
            }
            runCatching { repository.api().upgradeProducts(id) }
                .onSuccess { response ->
                    val products = response.data?.list.orEmpty()
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                loading = false,
                                products = products,
                                message = if (products.isEmpty()) "当前产品暂不支持升级 / 降级" else null,
                            )
                        }
                        products.firstOrNull()?.let { first -> selectProduct(first.id) }
                    } else {
                        _state.update {
                            it.copy(loading = false, message = response.msg.ifBlank { "加载失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = actionError(e)) }
                }
        }
    }

    fun selectProduct(productId: Long) {
        val current = _state.value
        if (current.selectedProductId == productId && current.config != null) return
        _state.update {
            it.copy(
                selectedProductId = productId,
                config = null,
                selectedRecommendId = 0,
                priceRows = emptyList(),
                amount = "",
                orderBody = null,
            )
        }
        loadConfig(productId)
    }

    fun selectRecommend(recommendId: Long) {
        val current = _state.value
        if (current.selectedRecommendId == recommendId) return
        _state.update { it.copy(selectedRecommendId = recommendId) }
        calculatePrice(
            productId = current.selectedProductId,
            configOptions = buildJsonObject { put("recommend_config_id", recommendId) },
        )
    }

    fun createOrder() {
        val body = _state.value.orderBody ?: return
        if (_state.value.ordering) return
        viewModelScope.launch {
            _state.update { it.copy(ordering = true) }
            runCatching { repository.api().upgradeOrder(hostId, body) }
                .onSuccess { response ->
                    val data = response.data
                    if (response.status == 200 && data != null && data.id > 0) {
                        _state.update { it.copy(ordering = false, createdOrderId = data.id) }
                    } else {
                        _state.update {
                            it.copy(ordering = false, message = response.msg.ifBlank { "创建订单失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(ordering = false, message = actionError(e)) }
                }
        }
    }

    fun consumeCreatedOrder() = _state.update { it.copy(createdOrderId = null) }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun loadConfig(productId: Long) {
        viewModelScope.launch {
            _state.update { it.copy(configLoading = true, pricing = false) }
            runCatching { repository.api().upgradeConfig(hostId, productId) }
                .onSuccess { response ->
                    val data = response.data
                    if (response.status != 200 || data == null) {
                        _state.update {
                            it.copy(
                                configLoading = false,
                                message = response.msg.ifBlank { "加载升级配置失败" },
                            )
                        }
                        return@onSuccess
                    }
                    val type = data.str("config_type")
                    val recommendArr = data["recommend_config"] as? JsonArray
                    if (type == "recommend" && recommendArr != null) {
                        val options = recommendArr.mapNotNull { el ->
                            (el as? JsonObject)?.let { parseRecommend(it) }
                        }
                        if (options.isEmpty()) {
                            _state.update {
                                it.copy(configLoading = false, message = "暂无可选的升级配置")
                            }
                            return@onSuccess
                        }
                        val firstId = options.first().id
                        _state.update {
                            it.copy(
                                configLoading = false,
                                config = UpgradeConfigState.Recommend(options),
                                selectedRecommendId = firstId,
                            )
                        }
                        calculatePrice(
                            productId = productId,
                            configOptions = buildJsonObject { put("recommend_config_id", firstId) },
                        )
                    } else {
                        val defaultConfig = data["default_config"] as? JsonObject ?: JsonObject(emptyMap())
                        _state.update {
                            it.copy(
                                configLoading = false,
                                config = UpgradeConfigState.Custom(
                                    defaultConfig = defaultConfig,
                                    summary = configSummary(defaultConfig),
                                ),
                            )
                        }
                        calculatePrice(productId = productId, configOptions = defaultConfig)
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(configLoading = false, message = actionError(e)) }
                }
        }
    }

    private fun calculatePrice(productId: Long, configOptions: JsonObject) {
        viewModelScope.launch {
            _state.update {
                it.copy(pricing = true, priceRows = emptyList(), amount = "", orderBody = null)
            }
            val body = buildJsonObject {
                put("product_id", productId)
                put("config_options", configOptions)
            }
            runCatching { repository.api().upgradePrice(hostId, body) }
                .onSuccess { response ->
                    val data = response.data
                    if (response.status == 200 && data != null) {
                        val rows = buildList {
                            data.str("base_price").takeIf { it.isNotBlank() }?.let {
                                add("升级后价格" to "¥$it")
                            }
                            data.str("price_difference").takeIf { it.isNotBlank() }?.let {
                                add("应付差价" to "¥$it")
                            }
                            data.str("renew_price").takeIf { it.isNotBlank() }?.let {
                                add("续费价格" to "¥$it")
                            }
                            data.str("renew_price_difference").takeIf { it.isNotBlank() }?.let {
                                add("续费差价" to "¥$it")
                            }
                            data.str("new_first_payment_amount").takeIf { it.isNotBlank() }?.let {
                                add("新首期费用" to "¥$it")
                            }
                            data.str("amount").takeIf { it.isNotBlank() }?.let {
                                add("订单金额" to "¥$it")
                            }
                        }
                        val amount = data.str("amount").ifBlank { data.str("price_difference") }
                        val finalOptions = data["config_options"] as? JsonObject ?: configOptions
                        _state.update {
                            it.copy(
                                pricing = false,
                                priceRows = rows,
                                amount = amount,
                                orderBody = buildJsonObject {
                                    put("product_id", productId)
                                    put("config_options", finalOptions)
                                },
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(pricing = false, message = response.msg.ifBlank { "价格计算失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(pricing = false, message = actionError(e)) }
                }
        }
    }

    private fun actionError(e: Throwable): String {
        val msg = e.message.orEmpty()
        val lower = msg.lowercase()
        val unavailable = listOf(
            "expected start of the object",
            "unexpected json token",
            "json input",
            "serializer",
            "jsondecoding",
            "use jsonreader.setlenient",
        ).any { lower.contains(it) }
        return if (unavailable) "该功能暂不可用（服务端未启用对应插件或路由）" else msg.ifBlank { "网络异常" }
    }
}

private fun JsonObject.str(key: String): String {
    val el = this[key] as? JsonPrimitive ?: return ""
    if (el is JsonNull) return ""
    return el.content
}

private fun configSummary(obj: JsonObject): String {
    val fields = listOf(
        "data_center_name" to "机房",
        "line_name" to "线路",
        "cpu" to "CPU",
        "memory" to "内存",
        "system_disk_size" to "系统盘",
        "data_disk_size" to "数据盘",
        "bw" to "带宽",
        "flow" to "流量",
        "peak_defence" to "防御",
        "ip_num" to "IP",
        "gpu_num" to "GPU",
        "ipv6_num" to "IPv6",
    )
    return fields.mapNotNull { (key, label) ->
        val value = obj.str(key)
        if (value.isBlank() || value == "0") null else "$label $value"
    }.joinToString(" / ")
}

private fun parseRecommend(obj: JsonObject): RecommendConfig? {
    val id = obj.str("id").toLongOrNull() ?: return null
    return RecommendConfig(
        id = id,
        name = obj.str("name"),
        summary = configSummary(obj),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpgradeScreen(
    hostId: Long,
    onBack: () -> Unit,
    onOrderCreated: (Long) -> Unit,
    viewModel: UpgradeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(hostId) { viewModel.load(hostId) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }
    LaunchedEffect(state.createdOrderId) {
        state.createdOrderId?.let {
            viewModel.consumeCreatedOrder()
            onOrderCreated(it)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("升级 / 降级") },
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
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) { CircularProgressIndicator() }
            return@Scaffold
        }
        if (state.products.isEmpty()) {
            Column(Modifier.padding(padding).padding(24.dp)) {
                Text("当前产品暂不支持升级 / 降级")
            }
            return@Scaffold
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("目标产品", style = MaterialTheme.typography.titleSmall)
                    state.products.forEach { product ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.selectProduct(product.id) }
                                .padding(vertical = 4.dp),
                        ) {
                            RadioButton(
                                selected = state.selectedProductId == product.id,
                                onClick = null,
                            )
                            Column(Modifier.weight(1f)) {
                                Text(
                                    product.name.ifBlank { "产品 #${product.id}" },
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                val sub = listOf(
                                    product.price.takeIf { it.isNotBlank() }?.let { "¥$it" }.orEmpty(),
                                    product.cycle,
                                ).filter { it.isNotBlank() }.joinToString(" / ")
                                if (sub.isNotBlank()) {
                                    Text(
                                        sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.configLoading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.padding(horizontal = 6.dp))
                    Text("正在加载升级配置…", style = MaterialTheme.typography.bodyMedium)
                }
            }

            when (val config = state.config) {
                is UpgradeConfigState.Recommend -> {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("选择配置", style = MaterialTheme.typography.titleSmall)
                            config.options.forEach { option ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { viewModel.selectRecommend(option.id) }
                                        .padding(vertical = 4.dp),
                                ) {
                                    RadioButton(
                                        selected = state.selectedRecommendId == option.id,
                                        onClick = null,
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            option.name.ifBlank { "配置 #${option.id}" },
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        if (option.summary.isNotBlank()) {
                                            Text(
                                                option.summary,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.secondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is UpgradeConfigState.Custom -> {
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("升级配置", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                config.summary.ifBlank { "将使用产品默认配置进行升级" },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }

                null -> {}
            }

            if (state.pricing) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.padding(horizontal = 6.dp))
                    Text("正在计算价格…", style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (state.priceRows.isNotEmpty() || state.amount.isNotBlank()) {
                Card(Modifier.fillMaxWidth()) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("费用明细", style = MaterialTheme.typography.titleSmall)
                        state.priceRows.forEach { (label, value) ->
                            Row(Modifier.fillMaxWidth()) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(value, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            Button(
                onClick = viewModel::createOrder,
                enabled = !state.ordering && !state.pricing && !state.configLoading &&
                    state.orderBody != null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(if (state.ordering) "正在创建订单…" else "创建升级订单")
            }
        }
    }
}
