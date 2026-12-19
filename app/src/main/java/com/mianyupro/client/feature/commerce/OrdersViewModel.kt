package com.mianyupro.client.feature.commerce

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.commerce.ChangeGatewayRequest
import com.mianyupro.client.core.commerce.CommerceRepository
import com.mianyupro.client.core.commerce.Gateway
import com.mianyupro.client.core.commerce.Order
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class OrderTab { ALL, UNPAID, PAID }

data class OrdersUiState(
    val loading: Boolean = true,
    val orders: List<Order> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    val tab: OrderTab = OrderTab.ALL,
    val message: String? = null,
)

@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val repository: CommerceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OrdersUiState())
    val state: StateFlow<OrdersUiState> = _state.asStateFlow()

    fun selectTab(tab: OrderTab) = _state.update { it.copy(tab = tab) }

    fun refresh() {
        _state.update { it.copy(page = 1) }
        load(append = false)
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.orders.size >= s.total) return
        _state.update { it.copy(page = s.page + 1) }
        load(append = true)
    }

    fun filteredOrders(): List<Order> {
        val tab = _state.value.tab
        return _state.value.orders.filter {
            when (tab) {
                OrderTab.ALL -> true
                OrderTab.UNPAID -> it.status == "Unpaid"
                OrderTab.PAID -> it.status == "Paid"
            }
        }
    }

    fun delete(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.api().deleteOrder(id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        refresh()
                        onDone()
                    } else {
                        _state.update { it.copy(message = response.msg) }
                    }
                }
                .onFailure { e -> _state.update { it.copy(message = e.message) } }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun load(append: Boolean = false) {
        val s = _state.value
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching { repository.api().orders(page = s.page, limit = 20) }
                .onSuccess { response ->
                    val data = response.data
                    val merged = if (append) s.orders + data?.list.orEmpty() else data?.list.orEmpty()
                    _state.update {
                        it.copy(
                            loading = false,
                            orders = merged,
                            total = data?.count ?: merged.size,
                            message = if (response.status != 200) response.msg else it.message,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }
}

data class OrderDetailUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val gateways: List<Gateway> = emptyList(),
    val changingGateway: Boolean = false,
    val message: String? = null,
    val deleted: Boolean = false,
)

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val repository: CommerceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OrderDetailUiState())
    val state: StateFlow<OrderDetailUiState> = _state.asStateFlow()

    fun load(id: Long) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching {
                val order = repository.api().order(id)
                val gateways = repository.api().gateways()
                order to gateways
            }.onSuccess { (orderResponse, gatewayResponse) ->
                if (orderResponse.status == 200) {
                    _state.update {
                        it.copy(
                            loading = false,
                            order = orderResponse.data?.order,
                            gateways = gatewayResponse.data?.list.orEmpty(),
                        )
                    }
                } else {
                    _state.update {
                        it.copy(loading = false, message = orderResponse.msg)
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun changeGateway(sign: String) {
        val order = _state.value.order ?: return
        viewModelScope.launch {
            _state.update { it.copy(changingGateway = true) }
            runCatching { repository.api().changeGateway(order.id, ChangeGatewayRequest(sign)) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        load(order.id)
                        _state.update { it.copy(changingGateway = false) }
                    } else {
                        _state.update { it.copy(changingGateway = false, message = response.msg) }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(changingGateway = false, message = e.message) }
                }
        }
    }

    fun delete() {
        val order = _state.value.order ?: return
        viewModelScope.launch {
            runCatching { repository.api().deleteOrder(order.id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update { it.copy(deleted = true) }
                    } else {
                        _state.update { it.copy(message = response.msg) }
                    }
                }
                .onFailure { e -> _state.update { it.copy(message = e.message) } }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}