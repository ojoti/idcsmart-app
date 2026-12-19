package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.ApiKeyItem
import com.mianyupro.client.core.account.ApiWhitelistRequest
import com.mianyupro.client.core.account.CreateApiKeyRequest
import com.mianyupro.client.core.account.CreatedApiKey
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ApiKeysUiState(
    val loading: Boolean = true,
    val keys: List<ApiKeyItem> = emptyList(),
    val count: Int = 0,
    val createApi: Boolean = false,
    val creating: Boolean = false,
    val created: CreatedApiKey? = null,
    val savingWhitelist: Boolean = false,
    val deleting: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class ApiKeysViewModel @Inject constructor(
    private val repository: AccountRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ApiKeysUiState())
    val state: StateFlow<ApiKeysUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.keys.isEmpty(), message = null) }
            runCatching { repository.api().apiKeys() }
                .onSuccess { response ->
                    val data = response.data
                    if (response.status == 200 && data != null) {
                        _state.update {
                            it.copy(
                                loading = false,
                                keys = data.list,
                                count = data.count,
                                createApi = data.createApi == 1,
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

    private fun refreshList() {
        viewModelScope.launch {
            runCatching { repository.api().apiKeys() }
                .onSuccess { response ->
                    val data = response.data
                    if (response.status == 200 && data != null) {
                        _state.update {
                            it.copy(keys = data.list, count = data.count, createApi = data.createApi == 1)
                        }
                    }
                }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun dismissCreated() = _state.update { it.copy(created = null) }

    fun create(name: String) {
        val s = _state.value
        if (s.creating) return
        val trimmed = name.trim()
        val error = when {
            trimmed.isBlank() -> "请输入密钥名称"
            trimmed.length > 10 -> "名称最多 10 个字符"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(creating = true, message = null) }
            runCatching { repository.api().createApiKey(CreateApiKeyRequest(trimmed)) }
                .onSuccess { response ->
                    val data = response.data
                    if (response.status == 200 && data != null) {
                        _state.update { it.copy(creating = false, created = data) }
                        refreshList()
                    } else {
                        _state.update {
                            it.copy(creating = false, message = response.msg.ifBlank { "创建失败" })
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(creating = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun updateWhitelist(id: Long, enabled: Boolean, ip: String) {
        val s = _state.value
        if (s.savingWhitelist) return
        val normalized = ip.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        if (enabled && normalized.isBlank()) {
            _state.update { it.copy(message = "请填写白名单 IP") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(savingWhitelist = true, message = null) }
            runCatching {
                repository.api().updateApiWhitelist(
                    id = id,
                    request = ApiWhitelistRequest(
                        status = if (enabled) 1 else 0,
                        ip = if (enabled) normalized else null,
                    ),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update { current ->
                        current.copy(
                            savingWhitelist = false,
                            keys = current.keys.map {
                                if (it.id == id) {
                                    it.copy(status = if (enabled) 1 else 0, ip = if (enabled) normalized else "")
                                } else {
                                    it
                                }
                            },
                            message = response.msg.ifBlank { "保存成功" },
                        )
                    }
                } else {
                    _state.update {
                        it.copy(savingWhitelist = false, message = response.msg.ifBlank { "保存失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(savingWhitelist = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun delete(id: Long) {
        val s = _state.value
        if (s.deleting) return
        viewModelScope.launch {
            _state.update { it.copy(deleting = true, message = null) }
            runCatching { repository.api().deleteApiKey(id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update { current ->
                            val remaining = current.keys.filterNot { it.id == id }
                            current.copy(
                                deleting = false,
                                keys = remaining,
                                count = (current.count - 1).coerceAtLeast(remaining.size),
                                message = response.msg.ifBlank { "删除成功" },
                            )
                        }
                        refreshList()
                    } else {
                        _state.update {
                            it.copy(deleting = false, message = response.msg.ifBlank { "删除失败" })
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(deleting = false, message = e.message ?: "网络异常") }
                }
        }
    }
}
