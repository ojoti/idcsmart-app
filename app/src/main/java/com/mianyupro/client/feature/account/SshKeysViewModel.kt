package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.plugin.PluginRepository
import com.mianyupro.client.core.plugin.SshKeyCreateRequest
import com.mianyupro.client.core.plugin.SshKeyItem
import com.mianyupro.client.core.plugin.SshKeyUpdateRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SshKeysUiState(
    val loading: Boolean = true,
    val keys: List<SshKeyItem> = emptyList(),
    val count: Int = 0,
    val dialogVisible: Boolean = false,
    val editingId: Long? = null,
    val formName: String = "",
    val formPublicKey: String = "",
    val formError: String? = null,
    val saving: Boolean = false,
    val deleting: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class SshKeysViewModel @Inject constructor(
    private val repository: PluginRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SshKeysUiState())
    val state: StateFlow<SshKeysUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.keys.isEmpty(), message = null) }
            runCatching { repository.api().sshKeys(page = 1, limit = 50) }
                .onSuccess { response ->
                    val data = response.data
                    if (response.status == 200 && data != null) {
                        _state.update {
                            it.copy(loading = false, keys = data.list, count = data.count)
                        }
                    } else {
                        _state.update {
                            it.copy(loading = false, message = response.msg.ifBlank { "加载失败" })
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(loading = false, message = actionError(e)) }
                }
        }
    }

    fun openCreate() {
        _state.update {
            it.copy(
                dialogVisible = true,
                editingId = null,
                formName = "",
                formPublicKey = "",
                formError = null,
            )
        }
    }

    fun openEdit(item: SshKeyItem) {
        _state.update {
            it.copy(
                dialogVisible = true,
                editingId = item.id,
                formName = item.name,
                formPublicKey = item.publicKey,
                formError = null,
            )
        }
    }

    fun setFormName(value: String) = _state.update {
        it.copy(formName = value.take(10), formError = null)
    }

    fun setFormPublicKey(value: String) = _state.update {
        it.copy(formPublicKey = value, formError = null)
    }

    fun closeDialog() {
        if (_state.value.saving) return
        _state.update { it.copy(dialogVisible = false, formError = null) }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun save() {
        val s = _state.value
        if (s.saving) return
        val name = s.formName.trim()
        val publicKey = s.formPublicKey.trim()
        val error = when {
            name.isBlank() -> "请输入密钥名称"
            name.length > 10 -> "名称最多 10 个字符"
            publicKey.isBlank() -> "请输入 SSH 公钥"
            SshKeyPrefixes.none { publicKey.startsWith(it) } -> "公钥格式不正确（支持 ssh-rsa / ecdsa-sha2-nistp256 / ssh-ed25519）"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(formError = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, formError = null) }
            runCatching {
                if (s.editingId == null) {
                    repository.api().createSshKey(SshKeyCreateRequest(name, publicKey))
                } else {
                    repository.api().updateSshKey(
                        id = s.editingId,
                        request = SshKeyUpdateRequest(s.editingId, name, publicKey),
                    )
                }
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update {
                        it.copy(
                            saving = false,
                            dialogVisible = false,
                            message = response.msg.ifBlank { "保存成功" },
                        )
                    }
                    refreshList()
                } else {
                    _state.update {
                        it.copy(saving = false, formError = response.msg.ifBlank { "保存失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(saving = false, formError = actionError(e)) }
            }
        }
    }

    fun delete(id: Long) {
        val s = _state.value
        if (s.deleting) return
        viewModelScope.launch {
            _state.update { it.copy(deleting = true, message = null) }
            runCatching { repository.api().deleteSshKey(id) }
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
                    } else {
                        _state.update {
                            it.copy(deleting = false, message = response.msg.ifBlank { "删除失败" })
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(deleting = false, message = actionError(e)) }
                }
        }
    }

    private fun refreshList() {
        viewModelScope.launch {
            runCatching { repository.api().sshKeys(page = 1, limit = 50) }
                .onSuccess { response ->
                    val data = response.data
                    if (response.status == 200 && data != null) {
                        _state.update { it.copy(keys = data.list, count = data.count) }
                    }
                }
        }
    }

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

    companion object {
        val SshKeyPrefixes = listOf("ssh-rsa ", "ecdsa-sha2-nistp256 ", "ssh-ed25519 ")
    }
}
