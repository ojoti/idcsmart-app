package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.TrafficWarningUpdate
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

val TRAFFIC_MODULES = listOf("mf_cloud" to "魔方云", "mf_dcim" to "DCIM")
private val TRAFFIC_PERCENTS = listOf(5, 10, 15, 20)

data class TrafficWarningUiState(
    val loading: Boolean = true,
    val module: String = "mf_cloud",
    val warningSwitch: Boolean = false,
    val leavePercent: Int = 10,
    val saving: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class TrafficWarningViewModel @Inject constructor(
    private val repository: AccountRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(TrafficWarningUiState())
    val state: StateFlow<TrafficWarningUiState> = _state.asStateFlow()

    fun load() {
        val module = _state.value.module
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null) }
            runCatching { repository.api().trafficWarning(module) }
                .onSuccess { response ->
                    if (_state.value.module != module) return@onSuccess
                    if (response.status != 200) {
                        _state.update {
                            it.copy(loading = false, message = response.msg.ifBlank { "加载失败" })
                        }
                        return@onSuccess
                    }
                    val data = response.data
                    _state.update {
                        it.copy(
                            loading = false,
                            warningSwitch = data?.warningSwitch == 1,
                            leavePercent = data?.leavePercent?.takeIf { p -> p in TRAFFIC_PERCENTS } ?: 10,
                        )
                    }
                }.onFailure { e ->
                    if (_state.value.module != module) return@onFailure
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun selectModule(module: String) {
        if (_state.value.module == module) return
        _state.update {
            it.copy(module = module, loading = true, warningSwitch = false, leavePercent = 10, message = null)
        }
        load()
    }

    fun setWarningSwitch(value: Boolean) = _state.update {
        it.copy(warningSwitch = value, message = null)
    }

    fun setLeavePercent(percent: Int) = _state.update {
        if (percent in TRAFFIC_PERCENTS) it.copy(leavePercent = percent, message = null) else it
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun save() {
        val s = _state.value
        if (s.saving || s.loading) return
        viewModelScope.launch {
            _state.update { it.copy(saving = true, message = null) }
            runCatching {
                repository.api().updateTrafficWarning(
                    TrafficWarningUpdate(
                        module = s.module,
                        warningSwitch = if (s.warningSwitch) 1 else 0,
                        leavePercent = if (s.warningSwitch) s.leavePercent else 0,
                    ),
                )
            }.onSuccess { response ->
                _state.update {
                    it.copy(
                        saving = false,
                        message = if (response.status == 200) {
                            response.msg.ifBlank { "保存成功" }
                        } else {
                            response.msg.ifBlank { "保存失败" }
                        },
                    )
                }
            }.onFailure { e ->
                _state.update { it.copy(saving = false, message = e.message ?: "网络异常") }
            }
        }
    }
}
