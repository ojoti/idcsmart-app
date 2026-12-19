package com.mianyupro.client.feature.commerce

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.commerce.CommerceRepository
import com.mianyupro.client.core.commerce.ProductGroup
import com.mianyupro.client.core.commerce.ProductItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CatalogUiState(
    val loading: Boolean = true,
    val groupsFirst: List<ProductGroup> = emptyList(),
    val groupsSecond: List<ProductGroup> = emptyList(),
    val selectedFirst: Long = 0,
    val selectedSecond: Long = 0,
    val keywords: String = "",
    val products: List<ProductItem> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    val message: String? = null,
)

@HiltViewModel
class CatalogViewModel @Inject constructor(
    private val repository: CommerceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CatalogUiState())
    val state: StateFlow<CatalogUiState> = _state.asStateFlow()

    init {
        loadGroups()
    }

    fun setKeywords(value: String) = _state.update { it.copy(keywords = value) }

    fun search() {
        _state.update { it.copy(page = 1) }
        loadProducts()
    }

    fun selectFirst(id: Long) {
        if (id == _state.value.selectedFirst) return
        _state.update { it.copy(selectedFirst = id, selectedSecond = 0, page = 1) }
        loadSecondGroups(id)
    }

    fun selectSecond(id: Long) {
        if (id == _state.value.selectedSecond) return
        _state.update { it.copy(selectedSecond = id, page = 1) }
        loadProducts()
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.products.size >= s.total) return
        _state.update { it.copy(page = s.page + 1) }
        loadProducts(append = true)
    }

    fun refresh() {
        _state.update { it.copy(page = 1) }
        loadGroups()
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun loadGroups() {
        viewModelScope.launch {
            runCatching { repository.api().groupFirst() }
                .onSuccess { response ->
                    if (response.status == 200) {
                        val list = response.data?.list.orEmpty()
                        val first = list.firstOrNull()?.id ?: 0
                        _state.update {
                            it.copy(groupsFirst = list, selectedFirst = first, loading = true)
                        }
                        if (first > 0) loadSecondGroups(first) else loadProducts()
                    } else {
                        _state.update {
                            it.copy(loading = false, message = response.msg.ifBlank { "加载失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }

    private fun loadSecondGroups(firstId: Long) {
        viewModelScope.launch {
            runCatching { repository.api().groupSecond(firstId) }
                .onSuccess { response ->
                    val second = response.data?.list.orEmpty()
                    _state.update { it.copy(groupsSecond = second) }
                    loadProducts()
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }

    private fun loadProducts(append: Boolean = false) {
        val s = _state.value
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val groupId = when {
                s.selectedSecond > 0 -> s.selectedSecond
                else -> null
            }
            runCatching {
                repository.api().products(
                    groupId = groupId,
                    keywords = s.keywords.ifBlank { null },
                    page = s.page,
                    limit = 20,
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    val data = response.data
                    val merged = if (append) s.products + data?.list.orEmpty() else data?.list.orEmpty()
                    _state.update {
                        it.copy(
                            loading = false,
                            products = merged,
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