package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountDetail
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.CommonConfig
import com.mianyupro.client.core.commerce.CommerceRepository
import com.mianyupro.client.core.commerce.Gateway
import com.mianyupro.client.core.commerce.RechargeRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import javax.inject.Inject

private val RECHARGE_AMOUNT_REGEX = Regex("^\\d{0,8}(\\.\\d{0,2})?$")

fun formatMoney(value: Double): String =
    if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

data class RechargeUiState(
    val loading: Boolean = true,
    val common: CommonConfig = CommonConfig(),
    val account: AccountDetail? = null,
    val gateways: List<Gateway> = emptyList(),
    val amount: String = "",
    val selectedGateway: String = "",
    val submitting: Boolean = false,
    val message: String? = null,
    val createdOrderId: Long? = null,
)

@HiltViewModel
class RechargeViewModel @Inject constructor(
    private val repository: AccountRepository,
    private val commerceRepository: CommerceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(RechargeUiState())
    val state: StateFlow<RechargeUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.account == null, message = null) }
            runCatching {
                val accountApi = repository.api()
                val commerceApi = commerceRepository.api()
                coroutineScope {
                    val commonDef = async { accountApi.common() }
                    val gatewayDef = async { commerceApi.gateways() }
                    val accountDef = async { runCatching { accountApi.account() }.getOrNull() }
                    Triple(commonDef.await(), gatewayDef.await(), accountDef.await())
                }
            }.onSuccess { (commonResponse, gatewayResponse, accountResponse) ->
                val common = commonResponse.data
                if (commonResponse.status != 200 || common == null) {
                    _state.update {
                        it.copy(loading = false, message = commonResponse.msg.ifBlank { "加载失败" })
                    }
                    return@onSuccess
                }
                val gateways = gatewayResponse.data?.list.orEmpty()
                _state.update { current ->
                    val keep = current.selectedGateway.takeIf { name -> gateways.any { it.name == name } }
                    current.copy(
                        loading = false,
                        common = common,
                        account = accountResponse?.data?.account,
                        gateways = gateways,
                        selectedGateway = keep ?: gateways.firstOrNull()?.name.orEmpty(),
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun setAmount(value: String) {
        if (RECHARGE_AMOUNT_REGEX.matches(value)) {
            _state.update { it.copy(amount = value, message = null) }
        }
    }

    fun selectGateway(name: String) = _state.update {
        it.copy(selectedGateway = name, message = null)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun consumeCreated() = _state.update { it.copy(createdOrderId = null) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val amount = s.amount.trim()
        val value = amount.toDoubleOrNull()
        val min = s.common.rechargeMinAmount
        val max = s.common.rechargeMaxAmount
        val error = when {
            value == null || value <= 0.0 -> "请输入正确的充值金额"
            min > 0.0 && value < min -> "最低充值金额为 ${formatMoney(min)}"
            max > 0.0 && value > max -> "最高充值金额为 ${formatMoney(max)}"
            s.selectedGateway.isBlank() -> "请选择支付方式"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching {
                commerceRepository.api().recharge(
                    RechargeRequest(amount = amount, gateway = s.selectedGateway),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    val id = ((response.data as? JsonObject)?.get("id") as? JsonPrimitive)
                        ?.content?.toLongOrNull()
                    if (id != null && id > 0) {
                        _state.update { it.copy(submitting = false, createdOrderId = id) }
                    } else {
                        _state.update {
                            it.copy(submitting = false, message = response.msg.ifBlank { "创建充值订单失败" })
                        }
                    }
                } else {
                    _state.update {
                        it.copy(submitting = false, message = response.msg.ifBlank { "创建充值订单失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(submitting = false, message = e.message ?: "网络异常") }
            }
        }
    }
}
