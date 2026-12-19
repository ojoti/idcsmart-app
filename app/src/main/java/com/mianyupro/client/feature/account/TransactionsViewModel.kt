package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.TransactionItem
import com.mianyupro.client.core.commerce.CommerceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val TX_PAGE_SIZE = 20

data class TransactionsUiState(
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val items: List<TransactionItem> = emptyList(),
    val page: Int = 1,
    val count: Int = 0,
    val type: String = "",
    val keywordInput: String = "",
    val keywords: String = "",
    val gatewayTitles: Map<String, String> = emptyMap(),
    val prefix: String = "¥",
    val hasMore: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val repository: AccountRepository,
    private val commerceRepository: CommerceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TransactionsUiState())
    val state: StateFlow<TransactionsUiState> = _state.asStateFlow()

    private var prefixLoaded = false
    private var gatewaysLoaded = false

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
                    it.copy(loading = it.items.isEmpty(), loadingMore = false, message = null)
                }
            }
            val snapshot = _state.value
            runCatching {
                coroutineScope {
                    val extraDef = async {
                        if (prefixLoaded && gatewaysLoaded) {
                            null
                        } else {
                            val accountApi = repository.api()
                            val prefixDef = async {
                                if (prefixLoaded) {
                                    null
                                } else {
                                    runCatching { accountApi.common() }.getOrNull()?.data?.prefix
                                }
                            }
                            val gatewayDef = async {
                                if (gatewaysLoaded) {
                                    null
                                } else {
                                    runCatching { commerceRepository.api().gateways() }.getOrNull()?.data?.list
                                }
                            }
                            prefixDef.await() to gatewayDef.await()
                        }
                    }
                    val listDef = async {
                        repository.api().transactions(
                            type = snapshot.type.takeIf { it.isNotBlank() },
                            keywords = snapshot.keywords.takeIf { it.isNotBlank() },
                            gateway = null,
                            page = page,
                            limit = TX_PAGE_SIZE,
                        )
                    }
                    listDef.await() to extraDef.await()
                }
            }.onSuccess { (response, extra) ->
                if (extra != null) {
                    val (prefix, gateways) = extra
                    if (prefix != null) prefixLoaded = true
                    if (gateways != null) gatewaysLoaded = true
                    _state.update { current ->
                        current.copy(
                            prefix = prefix ?: current.prefix,
                            gatewayTitles = if (gateways != null) {
                                current.gatewayTitles + gateways.associate {
                                    it.name to it.title.ifBlank { it.name }
                                } + mapOf("credit" to "余额支付")
                            } else {
                                current.gatewayTitles
                            },
                        )
                    }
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
                    val merged = if (append) current.items + data.list else data.list
                    current.copy(
                        loading = false,
                        loadingMore = false,
                        items = merged,
                        page = page,
                        count = data.count,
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
