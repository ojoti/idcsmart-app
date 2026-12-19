package com.mianyupro.client.feature.commerce

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.commerce.CartItem
import com.mianyupro.client.core.commerce.CommerceRepository
import com.mianyupro.client.core.commerce.SettleCartRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import javax.inject.Inject

data class CartUiState(
    val loading: Boolean = true,
    val items: List<CartItem> = emptyList(),
    val selected: Set<Int> = emptySet(),
    val settling: Boolean = false,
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