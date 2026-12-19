package com.mianyupro.client.feature.ticket

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.ticket.TicketAttachment
import com.mianyupro.client.core.ticket.TicketCreateRequest
import com.mianyupro.client.core.ticket.TicketRepository
import com.mianyupro.client.core.ticket.TicketType
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

data class TicketCreateUiState(
    val loadingTypes: Boolean = true,
    val types: List<TicketType> = emptyList(),
    val typeId: Long = 0,
    val title: String = "",
    val content: String = "",
    val attachments: List<TicketAttachment> = emptyList(),
    val uploading: Boolean = false,
    val submitting: Boolean = false,
    val message: String? = null,
    val createdId: Long? = null,
)

@HiltViewModel
class TicketCreateViewModel @Inject constructor(
    private val repository: TicketRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(TicketCreateUiState())
    val state: StateFlow<TicketCreateUiState> = _state.asStateFlow()

    fun loadTypes() {
        if (_state.value.types.isNotEmpty() || _state.value.loadingTypes && _state.value.message != null) return
        viewModelScope.launch {
            _state.update { it.copy(loadingTypes = true) }
            runCatching { repository.api().types() }
                .onSuccess { response ->
                    val list = response.data?.list.orEmpty()
                    _state.update {
                        it.copy(
                            loadingTypes = false,
                            types = list,
                            typeId = if (it.typeId == 0L) list.firstOrNull()?.id ?: 0L else it.typeId,
                            message = if (response.status != 200) response.msg else it.message,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loadingTypes = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun setTitle(value: String) = _state.update { it.copy(title = value) }

    fun setContent(value: String) = _state.update { it.copy(content = value) }

    fun selectType(id: Long) = _state.update { it.copy(typeId = id) }

    fun addAttachment(uri: Uri) {
        if (_state.value.uploading) return
        viewModelScope.launch {
            _state.update { it.copy(uploading = true) }
            runCatching {
                val resolver = context.contentResolver
                val name = queryDisplayName(uri) ?: "file_${System.currentTimeMillis()}"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("无法读取文件")
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                val part = MultipartBody.Part.createFormData(
                    "file",
                    name,
                    bytes.toRequestBody(mime.toMediaTypeOrNull()),
                )
                repository.api().upload(part)
            }.onSuccess { response ->
                val result = response.data
                if (response.status == 200 && result != null && result.saveName.isNotBlank()) {
                    val attachment = TicketAttachment(
                        url = result.imageUrl,
                        name = result.saveName.substringAfterLast("^", result.saveName),
                        saveName = result.saveName,
                    )
                    _state.update { it.copy(uploading = false, attachments = it.attachments + attachment) }
                } else {
                    _state.update {
                        it.copy(uploading = false, message = response.msg.ifBlank { "上传失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(uploading = false, message = e.message ?: "上传失败") }
            }
        }
    }

    fun removeAttachment(saveName: String) {
        _state.update { state ->
            state.copy(attachments = state.attachments.filterNot { it.saveName == saveName })
        }
    }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        if (s.title.isBlank()) {
            _state.update { it.copy(message = "请输入工单主题") }
            return
        }
        if (s.typeId <= 0) {
            _state.update { it.copy(message = "请选择工单类型") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true) }
            runCatching {
                repository.api().create(
                    TicketCreateRequest(
                        title = s.title.trim(),
                        ticketTypeId = s.typeId,
                        content = s.content.trim(),
                        attachment = s.attachments.map { it.saveName },
                    ),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    val id = parseCreatedId(response.data)
                    _state.update {
                        it.copy(
                            submitting = false,
                            createdId = id,
                            message = response.msg.ifBlank { "提交成功" },
                        )
                    }
                } else {
                    _state.update {
                        it.copy(submitting = false, message = response.msg.ifBlank { "提交失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(submitting = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun consumeCreated() {
        _state.update {
            it.copy(
                createdId = null,
                title = "",
                content = "",
                attachments = emptyList(),
            )
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun parseCreatedId(data: Any?): Long = when (data) {
        is JsonPrimitive -> data.contentOrNull?.toLongOrNull() ?: 0L
        is JsonObject -> (data["id"] as? JsonPrimitive)?.contentOrNull?.toLongOrNull() ?: 0L
        else -> 0L
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull()
}
