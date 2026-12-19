package com.mianyupro.client.core.config

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

val Context.appDataStore by preferencesDataStore("app_config")

@Singleton
class ConfigRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cached: AppConfig? = null

    private val overrideKey = stringPreferencesKey("base_url_override")

    fun get(): AppConfig = cached ?: loadFromAssets().also { cached = it }

    fun baseUrlSync(): String = get().baseUrl

    fun overrideBaseUrl(url: String) {
        val normalized = url.trim().trimEnd('/') + "/"
        cached = get().copy(baseUrl = normalized)
        scope.launch { context.appDataStore.edit { it[overrideKey] = normalized } }
    }

    suspend fun applyStoredOverride() {
        context.appDataStore.data.first()[overrideKey]?.let { url ->
            cached = get().copy(baseUrl = url)
        }
    }

    private fun loadFromAssets(): AppConfig {
        val text = context.assets.open("app_config.json").bufferedReader().use { it.readText() }
        return AppConfig.parse(text)
    }
}