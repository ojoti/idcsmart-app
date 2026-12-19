package com.mianyupro.client.core.auth

import android.app.KeyguardManager
import android.content.Context
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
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
class AppLockStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val enabledKey = booleanPreferencesKey("app_lock_enabled")

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _locked = MutableStateFlow(false)
    val locked: StateFlow<Boolean> = _locked.asStateFlow()

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()

    @Volatile
    private var loadedOnce = false

    fun isAvailable(): Boolean {
        val biometricOk = BiometricManager.from(context)
            .canAuthenticate(BIOMETRIC_WEAK) == BiometricManager.BIOMETRIC_SUCCESS
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return biometricOk || keyguard?.isDeviceSecure == true
    }

    suspend fun load() {
        if (loadedOnce) return
        val stored = runCatching { context.appDataStore.data.first()[enabledKey] }.getOrNull() ?: false
        _enabled.value = stored
        _locked.value = stored
        loadedOnce = true
        _loaded.value = true
    }

    fun setEnabled(enabled: Boolean) {
        _enabled.value = enabled
        _locked.value = false
        scope.launch { context.appDataStore.edit { it[enabledKey] = enabled } }
    }

    fun lock() {
        if (_enabled.value) _locked.value = true
    }

    fun unlock() {
        _locked.value = false
    }
}
