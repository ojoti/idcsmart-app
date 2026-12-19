package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountDetail
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.auth.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AccountUiState(
    val loading: Boolean = true,
    val account: AccountDetail? = null,
    val message: String? = null,
)

@HiltViewModel
class AccountViewModel @Inject constructor(
    private val accountRepository: AccountRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AccountUiState())
    val state: StateFlow<AccountUiState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(loading = it.account == null, message = null) }
            runCatching { accountRepository.api().account() }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(loading = false, account = response.data?.account ?: it.account)
                        }
                    } else {
                        _state.update {
                            it.copy(
                                loading = false,
                                message = response.msg.ifBlank { "加载失败" },
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(loading = false, message = e.message ?: "网络异常")
                    }
                }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
        }
    }
}
