package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.CreditRecord
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val PAGE_SIZE = 20

data class CreditRecordsUiState(
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val records: List<CreditRecord> = emptyList(),
    val page: Int = 1,
    val count: Int = 0,
    val totalAmount: String = "0.00",
    val pageTotalAmount: String = "0.00",
    val type: String = "",
    val keywordInput: String = "",
    val keywords: String = "",
    val prefix: String = "¥",
    val hasMore: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class CreditRecordsViewModel @Inject constructor(
    private val repository: AccountRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CreditRecordsUiState())
    val state: StateFlow<CreditRecordsUiState> = _state.asStateFlow()

    private var prefixLoaded = false

    fun load() {
        if (_state.value.records.isEmpty()) {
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
        _state.update { it.copy(type = type) }
        fetch(page = 1, append = false)
    }

    fun setKeywordInput(value: String) = _state.update { it.copy(keywordInput = value) }

    fun search() {
        _state.update { it.copy(keywords = it.keywordInput.trim()) }
        fetch(page = 1, append = false)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun fetch(page: Int, append: Boolean) {
        viewModelScope.launch {
            _state.update {
                if (append) {
                    it.copy(loadingMore = true, message = null)
                } else {
                    it.copy(loading = it.records.isEmpty(), loadingMore = false, message = null)
                }
            }
            val snapshot = _state.value
            runCatching {
                coroutineScope {
                    val prefixDef = async {
                        if (prefixLoaded) {
                            null
                        } else {
                            runCatching { repository.api().common() }.getOrNull()?.data?.prefix
                        }
                    }
                    val listDef = async {
                        repository.api().creditRecords(
                            type = snapshot.type.takeIf { it.isNotBlank() },
                            keywords = snapshot.keywords.takeIf { it.isNotBlank() },
                            page = page,
                            limit = PAGE_SIZE,
                        )
                    }
                    listDef.await() to prefixDef.await()
                }
            }.onSuccess { (response, prefix) ->
                if (prefix != null) {
                    prefixLoaded = true
                    _state.update { it.copy(prefix = prefix) }
                }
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
                    val merged = if (append) current.records + data.list else data.list
                    current.copy(
                        loading = false,
                        loadingMore = false,
                        records = merged,
                        page = page,
                        count = data.count,
                        totalAmount = data.totalAmount,
                        pageTotalAmount = data.pageTotalAmount,
                        hasMore = data.list.isNotEmpty() && merged.size < data.count,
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
