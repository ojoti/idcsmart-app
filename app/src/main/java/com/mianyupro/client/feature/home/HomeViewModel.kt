package com.mianyupro.client.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.host.HostRepository
import com.mianyupro.client.core.host.IndexAccount
import com.mianyupro.client.core.host.IndexHost
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import javax.inject.Inject

data class HomeUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val account: IndexAccount? = null,
    val hosts: List<IndexHost> = emptyList(),
    val hostCount: Int = 0,
    val hostActiveCount: Int = 0,
    val expiringCount: Int = 0,
    val ticketPending: Int = 0,
    val message: String? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: HostRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    fun refresh() {
        if (_state.value.refreshing) return
        viewModelScope.launch {
            _state.update { it.copy(refreshing = true) }
            val api = repository.api()
            runCatching {
                val indexResp = api.index()
                val hostResp = runCatching { api.indexHost(page = 1, limit = 5) }.getOrNull()
                val statisticResp = runCatching { api.ticketStatistic() }.getOrNull()
                Triple(indexResp, hostResp, statisticResp)
            }.onSuccess { (indexResp, hostResp, statisticResp) ->
                if (indexResp.status == 200) {
                    val account = indexResp.data?.account
                    val hostData = hostResp?.data
                    val pending = parseTicketPending(statisticResp?.data)
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            account = account ?: it.account,
                            hosts = hostData?.list ?: emptyList(),
                            hostCount = hostData?.count ?: account?.hostNum ?: it.hostCount,
                            hostActiveCount = account?.hostActiveNum ?: it.hostActiveCount,
                            expiringCount = hostData?.expiringCount ?: account?.expiringCount ?: it.expiringCount,
                            ticketPending = pending,
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            message = indexResp.msg.ifBlank { "加载失败" },
                        )
                    }
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(loading = false, refreshing = false, message = e.message ?: "网络异常")
                }
            }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun parseTicketPending(data: JsonObject?): Int {
        if (data == null) return 0
        return listOf("1", "2").sumOf { key ->
            (data[key] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0
        }
    }
}
