package com.mianyupro.client.feature.ticket

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.ticket.TicketItem
import com.mianyupro.client.core.ticket.TicketRepository
import com.mianyupro.client.core.ticket.TicketStatusItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TicketsUiState(
    val loading: Boolean = true,
    val tickets: List<TicketItem> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    val statusId: Int? = null,
    val keywords: String = "",
    val statuses: List<TicketStatusItem> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class TicketsViewModel @Inject constructor(
    private val repository: TicketRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TicketsUiState())
    val state: StateFlow<TicketsUiState> = _state.asStateFlow()

    fun setKeywords(value: String) = _state.update { it.copy(keywords = value) }

    fun selectStatus(id: Int?) {
        if (_state.value.statusId == id) return
        _state.update { it.copy(statusId = id, page = 1) }
        load(append = false)
    }

    fun search() {
        _state.update { it.copy(page = 1) }
        load(append = false)
    }

    fun refresh() {
        _state.update { it.copy(page = 1) }
        load(append = false)
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.tickets.size >= s.total) return
        _state.update { it.copy(page = s.page + 1) }
        load(append = true)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun load(append: Boolean) {
        val s = _state.value
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching {
                val api = repository.api()
                val statuses = if (s.statuses.isEmpty()) {
                    runCatching { api.statuses().data?.list }.getOrNull().orEmpty()
                } else {
                    s.statuses
                }
                val response = api.tickets(
                    keywords = s.keywords.ifBlank { null },
                    status = s.statusId,
                    page = s.page,
                    limit = 20,
                )
                statuses to response
            }.onSuccess { (statuses, response) ->
                if (response.status == 200) {
                    val data = response.data
                    val merged = if (append) s.tickets + data?.list.orEmpty() else data?.list.orEmpty()
                    _state.update {
                        it.copy(
                            loading = false,
                            tickets = merged,
                            total = data?.count ?: merged.size,
                            statuses = statuses,
                        )
                    }
                } else {
                    _state.update {
                        it.copy(
                            loading = false,
                            statuses = statuses,
                            message = response.msg.ifBlank { "加载失败" },
                        )
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }
}
