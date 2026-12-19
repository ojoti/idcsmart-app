package com.mianyupro.client.core.auth

import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mianyupro.client.core.config.appDataStore
import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val box: SecretBox = AndroidKeystoreSecretBox()
    private val key = stringPreferencesKey("jwt_sealed")

    private val _tokenFlow = MutableStateFlow<String?>(null)
    val tokenFlow: StateFlow<String?> = _tokenFlow

    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded

    @Volatile
    private var cached: String? = null

    fun token(): String? = cached

    fun save(jwt: String) {
        cached = jwt
        _tokenFlow.value = jwt
        val sealed = box.seal(jwt)
        scope.launch { context.appDataStore.edit { it[key] = sealed } }
    }

    fun clear() {
        cached = null
        _tokenFlow.value = null
        scope.launch { context.appDataStore.edit { it.remove(key) } }
    }

    suspend fun load() {
        if (_loaded.value) return
        val sealed = context.appDataStore.data.first()[key]
        if (!sealed.isNullOrBlank()) {
            cached = box.open(sealed)
            _tokenFlow.value = cached
        }
        _loaded.value = true
    }
}