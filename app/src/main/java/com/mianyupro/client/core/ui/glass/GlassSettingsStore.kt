package com.mianyupro.client.core.ui.glass

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mianyupro.client.core.config.appDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GlassSettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val modeKey = stringPreferencesKey("glass_mode")
    private val downgradeKey = intPreferencesKey("glass_auto_downgrade")

    private val _mode = MutableStateFlow(GlassMode.AUTO)
    val mode: StateFlow<GlassMode> = _mode.asStateFlow()

    private val _autoDowngrade = MutableStateFlow(0)
    val autoDowngrade: StateFlow<Int> = _autoDowngrade.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    @Volatile
    private var loadedOnce = false

    suspend fun load() {
        if (loadedOnce) return
        val prefs = runCatching { context.appDataStore.data.first() }.getOrNull()
        _mode.value = prefs?.get(modeKey)
            ?.let { stored -> runCatching { GlassMode.valueOf(stored) }.getOrNull() }
            ?: GlassMode.AUTO
        _autoDowngrade.value = prefs?.get(downgradeKey) ?: 0
        loadedOnce = true
        _loaded.value = true
    }

    fun setMode(mode: GlassMode) {
        _mode.value = mode
        _autoDowngrade.value = 0
        scope.launch {
            context.appDataStore.edit {
                it[modeKey] = mode.name
                it[downgradeKey] = 0
            }
        }
    }

    fun recordAutoDowngrade() {
        val next = (_autoDowngrade.value + 1).coerceAtMost(2)
        _autoDowngrade.value = next
        scope.launch { context.appDataStore.edit { it[downgradeKey] = next } }
    }
}
