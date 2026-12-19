package com.mianyupro.client.feature.commerce

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.commerce.CommerceRepository
import com.mianyupro.client.core.commerce.Gateway
import com.mianyupro.client.core.commerce.Order
import com.mianyupro.client.core.commerce.PayRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PayUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val gateways: List<Gateway> = emptyList(),
    val selectedGateway: String = "credit",
    val paying: Boolean = false,
    val message: String? = null,
    val paid: Boolean = false,
    val html: String? = null,
    val polling: Boolean = false,
)

@HiltViewModel
class PayViewModel @Inject constructor(
    private val repository: CommerceRepository,
    private val configRepository: com.mianyupro.client.core.config.ConfigRepository,
) : ViewModel() {

    fun baseUrl(): String = configRepository.baseUrlSync()

    private val _state = MutableStateFlow(PayUiState())
    val state: StateFlow<PayUiState> = _state.asStateFlow()

    private var orderId: Long = 0

    fun load(id: Long) {
        orderId = id
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null) }
            runCatching {
                val order = repository.api().order(id)
                val gateways = repository.api().gateways()
                order to gateways
            }.onSuccess { (orderResponse, gatewayResponse) ->
                _state.update {
                    it.copy(
                        loading = false,
                        order = orderResponse.data?.order,
                        gateways = gatewayResponse.data?.list.orEmpty(),
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun selectGateway(sign: String) = _state.update {
        it.copy(selectedGateway = sign)
    }

    fun pay() {
        val s = _state.value
        val order = s.order ?: return
        if (s.paying || order.status != "Unpaid") return
        viewModelScope.launch {
            _state.update { it.copy(paying = true, message = null) }
            runCatching { repository.api().pay(PayRequest(order.id, s.selectedGateway)) }
                .onSuccess { response ->
                    when {
                        response.code == "Paid" -> _state.update {
                            it.copy(paying = false, paid = true)
                        }

                        !response.data?.html.isNullOrBlank() -> _state.update {
                            it.copy(paying = false, html = response.data?.html)
                        }

                        else -> _state.update {
                            it.copy(paying = false, message = response.msg.ifBlank { "支付失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(paying = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun consumeHtml() = _state.update { it.copy(html = null) }

    fun pollUntilPaid() {
        if (pollJob?.isActive == true) return
        pollJob = viewModelScope.launch {
            _state.update { it.copy(polling = true) }
            repeat(60) {
                val response = runCatching {
                    repository.api().payStatus(orderId)
                }.getOrNull()
                if (response?.code == "Paid") {
                    _state.update { it.copy(polling = false, paid = true) }
                    return@launch
                }
                if (response?.status == 200 && response.code == null) {
                    val order = runCatching { repository.api().order(orderId) }.getOrNull()
                    if (order?.data?.order?.status == "Paid") {
                        _state.update { it.copy(polling = false, paid = true) }
                        return@launch
                    }
                }
                delay(2000)
            }
            _state.update {
                it.copy(polling = false, message = "支付状态未确认，可稍后在订单中查看")
            }
        }
    }

    private var pollJob: kotlinx.coroutines.Job? = null

    fun clearMessage() = _state.update { it.copy(message = null) }
}