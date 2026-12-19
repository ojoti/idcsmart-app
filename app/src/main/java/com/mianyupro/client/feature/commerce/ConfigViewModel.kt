package com.mianyupro.client.feature.commerce

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.commerce.AddCartRequest
import com.mianyupro.client.core.commerce.BillingCycle
import com.mianyupro.client.core.commerce.CommerceRepository
import com.mianyupro.client.core.commerce.ConfigCalcRequest
import com.mianyupro.client.core.commerce.ConfigOption
import com.mianyupro.client.core.commerce.ConfigPrice
import com.mianyupro.client.core.commerce.SettleProductRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

enum class ConfigFieldKind { SELECT, AREA, IMAGE, QUANTITY, TEXT }

data class ConfigChoice(val id: Long, val label: String, val hint: String = "")

data class ConfigFieldUi(
    val option: ConfigOption,
    val kind: ConfigFieldKind,
    val choices: List<ConfigChoice> = emptyList(),
    val selectedId: Long = 0,
    val text: String = "",
    val quantity: Int = 1,
    val minQuantity: Int = 1,
    val maxQuantity: Int = 9999,
    val unit: String = "",
)

data class ConfigUiState(
    val loading: Boolean = true,
    val calculating: Boolean = false,
    val productId: Long = 0,
    val productName: String = "",
    val description: String = "",
    val fields: List<ConfigFieldUi> = emptyList(),
    val cycles: List<BillingCycle> = emptyList(),
    val cycle: String = "monthly",
    val price: ConfigPrice? = null,
    val qty: Int = 1,
    val message: String? = null,
    val createdOrderId: Long? = null,
    val addedToCart: Boolean = false,
)

@HiltViewModel
class ConfigViewModel @Inject constructor(
    private val repository: CommerceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ConfigUiState())
    val state: StateFlow<ConfigUiState> = _state.asStateFlow()

    private var calcJob: Job? = null
    private var productId: Long = 0

    fun load(id: Long) {
        if (productId == id && _state.value.fields.isNotEmpty()) return
        productId = id
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null) }
            runCatching { repository.api().resellerOrderPage(id) }
                .onSuccess { page ->
                    val product = page.product
                    if (product == null) {
                        _state.update { it.copy(loading = false, message = "该商品暂不支持原生配置") }
                        return@onSuccess
                    }
                    val images = if (page.option.any { it.optionType == 5 }) {
                        loadImages(id)
                    } else {
                        emptyList()
                    }
                    val fields = page.option.mapNotNull { buildField(it, images) }
                    val cycles = product.cycle.ifEmpty {
                        listOf(BillingCycle("monthly", "月"), BillingCycle("annually", "年"))
                    }
                    _state.update {
                        it.copy(
                            loading = false,
                            productId = id,
                            productName = product.name,
                            description = product.description,
                            fields = fields,
                            cycles = cycles,
                            cycle = cycles.first().billingcycle,
                        )
                    }
                    recalc()
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun selectChoice(index: Int, id: Long) = updateField(index) { it.copy(selectedId = id) }

    fun setQuantity(index: Int, value: Int) = updateField(index) {
        it.copy(quantity = value.coerceIn(it.minQuantity, it.maxQuantity))
    }

    fun setText(index: Int, value: String) = updateField(index) { it.copy(text = value) }

    fun setCycle(cycle: String) {
        _state.update { it.copy(cycle = cycle) }
        recalc()
    }

    fun setOrderQty(qty: Int) = _state.update { it.copy(qty = qty.coerceIn(1, 99)) }

    fun addToCart() {
        val s = _state.value
        if (s.fields.any { it.kind == ConfigFieldKind.TEXT && it.text.isBlank() && it.option.optionType != 19 }) {
            // 允许文本类留空，交由服务端校验
        }
        viewModelScope.launch {
            _state.update { it.copy(calculating = true) }
            runCatching {
                repository.api().addCart(
                    AddCartRequest(
                        productId = s.productId,
                        configOptions = buildConfigOptions(),
                        qty = s.qty,
                    ),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update { it.copy(calculating = false, addedToCart = true) }
                } else {
                    _state.update {
                        it.copy(calculating = false, message = response.msg.ifBlank { "加入购物车失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(calculating = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun buyNow() {
        val s = _state.value
        viewModelScope.launch {
            _state.update { it.copy(calculating = true) }
            runCatching {
                repository.api().settleProduct(
                    SettleProductRequest(
                        productId = s.productId,
                        configOptions = buildConfigOptions(),
                        qty = s.qty,
                    ),
                )
            }.onSuccess { response ->
                val orderId = response.data?.orderId ?: 0
                if (response.status == 200 && orderId > 0) {
                    _state.update { it.copy(calculating = false, createdOrderId = orderId) }
                } else {
                    _state.update {
                        it.copy(calculating = false, message = response.msg.ifBlank { "下单失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(calculating = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun consumeAdded() = _state.update { it.copy(addedToCart = false) }
    fun consumeOrder() = _state.update { it.copy(createdOrderId = null) }
    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun updateField(index: Int, transform: (ConfigFieldUi) -> ConfigFieldUi) {
        _state.update { state ->
            state.copy(
                fields = state.fields.mapIndexed { i, field ->
                    if (i == index) transform(field) else field
                },
            )
        }
        recalc()
    }

    private fun recalc() {
        calcJob?.cancel()
        calcJob = viewModelScope.launch {
            delay(250)
            val s = _state.value
            if (s.productId == 0L) return@launch
            _state.update { it.copy(calculating = true) }
            runCatching {
                repository.api().calculateConfig(
                    s.productId,
                    ConfigCalcRequest(
                        productId = s.productId,
                        configOptions = buildConfigOptions(),
                        qty = s.qty,
                    ),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update { it.copy(calculating = false, price = response.data) }
                } else {
                    _state.update {
                        it.copy(calculating = false, message = response.msg.ifBlank { "计价失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(calculating = false, message = e.message) }
            }
        }
    }

    private fun buildConfigOptions(): JsonObject {
        val s = _state.value
        val config = buildJsonObject {
            for (field in s.fields) {
                when (field.kind) {
                    ConfigFieldKind.SELECT,
                    ConfigFieldKind.AREA,
                    -> if (field.selectedId > 0) {
                        put(field.option.id.toString(), JsonPrimitive(field.selectedId))
                    }

                    ConfigFieldKind.IMAGE -> if (field.selectedId > 0) {
                        put(field.option.id.toString(), JsonPrimitive(field.selectedId))
                    }

                    ConfigFieldKind.QUANTITY ->
                        put(field.option.id.toString(), JsonPrimitive(field.quantity))

                    ConfigFieldKind.TEXT -> if (field.text.isNotBlank()) {
                        put(field.option.id.toString(), JsonPrimitive(field.text))
                    }
                }
            }
            put("cycle", JsonPrimitive(s.cycle))
        }
        return buildJsonObject {
            put("configoption", config)
            put("cycle", JsonPrimitive(s.cycle))
        }
    }

    private fun buildField(option: ConfigOption, images: List<ConfigChoice>): ConfigFieldUi? {
        val type = option.optionType
        return when {
            type == 12 -> {
                val choices = option.sub.flatMap { sub ->
                    sub.area.map { area ->
                        ConfigChoice(
                            id = area.id,
                            label = sub.optionName + if (area.areaZh.isNotBlank()) " " + area.areaZh else "",
                            hint = sub.showPricing,
                        )
                    }
                }
                if (choices.isEmpty()) return null
                ConfigFieldUi(
                    option = option,
                    kind = ConfigFieldKind.AREA,
                    choices = choices,
                    selectedId = choices.first().id,
                )
            }

            type == 5 -> {
                val choices = images.ifEmpty { listOf(ConfigChoice(0, "默认系统", "")) }
                ConfigFieldUi(
                    option = option,
                    kind = ConfigFieldKind.IMAGE,
                    choices = choices,
                    selectedId = choices.first().id,
                )
            }

            type in setOf(1, 2, 6, 8, 10, 13) -> {
                val choices = option.sub.map {
                    ConfigChoice(it.id, it.optionName, it.showPricing)
                }
                if (choices.isEmpty()) return null
                ConfigFieldUi(
                    option = option,
                    kind = ConfigFieldKind.SELECT,
                    choices = choices,
                    selectedId = choices.first().id,
                )
            }

            type in setOf(11, 14, 15, 19) -> {
                val sub = option.sub.firstOrNull()
                val min = maxOf(option.qtyMinimum, sub?.qtyMinimum ?: 0).toInt().coerceAtLeast(0)
                val max = maxOf(option.qtyMaximum, sub?.qtyMaximum ?: 0).toInt()
                ConfigFieldUi(
                    option = option,
                    kind = ConfigFieldKind.QUANTITY,
                    quantity = min.coerceAtLeast(if (min == 0) 0 else min),
                    minQuantity = min,
                    maxQuantity = if (max > 0) max else 9999,
                    unit = option.unit,
                    selectedId = sub?.id ?: 0,
                )
            }

            type in setOf(3, 4, 7, 9, 16, 17, 18) ->
                ConfigFieldUi(option = option, kind = ConfigFieldKind.TEXT)

            else -> null
        }
    }

    private suspend fun loadImages(productId: Long): List<ConfigChoice> {
        return runCatching {
            val element = repository.api().resellerImages(productId)
            collectImages(element)
        }.getOrDefault(emptyList())
    }

    private fun collectImages(element: JsonElement): List<ConfigChoice> {
        val result = linkedMapOf<Long, ConfigChoice>()
        fun walk(e: JsonElement) {
            when (e) {
                is JsonObject -> {
                    val images = e["image"]
                    if (images is JsonArray) {
                        for (item in images) {
                            if (item is JsonObject) {
                                val id = item["id"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
                                val name = item["name"]?.jsonPrimitive?.contentOrNull
                                    ?: item["option_name"]?.jsonPrimitive?.contentOrNull
                                if (id != null && name != null) {
                                    result[id] = ConfigChoice(id, name)
                                }
                            }
                        }
                    }
                    e.values.forEach(::walk)
                }

                is JsonArray -> e.forEach(::walk)
                else -> Unit
            }
        }
        walk(element)
        return result.values.toList()
    }
}