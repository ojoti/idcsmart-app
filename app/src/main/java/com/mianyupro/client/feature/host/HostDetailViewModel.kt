package com.mianyupro.client.feature.host

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.host.HostDetail
import com.mianyupro.client.core.host.HostIpData
import com.mianyupro.client.core.host.HostNotesRequest
import com.mianyupro.client.core.host.HostRepository
import com.mianyupro.client.core.host.HostSpecificInfo
import com.mianyupro.client.core.host.SuspendRequest
import com.mianyupro.client.core.host.resolveHostModulePrefix
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HostDetailUiState(
    val loading: Boolean = true,
    val host: HostDetail? = null,
    val ip: HostIpData? = null,
    val specific: HostSpecificInfo? = null,
    val module: String? = null,
    val prefix: String? = null,
    val saving: Boolean = false,
    val viewHtml: String? = null,
    val message: String? = null,
)

@HiltViewModel
class HostDetailViewModel @Inject constructor(
    private val repository: HostRepository,
    private val configRepository: ConfigRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HostDetailUiState())
    val state: StateFlow<HostDetailUiState> = _state.asStateFlow()

    fun baseUrl(): String = configRepository.get().baseUrl

    fun load(id: Long, module: String?) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, module = module) }
            runCatching {
                val hostResp = repository.api().host(id)
                val ipResp = runCatching { repository.api().hostIp(id) }.getOrNull()
                val specificResp = runCatching { repository.api().specificInfo(id) }.getOrNull()
                Triple(hostResp, ipResp, specificResp)
            }.onSuccess { (hostResp, ipResp, specificResp) ->
                if (hostResp.status == 200) {
                    val host = hostResp.data?.host
                    val prefix = if (host != null) {
                        resolveHostModulePrefix(module ?: host.module, host.agent)
                    } else null
                    _state.update {
                        it.copy(
                            loading = false,
                            host = host,
                            ip = ipResp?.data,
                            specific = specificResp?.data,
                            prefix = prefix,
                        )
                    }
                } else {
                    _state.update {
                        it.copy(loading = false, message = hostResp.msg.ifBlank { "加载失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun updateNotes(notes: String) {
        val host = _state.value.host ?: return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            runCatching { repository.api().updateNotes(host.id, HostNotesRequest(notes)) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                saving = false,
                                host = it.host?.copy(notes = notes),
                                message = response.msg.ifBlank { "备注已保存" },
                            )
                        }
                    } else {
                        _state.update { it.copy(saving = false, message = response.msg) }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(saving = false, message = e.message) }
                }
        }
    }

    fun toggleSuspend() {
        val host = _state.value.host ?: return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            runCatching {
                if (host.status == "Suspended") {
                    repository.api().unsuspend(host.id)
                } else {
                    repository.api().suspend(host.id, SuspendRequest("other", "用户自助暂停"))
                }
            }.onSuccess { response ->
                _state.update { it.copy(saving = false, message = response.msg.ifBlank { "操作成功" }) }
                if (response.status == 200) load(host.id, _state.value.module)
            }.onFailure { e ->
                _state.update { it.copy(saving = false, message = e.message) }
            }
        }
    }

    fun requestView() {
        val host = _state.value.host ?: return
        viewModelScope.launch {
            _state.update { it.copy(saving = true) }
            runCatching { repository.api().hostView(host.id) }
                .onSuccess { response ->
                    val content = response.data?.content
                    if (response.status == 200 && !content.isNullOrBlank()) {
                        _state.update { it.copy(saving = false, viewHtml = content) }
                    } else {
                        _state.update {
                            it.copy(saving = false, message = response.msg.ifBlank { "无法打开网页管理页" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(saving = false, message = e.message) }
                }
        }
    }

    fun consumeView() = _state.update { it.copy(viewHtml = null) }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
