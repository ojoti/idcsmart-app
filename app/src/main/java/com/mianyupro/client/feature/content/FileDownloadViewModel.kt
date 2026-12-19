package com.mianyupro.client.feature.content

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.plugin.DownloadFileItem
import com.mianyupro.client.core.plugin.FileFolderItem
import com.mianyupro.client.core.plugin.PluginRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FileDownloadUiState(
    val loading: Boolean = true,
    val folders: List<FileFolderItem> = emptyList(),
    val selectedFolderId: Long? = null,
    val files: List<DownloadFileItem> = emptyList(),
    val loadingFiles: Boolean = false,
    val downloadingId: Long? = null,
    val openUrl: String? = null,
    val message: String? = null,
)

@HiltViewModel
class FileDownloadViewModel @Inject constructor(
    private val repository: PluginRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(FileDownloadUiState())
    val state: StateFlow<FileDownloadUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null) }
            runCatching {
                val foldersResp = repository.api().fileFolders()
                val filesResp = repository.api().files(folderId = _state.value.selectedFolderId, page = 1, limit = 50)
                foldersResp to filesResp
            }.onSuccess { (foldersResp, filesResp) ->
                val folders = foldersResp.data?.list.orEmpty()
                val filesData = filesResp.data
                _state.update {
                    it.copy(
                        loading = false,
                        folders = folders,
                        files = filesData?.list.orEmpty(),
                        message = when {
                            foldersResp.status != 200 -> foldersResp.msg.ifBlank { "加载失败" }
                            filesResp.status != 200 -> filesResp.msg.ifBlank { "加载失败" }
                            else -> it.message
                        },
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = actionError(e)) }
            }
        }
    }

    fun selectFolder(folderId: Long?) {
        if (_state.value.selectedFolderId == folderId) return
        _state.update { it.copy(selectedFolderId = folderId) }
        reloadFiles()
    }

    private fun reloadFiles() {
        viewModelScope.launch {
            _state.update { it.copy(loadingFiles = true, message = null) }
            runCatching {
                repository.api().files(
                    folderId = _state.value.selectedFolderId,
                    page = 1,
                    limit = 50,
                )
            }.onSuccess { response ->
                val data = response.data
                if (response.status == 200 && data != null) {
                    _state.update {
                        it.copy(loadingFiles = false, files = data.list)
                    }
                } else {
                    _state.update {
                        it.copy(loadingFiles = false, message = response.msg.ifBlank { "加载失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loadingFiles = false, message = actionError(e)) }
            }
        }
    }

    fun download(id: Long) {
        if (_state.value.downloadingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(downloadingId = id, message = null) }
            runCatching { repository.api().fileDownload(id) }
                .onSuccess { response ->
                    val url = response.data?.url.orEmpty()
                    if (response.status == 200 && url.isNotBlank()) {
                        _state.update { it.copy(downloadingId = null, openUrl = url) }
                    } else {
                        _state.update {
                            it.copy(
                                downloadingId = null,
                                message = response.msg.ifBlank { "获取下载地址失败" },
                            )
                        }
                    }
                }.onFailure { e ->
                    _state.update { it.copy(downloadingId = null, message = actionError(e)) }
                }
        }
    }

    fun consumeOpenUrl() = _state.update { it.copy(openUrl = null) }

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
