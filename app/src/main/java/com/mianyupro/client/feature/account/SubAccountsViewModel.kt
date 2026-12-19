package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.plugin.PluginRepository
import com.mianyupro.client.core.plugin.SubAccountItem
import com.mianyupro.client.core.plugin.SubAccountStatusRequest
import com.mianyupro.client.core.plugin.pluginActionError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SubAccountsUiState(
    val loading: Boolean = true,
    val accounts: List<SubAccountItem> = emptyList(),
    val total: Int = 0,
    val busyId: Long? = null,
    val message: String? = null,
)

@HiltViewModel
class SubAccountsViewModel @Inject constructor(
    private val pluginRepository: PluginRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SubAccountsUiState())
    val state: StateFlow<SubAccountsUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.accounts.isEmpty()) }
            runCatching { pluginRepository.api().subAccounts(page = 1, limit = 100) }
                .onSuccess { res ->
                    if (res.status == 200) {
                        val data = res.data
                        _state.update {
                            it.copy(
                                loading = false,
                                accounts = data?.list.orEmpty(),
                                total = data?.count ?: 0,
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(loading = false, message = res.msg.ifBlank { "加载失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = pluginActionError(e)) }
                }
        }
    }

    fun toggleStatus(account: SubAccountItem) {
        if (_state.value.busyId != null) return
        val target = if (account.status == 1) 0 else 1
        viewModelScope.launch {
            _state.update { it.copy(busyId = account.id) }
            runCatching {
                pluginRepository.api().updateSubAccountStatus(account.id, SubAccountStatusRequest(target))
            }.onSuccess { res ->
                if (res.status == 200) {
                    _state.update {
                        it.copy(
                            busyId = null,
                            message = res.msg.ifBlank {
                                if (target == 1) "已启用子账户" else "已禁用子账户"
                            },
                        )
                    }
                    load()
                } else {
                    _state.update {
                        it.copy(busyId = null, message = res.msg.ifBlank { "操作失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(busyId = null, message = pluginActionError(e)) }
            }
        }
    }

    fun delete(id: Long) {
        if (_state.value.busyId != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyId = id) }
            runCatching { pluginRepository.api().deleteSubAccount(id) }
                .onSuccess { res ->
                    if (res.status == 200) {
                        _state.update {
                            it.copy(busyId = null, message = res.msg.ifBlank { "删除成功" })
                        }
                        load()
                    } else {
                        _state.update {
                            it.copy(busyId = null, message = res.msg.ifBlank { "删除失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(busyId = null, message = pluginActionError(e)) }
                }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
