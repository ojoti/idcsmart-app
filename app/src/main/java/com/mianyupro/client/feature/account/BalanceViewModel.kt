package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountDetail
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.CommonConfig
import com.mianyupro.client.core.account.CreditRemindRequest
import com.mianyupro.client.core.account.FreezeItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private val AMOUNT_REGEX = Regex("^\\d{0,8}(\\.\\d{0,2})?$")

data class BalanceUiState(
    val loading: Boolean = true,
    val account: AccountDetail? = null,
    val common: CommonConfig = CommonConfig(),
    val freezes: List<FreezeItem> = emptyList(),
    val remindOpen: Boolean = false,
    val remindAmount: String = "",
    val savingRemind: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class BalanceViewModel @Inject constructor(
    private val repository: AccountRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BalanceUiState())
    val state: StateFlow<BalanceUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.account == null, message = null) }
            runCatching {
                val api = repository.api()
                coroutineScope {
                    val accountDef = async { api.account() }
                    val commonDef = async { runCatching { api.common() }.getOrNull() }
                    val freezeDef = async { runCatching { api.freezeList() }.getOrNull() }
                    Triple(accountDef.await(), commonDef.await(), freezeDef.await())
                }
            }.onSuccess { (accountResponse, commonResponse, freezeResponse) ->
                val account = accountResponse.data?.account
                if (accountResponse.status != 200 || account == null) {
                    _state.update {
                        it.copy(loading = false, message = accountResponse.msg.ifBlank { "加载失败" })
                    }
                    return@onSuccess
                }
                _state.update {
                    it.copy(
                        loading = false,
                        account = account,
                        common = commonResponse?.data ?: CommonConfig(),
                        freezes = freezeResponse?.data?.list.orEmpty(),
                        remindOpen = account.creditRemind == 1,
                        remindAmount = account.creditRemindAmount.ifBlank { "100.00" },
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun setRemindOpen(value: Boolean) = _state.update { it.copy(remindOpen = value, message = null) }

    fun setRemindAmount(value: String) {
        if (AMOUNT_REGEX.matches(value)) {
            _state.update { it.copy(remindAmount = value, message = null) }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun saveRemind() {
        val s = _state.value
        if (s.savingRemind) return
        val amount = s.remindAmount.trim()
        val value = amount.toDoubleOrNull()
        if (value == null || value < 0) {
            _state.update { it.copy(message = "请输入正确的提醒金额") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(savingRemind = true, message = null) }
            runCatching {
                repository.api().creditRemind(
                    CreditRemindRequest(
                        creditRemind = if (s.remindOpen) 1 else 0,
                        creditRemindAmount = amount,
                    ),
                )
            }.onSuccess { response ->
                _state.update {
                    it.copy(
                        savingRemind = false,
                        message = if (response.status == 200) {
                            response.msg.ifBlank { "保存成功" }
                        } else {
                            response.msg.ifBlank { "保存失败" }
                        },
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(savingRemind = false, message = e.message ?: "网络异常") }
            }
        }
    }
}
