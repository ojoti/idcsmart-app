package com.mianyupro.client.feature.commerce

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.commerce.BatchDeletePositionsRequest
import com.mianyupro.client.core.commerce.CartItem
import com.mianyupro.client.core.commerce.CommerceRepository
import com.mianyupro.client.core.commerce.ConfigCalcRequest
import com.mianyupro.client.core.commerce.PromoCodeApplyRequest
import com.mianyupro.client.core.commerce.SettleCartRequest
import com.mianyupro.client.core.commerce.UpdateCartRequest
import com.mianyupro.client.core.commerce.promoUnitAmount
import com.mianyupro.client.core.plugin.pluginActionError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import javax.inject.Inject

data class CartUiState(
    val loading: Boolean = true,
    val items: List<CartItem> = emptyList(),
    val selected: Set<Int> = emptySet(),
    val settling: Boolean = false,
    val deleting: Boolean = false,
    val promoBusyPosition: Int? = null,
    val message: String? = null,
    val createdOrderId: Long? = null,
)

@HiltViewModel
class CartViewModel @Inject constructor(
    private val repository: CommerceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CartUiState())
    val state: StateFlow<CartUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching { repository.api().cart() }
                .onSuccess { response ->
                    val items = response.data?.list.orEmpty()
                    _state.update {
                        it.copy(
                            loading = false,
                            items = items,
                            selected = items.indices.toSet(),
                            message = if (response.status != 200) response.msg else it.message,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun toggle(position: Int) = _state.update {
        val next = if (position in it.selected) it.selected - position else it.selected + position
        it.copy(selected = next)
    }

    fun updateQty(position: Int, qty: Int) {
        if (qty < 1) return
        viewModelScope.launch {
            runCatching {
                repository.api().updateCartQty(
                    position,
                    buildJsonObject { put("qty", JsonPrimitive(qty)) },
                )
            }.onSuccess { load() }
                .onFailure { e -> _state.update { it.copy(message = e.message) } }
        }
    }

    fun delete(position: Int) {
        viewModelScope.launch {
            runCatching { repository.api().deleteCartItem(position) }
                .onSuccess { load() }
                .onFailure { e -> _state.update { it.copy(message = e.message) } }
        }
    }

    fun deleteSelected() {
        val s = _state.value
        if (s.selected.isEmpty()) {
            _state.update { it.copy(message = "请选择要删除的商品") }
            return
        }
        if (s.deleting) return
        viewModelScope.launch {
            _state.update { it.copy(deleting = true) }
            runCatching {
                repository.api().batchDeleteCart(
                    BatchDeletePositionsRequest(s.selected.sorted()),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update { it.copy(deleting = false) }
                    load()
                } else {
                    _state.update {
                        it.copy(deleting = false, message = response.msg.ifBlank { "删除失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(deleting = false, message = pluginActionError(e)) }
            }
        }
    }

    fun applyPromo(position: Int, code: String) {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) {
            _state.update { it.copy(message = "请输入优惠码") }
            return
        }
        val s = _state.value
        if (s.promoBusyPosition != null) return
        val item = s.items.getOrNull(position) ?: return
        viewModelScope.launch {
            _state.update { it.copy(promoBusyPosition = position) }
            val configOptions = item.configOptions ?: JsonObject(emptyMap())
            val priceResp = runCatching {
                repository.api().calculateConfig(
                    item.productId,
                    ConfigCalcRequest(item.productId, configOptions, item.qty),
                )
            }.getOrElse { e ->
                _state.update {
                    it.copy(promoBusyPosition = null, message = pluginActionError(e))
                }
                return@launch
            }
            val price = priceResp.data
            if (priceResp.status != 200 || price == null) {
                _state.update {
                    it.copy(
                        promoBusyPosition = null,
                        message = priceResp.msg.ifBlank { "价格计算失败" },
                    )
                }
                return@launch
            }
            val applyResp = runCatching {
                repository.api().applyPromoCode(
                    PromoCodeApplyRequest(
                        scene = "new",
                        promoCode = trimmed,
                        productId = item.productId,
                        qty = item.qty,
                        amount = promoUnitAmount(price.price, item.qty),
                        billingCycleTime = price.duration,
                    ),
                )
            }.getOrElse { e ->
                _state.update {
                    it.copy(promoBusyPosition = null, message = pluginActionError(e))
                }
                return@launch
            }
            if (applyResp.status != 200) {
                _state.update {
                    it.copy(
                        promoBusyPosition = null,
                        message = applyResp.msg.ifBlank { "优惠码不可用" },
                    )
                }
                return@launch
            }
            val mergedCustomField = buildJsonObject {
                item.customfield?.forEach { (key, value) ->
                    if (key != "promo_code") put(key, value)
                }
                put("promo_code", JsonPrimitive(trimmed))
            }
            val updateResp = runCatching {
                repository.api().updateCart(
                    position,
                    UpdateCartRequest(
                        position = position,
                        productId = item.productId,
                        configOptions = configOptions,
                        qty = item.qty,
                        customfield = mergedCustomField,
                        selfDefinedField = item.selfDefinedField ?: JsonObject(emptyMap()),
                    ),
                )
            }.getOrElse { e ->
                _state.update {
                    it.copy(promoBusyPosition = null, message = pluginActionError(e))
                }
                return@launch
            }
            if (updateResp.status != 200) {
                _state.update {
                    it.copy(
                        promoBusyPosition = null,
                        message = updateResp.msg.ifBlank { "应用优惠码失败" },
                    )
                }
                return@launch
            }
            _state.update {
                it.copy(
                    promoBusyPosition = null,
                    message = "优惠码已应用，本商品优惠 ¥${applyResp.data?.discount ?: "0.00"}",
                )
            }
            load()
        }
    }

    fun removePromo(position: Int) {
        val s = _state.value
        if (s.promoBusyPosition != null) return
        val item = s.items.getOrNull(position) ?: return
        if (item.promoCode == null) return
        viewModelScope.launch {
            _state.update { it.copy(promoBusyPosition = position) }
            val customField = buildJsonObject {
                item.customfield?.forEach { (key, value) ->
                    if (key != "promo_code") put(key, value)
                }
            }
            val response = runCatching {
                repository.api().updateCart(
                    position,
                    UpdateCartRequest(
                        position = position,
                        productId = item.productId,
                        configOptions = item.configOptions ?: JsonObject(emptyMap()),
                        qty = item.qty,
                        customfield = customField,
                        selfDefinedField = item.selfDefinedField ?: JsonObject(emptyMap()),
                    ),
                )
            }.getOrElse { e ->
                _state.update {
                    it.copy(promoBusyPosition = null, message = pluginActionError(e))
                }
                return@launch
            }
            if (response.status == 200) {
                _state.update { it.copy(promoBusyPosition = null, message = "已移除优惠码") }
                load()
            } else {
                _state.update {
                    it.copy(
                        promoBusyPosition = null,
                        message = response.msg.ifBlank { "移除优惠码失败" },
                    )
                }
            }
        }
    }

    fun settle() {
        val s = _state.value
        if (s.selected.isEmpty()) {
            _state.update { it.copy(message = "请选择要结算的商品") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(settling = true) }
            runCatching {
                repository.api().settleCart(SettleCartRequest(positions = s.selected.sorted()))
            }.onSuccess { response ->
                val orderId = response.data?.orderId ?: 0
                if (response.status == 200 && orderId > 0) {
                    _state.update { it.copy(settling = false, createdOrderId = orderId) }
                } else {
                    _state.update {
                        it.copy(settling = false, message = response.msg.ifBlank { "结算失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(settling = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun consumeOrder() = _state.update { it.copy(createdOrderId = null) }
    fun clearMessage() = _state.update { it.copy(message = null) }
}
