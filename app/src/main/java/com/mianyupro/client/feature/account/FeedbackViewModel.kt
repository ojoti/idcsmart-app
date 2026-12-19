package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.FeedbackType
import com.mianyupro.client.core.plugin.FeedbackRequest
import com.mianyupro.client.core.plugin.PluginRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FeedbackUiState(
    val loading: Boolean = true,
    val types: List<FeedbackType> = emptyList(),
    val typeId: Int = 0,
    val title: String = "",
    val description: String = "",
    val contact: String = "",
    val submitting: Boolean = false,
    val submitted: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class FeedbackViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val pluginRepository: PluginRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(FeedbackUiState())
    val state: StateFlow<FeedbackUiState> = _state.asStateFlow()

    fun loadTypes() {
        if (_state.value.types.isNotEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching { accountRepository.api().common() }
                .onSuccess { response ->
                    val types = response.data?.feedbackType.orEmpty()
                    _state.update {
                        it.copy(
                            loading = false,
                            types = types,
                            typeId = if (it.typeId == 0) types.firstOrNull()?.id ?: 0 else it.typeId,
                            message = if (response.status != 200) {
                                response.msg.ifBlank { "加载失败" }
                            } else {
                                it.message
                            },
                        )
                    }
                }.onFailure { e ->
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun selectType(id: Int) = _state.update { it.copy(typeId = id) }

    fun setTitle(value: String) = _state.update { it.copy(title = value.take(255)) }

    fun setDescription(value: String) = _state.update { it.copy(description = value) }

    fun setContact(value: String) = _state.update { it.copy(contact = value.take(255)) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val title = s.title.trim()
        val description = s.description.trim()
        val contact = s.contact.trim()
        val error = when {
            s.typeId <= 0 -> "请选择反馈类型"
            title.isBlank() -> "请输入反馈标题"
            title.length > 255 -> "标题最多 255 个字符"
            description.isBlank() -> "请输入详细描述"
            contact.length > 255 -> "联系方式最多 255 个字符"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching {
                pluginRepository.api().feedback(
                    FeedbackRequest(
                        type = s.typeId,
                        title = title,
                        description = description,
                        contact = contact.ifBlank { null },
                    ),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update {
                        it.copy(submitting = false, submitted = true, message = response.msg.ifBlank { "提交成功" })
                    }
                } else {
                    _state.update {
                        it.copy(submitting = false, message = response.msg.ifBlank { "提交失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(submitting = false, message = actionError(e)) }
            }
        }
    }

    fun consumeSubmitted() {
        _state.update {
            it.copy(submitted = false, title = "", description = "", contact = "")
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
