package com.mianyupro.client.feature.host

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.host.HostItem
import com.mianyupro.client.core.host.HostRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HostsUiState(
    val loading: Boolean = true,
    val hosts: List<HostItem> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    val status: String? = null,
    val keywords: String = "",
    val message: String? = null,
)

@HiltViewModel
class HostsViewModel @Inject constructor(
    private val repository: HostRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HostsUiState())
    val state: StateFlow<HostsUiState> = _state.asStateFlow()

    fun setKeywords(value: String) = _state.update { it.copy(keywords = value) }

    fun selectStatus(status: String?) {
        if (status == _state.value.status) return
        _state.update { it.copy(status = status, page = 1) }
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
        if (s.loading || s.hosts.size >= s.total) return
        _state.update { it.copy(page = s.page + 1) }
        load(append = true)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun load(append: Boolean) {
        val s = _state.value
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching {
                repository.api().hosts(
                    keywords = s.keywords.ifBlank { null },
                    status = s.status,
                    page = s.page,
                    limit = 20,
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    val data = response.data
                    val merged = if (append) s.hosts + data?.list.orEmpty() else data?.list.orEmpty()
                    _state.update {
                        it.copy(
                            loading = false,
                            hosts = merged,
                            total = data?.count ?: merged.size,
                        )
                    }
                } else {
                    _state.update {
                        it.copy(loading = false, message = response.msg.ifBlank { "加载失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }
}
