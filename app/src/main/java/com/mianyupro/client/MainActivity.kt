package com.mianyupro.client

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.auth.AppLockStore
import com.mianyupro.client.core.auth.TokenStore
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.ui.AppLockScreen
import com.mianyupro.client.core.ui.AppNav
import com.mianyupro.client.core.ui.DeepLink
import com.mianyupro.client.core.ui.glass.DevicePerformance
import com.mianyupro.client.core.ui.glass.GlassMode
import com.mianyupro.client.core.ui.glass.GlassQuality
import com.mianyupro.client.core.ui.glass.GlassSettingsStore
import com.mianyupro.client.core.ui.glass.measureAverageFrameMillis
import com.mianyupro.client.core.ui.glass.resolveGlassQuality
import com.mianyupro.client.core.ui.theme.IdcTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

private const val JANK_FRAME_MILLIS = 24f

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tokenStore: TokenStore

    @Inject
    lateinit var configRepository: ConfigRepository

    @Inject
    lateinit var appLockStore: AppLockStore

    @Inject
    lateinit var glassSettings: GlassSettingsStore

    private val pendingDeepLink = MutableStateFlow<DeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            pendingDeepLink.value = DeepLink.parse(intent?.data)
        }
        setContent {
            val glassMode by glassSettings.mode.collectAsStateWithLifecycle()
            val glassDowngrade by glassSettings.autoDowngrade.collectAsStateWithLifecycle()
            val detectedQuality = remember {
                DevicePerformance.detect(DevicePerformance.snapshot(applicationContext))
            }
            val glassQuality = resolveGlassQuality(glassMode, detectedQuality, glassDowngrade)

            IdcTheme(glassQuality = glassQuality) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = if (glassQuality == GlassQuality.LITE) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        Color.Transparent
                    },
                ) {
                    val loaded by tokenStore.loaded.collectAsStateWithLifecycle()
                    val lockLoaded by appLockStore.loaded.collectAsStateWithLifecycle()
                    val token by tokenStore.tokenFlow.collectAsStateWithLifecycle()
                    val locked by appLockStore.locked.collectAsStateWithLifecycle()
                    val deepLink by pendingDeepLink.collectAsStateWithLifecycle()

                    LaunchedEffect(Unit) {
                        configRepository.applyStoredOverride()
                        tokenStore.load()
                        appLockStore.load()
                        glassSettings.load()
                    }
                    LaunchedEffect(token, lockLoaded) {
                        if (lockLoaded && token.isNullOrBlank()) appLockStore.unlock()
                    }
                    LaunchedEffect(glassQuality, glassMode) {
                        if (glassMode == GlassMode.AUTO && glassQuality != GlassQuality.LITE) {
                            if (measureAverageFrameMillis() > JANK_FRAME_MILLIS) {
                                glassSettings.recordAutoDowngrade()
                            }
                        }
                    }

                    when {
                        !loaded || !lockLoaded -> Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }

                        !token.isNullOrBlank() && locked -> AppLockScreen(
                            onUnlocked = appLockStore::unlock,
                            onLogout = {
                                appLockStore.unlock()
                                tokenStore.clear()
                            },
                        )

                        else -> key(!token.isNullOrBlank()) {
                            AppNav(
                                startLoggedIn = !token.isNullOrBlank(),
                                deepLink = deepLink,
                                onDeepLinkConsumed = { pendingDeepLink.value = null },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val link = DeepLink.parse(intent.data) ?: return
        pendingDeepLink.value = link
    }
}
