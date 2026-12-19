package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.LogItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val LOG_PAGE_SIZE = 20

data class LogsUiState(
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val items: List<LogItem> = emptyList(),
    val page: Int = 1,
    val type: String = "",
    val keywordInput: String = "",
    val keywords: String = "",
    val hasMore: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class LogsViewModel @Inject constructor(
    private val repository: AccountRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(LogsUiState())
    val state: StateFlow<LogsUiState> = _state.asStateFlow()

    fun load() {
        if (_state.value.items.isEmpty()) {
            _state.update { it.copy(loading = true) }
        }
        fetch(page = 1, append = false)
    }

    fun refresh() = fetch(page = 1, append = false)

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || !s.hasMore) return
        fetch(page = s.page + 1, append = true)
    }

    fun selectType(type: String) {
        if (_state.value.type == type) return
        _state.update { it.copy(type = type, items = emptyList(), page = 1, hasMore = false) }
        fetch(page = 1, append = false)
    }

    fun setKeywordInput(value: String) = _state.update { it.copy(keywordInput = value) }

    fun search() {
        _state.update {
            it.copy(keywords = it.keywordInput.trim(), items = emptyList(), page = 1, hasMore = false)
        }
        fetch(page = 1, append = false)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun fetch(page: Int, append: Boolean) {
        viewModelScope.launch {
            _state.update {
                if (append) {
                    it.copy(loadingMore = true, message = null)
                } else {
                    it.copy(loading = it.items.isEmpty(), loadingMore = false, message = null)
                }
            }
            val snapshot = _state.value
            runCatching {
                repository.api().logs(
                    type = snapshot.type.takeIf { it.isNotBlank() },
                    keywords = snapshot.keywords.takeIf { it.isNotBlank() },
                    page = page,
                    limit = LOG_PAGE_SIZE,
                )
            }.onSuccess { response ->
                val data = response.data
                if (response.status != 200 || data == null) {
                    _state.update {
                        it.copy(
                            loading = false,
                            loadingMore = false,
                            message = response.msg.ifBlank { "加载失败" },
                        )
                    }
                    return@onSuccess
                }
                _state.update { current ->
                    val merged = if (append) current.items + data.list else data.list
                    current.copy(
                        loading = false,
                        loadingMore = false,
                        items = merged,
                        page = page,
                        // 服务端 count 为固定值，不能用于判断是否还有更多
                        hasMore = data.list.size >= LOG_PAGE_SIZE,
                    )
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(loading = false, loadingMore = false, message = e.message ?: "网络异常")
                }
            }
        }
    }
}
