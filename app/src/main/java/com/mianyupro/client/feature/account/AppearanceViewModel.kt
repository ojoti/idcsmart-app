package com.mianyupro.client.feature.account

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.ui.glass.DevicePerformance
import com.mianyupro.client.core.ui.glass.GlassMode
import com.mianyupro.client.core.ui.glass.GlassQuality
import com.mianyupro.client.core.ui.glass.GlassSettingsStore
import com.mianyupro.client.core.ui.glass.resolveGlassQuality
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppearanceUiState(
    val mode: GlassMode = GlassMode.AUTO,
    val detected: GlassQuality = GlassQuality.LITE,
    val effective: GlassQuality = GlassQuality.LITE,
    val deviceSummary: String = "",
    val downgraded: Boolean = false,
)

@HiltViewModel
class AppearanceViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val glassSettings: GlassSettingsStore,
) : ViewModel() {

    private val snapshot = DevicePerformance.snapshot(context)
    private val detected = DevicePerformance.detect(snapshot)
    private val deviceSummary = DevicePerformance.describe(snapshot)

    private val _state = MutableStateFlow(AppearanceUiState())
    val state: StateFlow<AppearanceUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            glassSettings.load()
            combine(glassSettings.mode, glassSettings.autoDowngrade) { mode, downgrade ->
                AppearanceUiState(
                    mode = mode,
                    detected = detected,
                    effective = resolveGlassQuality(mode, detected, downgrade),
                    deviceSummary = deviceSummary,
                    downgraded = mode == GlassMode.AUTO && downgrade > 0,
                )
            }.collect { _state.value = it }
        }
    }

    fun setMode(mode: GlassMode) {
        glassSettings.setMode(mode)
    }
}
