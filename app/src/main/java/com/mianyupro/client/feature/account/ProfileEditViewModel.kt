package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.AccountUpdateRequest
import com.mianyupro.client.core.account.Country
import com.mianyupro.client.core.account.LangOption
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileEditUiState(
    val loading: Boolean = true,
    val saving: Boolean = false,
    val username: String = "",
    val company: String = "",
    val countryId: Long = 0,
    val address: String = "",
    val language: String = "zh-cn",
    val notes: String = "",
    val noticeOpen: Boolean = true,
    val noticeMethod: String = "all",
    val languages: List<LangOption> = emptyList(),
    val countries: List<Country> = emptyList(),
    val message: String? = null,
    val saved: Boolean = false,
)

@HiltViewModel
class ProfileEditViewModel @Inject constructor(
    private val repository: AccountRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileEditUiState())
    val state: StateFlow<ProfileEditUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null) }
            runCatching {
                val api = repository.api()
                coroutineScope {
                    val accountDef = async { api.account() }
                    val commonDef = async { runCatching { api.common() }.getOrNull() }
                    val countryDef = async { runCatching { api.countries(null) }.getOrNull() }
                    Triple(accountDef.await(), commonDef.await(), countryDef.await())
                }
            }.onSuccess { (accountResponse, commonResponse, countryResponse) ->
                val account = accountResponse.data?.account
                if (accountResponse.status != 200 || account == null) {
                    _state.update {
                        it.copy(
                            loading = false,
                            message = accountResponse.msg.ifBlank { "加载失败" },
                        )
                    }
                    return@onSuccess
                }
                _state.update {
                    it.copy(
                        loading = false,
                        username = account.username,
                        company = account.company,
                        countryId = account.countryIdValue,
                        address = account.address,
                        language = account.language.ifBlank { "zh-cn" },
                        notes = account.notes,
                        noticeOpen = account.noticeOpen == 1,
                        noticeMethod = account.noticeMethod.ifBlank { "all" },
                        languages = commonResponse?.data?.languages.orEmpty(),
                        countries = countryResponse?.data?.list.orEmpty(),
                    )
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(loading = false, message = e.message ?: "网络异常")
                }
            }
        }
    }

    fun setUsername(value: String) = _state.update { it.copy(username = value, message = null) }
    fun setCompany(value: String) = _state.update { it.copy(company = value, message = null) }
    fun selectCountry(id: Long) = _state.update { it.copy(countryId = id, message = null) }
    fun setAddress(value: String) = _state.update { it.copy(address = value, message = null) }
    fun selectLanguage(value: String) = _state.update { it.copy(language = value, message = null) }
    fun setNotes(value: String) = _state.update { it.copy(notes = value, message = null) }
    fun setNoticeOpen(value: Boolean) = _state.update { it.copy(noticeOpen = value, message = null) }
    fun setNoticeMethod(value: String) = _state.update { it.copy(noticeMethod = value, message = null) }

    fun save() {
        val s = _state.value
        if (s.saving) return
        val username = s.username.trim()
        val company = s.company.trim()
        val address = s.address.trim()
        val notes = s.notes.trim()
        val error = when {
            username.length > 20 -> "昵称不能超过 20 个字符"
            company.length > 255 -> "公司名称不能超过 255 个字符"
            address.length > 255 -> "地址不能超过 255 个字符"
            notes.length > 1000 -> "备注不能超过 1000 个字符"
            else -> null
        }
        if (error != null) {
            _state.update { it.copy(message = error) }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(saving = true, message = null) }
            runCatching {
                repository.api().updateAccount(
                    AccountUpdateRequest(
                        username = username,
                        company = company,
                        countryId = s.countryId,
                        address = address,
                        language = s.language,
                        notes = notes,
                        noticeOpen = if (s.noticeOpen) 1 else 0,
                        noticeMethod = s.noticeMethod,
                    ),
                )
            }.onSuccess { response ->
                if (response.status == 200) {
                    _state.update {
                        it.copy(saving = false, saved = true, message = response.msg.ifBlank { "保存成功" })
                    }
                } else {
                    _state.update {
                        it.copy(saving = false, message = response.msg.ifBlank { "保存失败" })
                    }
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(saving = false, message = e.message ?: "网络异常")
                }
            }
        }
    }

    fun consumeSaved() = _state.update { it.copy(saved = false) }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
