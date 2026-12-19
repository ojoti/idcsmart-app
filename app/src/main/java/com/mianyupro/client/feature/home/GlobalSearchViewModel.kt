package com.mianyupro.client.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.plugin.PluginRepository
import com.mianyupro.client.core.plugin.SearchHostItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class GlobalSearchUiState(
    val keywords: String = "",
    val searching: Boolean = false,
    val searched: Boolean = false,
    val results: List<SearchHostItem> = emptyList(),
    val message: String? = null,
)

@HiltViewModel
class GlobalSearchViewModel @Inject constructor(
    private val repository: PluginRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(GlobalSearchUiState())
    val state: StateFlow<GlobalSearchUiState> = _state.asStateFlow()

    fun setKeywords(value: String) = _state.update { it.copy(keywords = value) }

    fun search() {
        val s = _state.value
        if (s.searching) return
        val keywords = s.keywords.trim()
        if (keywords.isBlank()) {
            _state.update { it.copy(message = "请输入搜索关键词") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(searching = true, message = null) }
            runCatching { repository.api().globalSearch(keywords) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                searching = false,
                                searched = true,
                                results = response.data?.hosts.orEmpty(),
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(searching = false, message = response.msg.ifBlank { "搜索失败" })
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(searching = false, message = actionError(e)) }
                }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun actionError(e: Throwable): String {
        val lower = e.message.orEmpty().lowercase()
        val unavailable = listOf(
            "expected start of the object",
            "unexpected json token",
            "json input",
            "serializer",
            "jsondecoding",
            "use jsonreader.setlenient",
        ).any { lower.contains(it) }
        return if (unavailable) "该功能暂不可用（服务端未启用对应插件或路由）" else e.message.orEmpty().ifBlank { "网络异常" }
    }
}
