package com.mianyupro.client.feature.commerce

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.commerce.AddCartRequest
import com.mianyupro.client.core.commerce.BillingCycle
import com.mianyupro.client.core.commerce.CommerceRepository
import com.mianyupro.client.core.commerce.ConfigCalcRequest
import com.mianyupro.client.core.commerce.ConfigOption
import com.mianyupro.client.core.commerce.ConfigPrice
import com.mianyupro.client.core.commerce.PromoCodeApplyRequest
import com.mianyupro.client.core.commerce.SelfDefinedField
import com.mianyupro.client.core.commerce.SettleProductRequest
import com.mianyupro.client.core.commerce.promoUnitAmount
import com.mianyupro.client.core.plugin.pluginActionError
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
    val selfFields: List<SelfDefinedField> = emptyList(),
    val selfValues: Map<Long, String> = emptyMap(),
    val promoInput: String = "",
    val promoCode: String = "",
    val applyingPromo: Boolean = false,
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
        if (productId == id && _state.value.productId == id) return
        productId = id
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = true,
                    message = null,
                    selfFields = emptyList(),
                    selfValues = emptyMap(),
                    promoInput = "",
                    promoCode = "",
                    applyingPromo = false,
                )
            }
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
                    val selfFields = loadSelfFields(id)
                    _state.update {
                        it.copy(
                            loading = false,
                            productId = id,
                            productName = product.name,
                            description = product.description,
                            fields = fields,
                            selfFields = selfFields,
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

    fun setOrderQty(qty: Int) {
        _state.update { it.copy(qty = qty.coerceIn(1, 99)) }
        recalc()
    }

    fun setSelfValue(id: Long, value: String) = _state.update {
        it.copy(selfValues = it.selfValues + (id to value))
    }

    fun setPromoInput(value: String) = _state.update { it.copy(promoInput = value) }

    fun applyPromo() {
        val s = _state.value
        val code = s.promoInput.trim()
        if (code.isEmpty()) {
            _state.update { it.copy(message = "请输入优惠码") }
            return
        }
        if (s.applyingPromo) return
        val price = s.price
        if (price == null) {
            _state.update { it.copy(message = "价格计算中，请稍后再试") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(applyingPromo = true) }
            runCatching {
                repository.api().applyPromoCode(
                    PromoCodeApplyRequest(
                        scene = "new",
                        promoCode = code,
                        productId = s.productId,
                        qty = s.qty,
                        amount = promoUnitAmount(price.price, s.qty),
                        billingCycleTime = price.duration,
                    ),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update {
                        it.copy(
                            applyingPromo = false,
                            promoCode = code,
                            promoInput = "",
                            message = "优惠码已应用，优惠 ¥${response.data?.discount ?: "0.00"}",
                        )
                    }
                    recalc()
                } else {
                    _state.update {
                        it.copy(
                            applyingPromo = false,
                            message = response.msg.ifBlank { "优惠码不可用" },
                        )
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(applyingPromo = false, message = pluginActionError(e)) }
            }
        }
    }

    fun removePromo() {
        if (_state.value.promoCode.isBlank()) return
        _state.update { it.copy(promoCode = "", promoInput = "") }
        recalc()
    }

    fun addToCart() {
        val s = _state.value
        validateSelfFields()?.let { error ->
            _state.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(calculating = true) }
            runCatching {
                repository.api().addCart(
                    AddCartRequest(
                        productId = s.productId,
                        configOptions = buildConfigOptions(),
                        qty = s.qty,
                        customfield = buildCustomField(),
                        selfDefinedField = buildSelfDefinedField(),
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
        validateSelfFields()?.let { error ->
            _state.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(calculating = true) }
            runCatching {
                repository.api().settleProduct(
                    SettleProductRequest(
                        productId = s.productId,
                        configOptions = buildConfigOptions(),
                        qty = s.qty,
                        customfield = buildCustomField(),
                        selfDefinedField = buildSelfDefinedField(),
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
                        configOptions = buildConfigOptions(includePromo = true),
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

    private fun buildConfigOptions(includePromo: Boolean = false): JsonObject {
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
            if (includePromo && s.promoCode.isNotBlank()) {
                put("promo_code", JsonPrimitive(s.promoCode))
            }
        }
    }

    /** 优惠码只放在 customfield 中随下单/加入购物车提交，由服务端 afterOrderCreate 计算抵扣 */
    private fun buildCustomField(): JsonObject = buildJsonObject {
        val code = _state.value.promoCode
        if (code.isNotBlank()) put("promo_code", JsonPrimitive(code))
    }

    private fun buildSelfDefinedField(): JsonObject {
        val s = _state.value
        return buildJsonObject {
            for (field in s.selfFields) {
                if (field.isExplain) continue
                val value = s.selfValues[field.id].orEmpty()
                when (field.fieldType) {
                    "tickbox" -> put(field.id.toString(), JsonPrimitive(if (value == "1") "1" else "0"))
                    else -> put(field.id.toString(), JsonPrimitive(value))
                }
            }
        }
    }

    private fun validateSelfFields(): String? {
        val s = _state.value
        for (field in s.selfFields) {
            if (field.isExplain) continue
            val value = s.selfValues[field.id].orEmpty()
            when (field.fieldType) {
                "tickbox" -> if (field.required && value != "1") {
                    return "请勾选「${field.fieldName}」"
                }

                "dropdown" -> if (value.isBlank()) {
                    if (field.required) return "请选择「${field.fieldName}」"
                }

                else -> if (value.isBlank() && field.required) {
                    return "请输入「${field.fieldName}」"
                }
            }
        }
        return null
    }

    private suspend fun loadSelfFields(productId: Long): List<SelfDefinedField> =
        runCatching { repository.api().selfDefinedFields(productId) }
            .getOrNull()
            ?.takeIf { it.status == 200 }
            ?.data?.data.orEmpty()
            .filter { it.id > 0 }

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