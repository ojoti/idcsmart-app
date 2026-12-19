package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.plugin.ConsultRequest
import com.mianyupro.client.core.plugin.PluginRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConsultUiState(
    val loading: Boolean = true,
    val contact: String = "",
    val company: String = "",
    val phone: String = "",
    val email: String = "",
    val matter: String = "",
    val submitting: Boolean = false,
    val submitted: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class ConsultViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val pluginRepository: PluginRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ConsultUiState())
    val state: StateFlow<ConsultUiState> = _state.asStateFlow()

    fun prefill() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching { accountRepository.api().account() }
                .onSuccess { response ->
                    val account = response.data?.account
                    _state.update {
                        if (account == null) {
                            it.copy(loading = false)
                        } else {
                            it.copy(
                                loading = false,
                                contact = it.contact.ifBlank { account.username },
                                company = it.company.ifBlank { account.company },
                                phone = it.phone.ifBlank {
                                    if (account.phone.isNotBlank()) "+${account.phoneCode}${account.phone}" else ""
                                },
                                email = it.email.ifBlank { account.email },
                            )
                        }
                    }
                }.onFailure {
                    _state.update { it.copy(loading = false) }
                }
        }
    }

    fun setContact(value: String) = _state.update { it.copy(contact = value.take(255)) }

    fun setCompany(value: String) = _state.update { it.copy(company = value.take(255)) }

    fun setPhone(value: String) = _state.update { it.copy(phone = value.take(20)) }

    fun setEmail(value: String) = _state.update { it.copy(email = value.take(255)) }

    fun setMatter(value: String) = _state.update { it.copy(matter = value.take(1000)) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val contact = s.contact.trim()
        val company = s.company.trim()
        val phone = s.phone.trim()
        val email = s.email.trim()
        val matter = s.matter.trim()
        val error = when {
            contact.isBlank() -> "请输入联系人"
            phone.isBlank() && email.isBlank() -> "手机号码和邮箱至少填写一项"
            phone.length > 20 -> "手机号码最多 20 个字符"
            email.isNotBlank() && !EmailPattern.matches(email) -> "邮箱格式不正确"
            matter.isBlank() -> "请输入咨询内容"
            matter.length > 1000 -> "咨询内容最多 1000 个字符"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching {
                pluginRepository.api().consult(
                    ConsultRequest(
                        contact = contact,
                        company = company.ifBlank { null },
                        phone = phone.ifBlank { null },
                        email = email.ifBlank { null },
                        matter = matter,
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
        _state.update { it.copy(submitted = false, matter = "") }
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

    companion object {
        private val EmailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")
    }
}
