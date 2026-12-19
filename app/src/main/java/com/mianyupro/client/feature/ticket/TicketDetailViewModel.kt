package com.mianyupro.client.feature.ticket

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.ticket.TicketDetail
import com.mianyupro.client.core.ticket.TicketReplyRequest
import com.mianyupro.client.core.ticket.TicketRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TicketDetailUiState(
    val loading: Boolean = true,
    val detail: TicketDetail? = null,
    val sending: Boolean = false,
    val acting: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class TicketDetailViewModel @Inject constructor(
    private val repository: TicketRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TicketDetailUiState())
    val state: StateFlow<TicketDetailUiState> = _state.asStateFlow()

    fun load(id: Long) {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.detail == null) }
            runCatching { repository.api().detail(id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                loading = false,
                                detail = response.data?.ticket ?: it.detail,
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(
                                loading = false,
                                message = response.msg.ifBlank { "加载失败" },
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun reply(id: Long, content: String) {
        val text = content.trim()
        if (text.isBlank() || _state.value.sending) return
        viewModelScope.launch {
            _state.update { it.copy(sending = true) }
            runCatching { repository.api().reply(id, TicketReplyRequest(content = text)) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update { it.copy(sending = false) }
                        load(id)
                    } else {
                        _state.update {
                            it.copy(sending = false, message = response.msg.ifBlank { "回复失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(sending = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun close(id: Long) {
        if (_state.value.acting) return
        viewModelScope.launch {
            _state.update { it.copy(acting = true) }
            runCatching { repository.api().close(id) }
                .onSuccess { response ->
                    _state.update {
                        it.copy(
                            acting = false,
                            message = response.msg.ifBlank { "操作成功" },
                        )
                    }
                    if (response.status == 200) load(id)
                }
                .onFailure { e ->
                    _state.update { it.copy(acting = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun urge(id: Long) {
        if (_state.value.acting) return
        viewModelScope.launch {
            _state.update { it.copy(acting = true) }
            runCatching { repository.api().urge(id) }
                .onSuccess { response ->
                    _state.update {
                        it.copy(
                            acting = false,
                            message = response.msg.ifBlank { "已催办" },
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(acting = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
