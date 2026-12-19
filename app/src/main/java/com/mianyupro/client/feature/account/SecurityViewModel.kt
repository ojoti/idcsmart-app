package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountDetail
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.auth.AppLockStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SecurityUiState(
    val loading: Boolean = true,
    val account: AccountDetail? = null,
    val prohibited: Set<String> = emptySet(),
    val message: String? = null,
    val appLockEnabled: Boolean = false,
    val appLockAvailable: Boolean = true,
)

@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val repository: AccountRepository,
    private val appLockStore: AppLockStore,
) : ViewModel() {

    private val _state = MutableStateFlow(SecurityUiState())
    val state: StateFlow<SecurityUiState> = _state.asStateFlow()

    fun load() {
        _state.update {
            it.copy(
                loading = it.account == null,
                message = null,
                appLockEnabled = appLockStore.enabled.value,
                appLockAvailable = appLockStore.isAvailable(),
            )
        }
        viewModelScope.launch {
            runCatching {
                val api = repository.api()
                coroutineScope {
                    val accountDef = async { api.account() }
                    val commonDef = async { runCatching { api.common() }.getOrNull() }
                    accountDef.await() to commonDef.await()
                }
            }.onSuccess { (accountResponse, commonResponse) ->
                val account = accountResponse.data?.account
                if (accountResponse.status != 200 || account == null) {
                    _state.update {
                        it.copy(loading = false, message = accountResponse.msg.ifBlank { "加载失败" })
                    }
                    return@onSuccess
                }
                _state.update {
                    it.copy(
                        loading = false,
                        account = account,
                        prohibited = commonResponse?.data?.prohibitedFields.orEmpty(),
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun setAppLock(enabled: Boolean) {
        val available = appLockStore.isAvailable()
        if (enabled && !available) {
            _state.update {
                it.copy(appLockAvailable = false, message = "请先在系统设置中设置锁屏密码或录入指纹")
            }
            return
        }
        appLockStore.setEnabled(enabled)
        _state.update {
            it.copy(
                appLockEnabled = enabled,
                appLockAvailable = available,
                message = if (enabled) "已开启应用锁" else "已关闭应用锁",
            )
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}
