package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.plugin.PluginRepository
import com.mianyupro.client.core.plugin.WithdrawApplyRequest
import com.mianyupro.client.core.plugin.WithdrawRecord
import com.mianyupro.client.core.plugin.WithdrawRuleData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import kotlin.math.floor

private val WITHDRAW_AMOUNT_REGEX = Regex("^\\d{0,9}(\\.\\d{0,2})?$")

internal fun formatWithdrawMoney(value: Double): String = String.format(Locale.CHINA, "%.2f", value)

internal fun estimateWithdrawFee(amount: Double, rule: WithdrawRuleData?): Double {
    if (rule == null || amount <= 0) return 0.0
    val fee = when (rule.withdrawFeeType) {
        "percent" -> {
            val percent = rule.percent.toDoubleOrNull() ?: 0.0
            val computed = floor(amount * percent / 100.0 * 100.0) / 100.0
            val min = rule.percentMin.toDoubleOrNull() ?: 0.0
            if (rule.percentMin.isNotBlank() && computed < min) min else computed
        }
        "fixed" -> rule.withdrawFee.toDoubleOrNull() ?: 0.0
        else -> 0.0
    }
    return fee.coerceAtLeast(0.0)
}

data class WithdrawUiState(
    val loading: Boolean = true,
    val rule: WithdrawRuleData? = null,
    val records: List<WithdrawRecord> = emptyList(),
    val total: Int = 0,
    val credit: String = "",
    val currencyPrefix: String = "¥",
    val methodId: Int = 0,
    val amount: String = "",
    val cardNumber: String = "",
    val name: String = "",
    val account: String = "",
    val notes: String = "",
    val submitting: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class WithdrawViewModel @Inject constructor(
    private val pluginRepository: PluginRepository,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(WithdrawUiState())
    val state: StateFlow<WithdrawUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.rule == null) }
            runCatching {
                val pluginApi = pluginRepository.api()
                val accountApi = accountRepository.api()
                coroutineScope {
                    val ruleDef = async { pluginApi.withdrawRule() }
                    val listDef = async { runCatching { pluginApi.withdrawList() }.getOrNull() }
                    val accountDef = async { runCatching { accountApi.account() }.getOrNull() }
                    Triple(ruleDef.await(), listDef.await(), accountDef.await())
                }
            }.onSuccess { (ruleResponse, listResponse, accountResponse) ->
                val rule = ruleResponse.data
                if (ruleResponse.status != 200 || rule == null) {
                    _state.update {
                        it.copy(
                            loading = false,
                            message = ruleResponse.msg.ifBlank { "加载失败" },
                        )
                    }
                    return@onSuccess
                }
                val account = accountResponse?.data?.account
                _state.update { current ->
                    val validMethod = rule.method.any { it.id == current.methodId }
                    current.copy(
                        loading = false,
                        rule = rule,
                        records = listResponse?.data?.list.orEmpty(),
                        total = listResponse?.data?.count ?: 0,
                        credit = account?.credit ?: current.credit,
                        currencyPrefix = account?.currencyPrefix?.ifBlank { "¥" } ?: current.currencyPrefix,
                        methodId = if (validMethod) current.methodId else rule.method.firstOrNull()?.id ?: 0,
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = actionError(e)) }
            }
        }
    }

    fun selectMethod(id: Int) = _state.update { it.copy(methodId = id) }

    fun setAmount(value: String) {
        if (WITHDRAW_AMOUNT_REGEX.matches(value)) {
            _state.update { it.copy(amount = value) }
        }
    }

    fun setCardNumber(value: String) = _state.update { it.copy(cardNumber = value.take(100)) }

    fun setName(value: String) = _state.update { it.copy(name = value.take(20)) }

    fun setAccount(value: String) = _state.update { it.copy(account = value.take(100)) }

    fun setNotes(value: String) = _state.update { it.copy(notes = value.take(1000)) }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val rule = s.rule
        if (rule == null || rule.status != 1) {
            _state.update { it.copy(message = "站点暂未开启余额提现") }
            return
        }
        if (rule.method.none { it.id == s.methodId }) {
            _state.update { it.copy(message = "请选择提现方式") }
            return
        }
        val amount = s.amount.trim().toDoubleOrNull()
        if (amount == null || amount <= 0) {
            _state.update { it.copy(message = "请输入正确的提现金额") }
            return
        }
        val min = rule.min.toDoubleOrNull() ?: 0.0
        val max = rule.max.toDoubleOrNull() ?: 0.0
        if (min > 0 && amount < min) {
            _state.update { it.copy(message = "提现金额不能低于 ${rule.min} 元") }
            return
        }
        if (max > 0 && amount > max) {
            _state.update { it.copy(message = "提现金额不能高于 ${rule.max} 元") }
            return
        }
        val available = s.credit.toDoubleOrNull()
        if (available != null && amount > available) {
            _state.update { it.copy(message = "提现金额不能超过可用余额") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching {
                pluginRepository.api().applyWithdraw(
                    WithdrawApplyRequest(
                        methodId = s.methodId,
                        amount = s.amount.trim(),
                        cardNumber = s.cardNumber.trim().ifBlank { null },
                        name = s.name.trim().ifBlank { null },
                        account = s.account.trim().ifBlank { null },
                        notes = s.notes.trim().ifBlank { null },
                    ),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update {
                        it.copy(
                            submitting = false,
                            amount = "",
                            notes = "",
                            message = response.msg.ifBlank { "提现申请已提交" },
                        )
                    }
                    load()
                } else {
                    _state.update {
                        it.copy(
                            submitting = false,
                            message = response.msg.ifBlank { "申请失败" },
                        )
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(submitting = false, message = actionError(e)) }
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
