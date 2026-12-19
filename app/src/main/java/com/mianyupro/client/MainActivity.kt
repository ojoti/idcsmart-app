package com.mianyupro.client

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.auth.AppLockStore
import com.mianyupro.client.core.auth.TokenStore
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.ui.AppLockScreen
import com.mianyupro.client.core.ui.AppNav
import com.mianyupro.client.core.ui.DeepLink
import com.mianyupro.client.core.ui.theme.IdcTheme
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tokenStore: TokenStore

    @Inject
    lateinit var configRepository: ConfigRepository

    @Inject
    lateinit var appLockStore: AppLockStore

    private val pendingDeepLink = MutableStateFlow<DeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            pendingDeepLink.value = DeepLink.parse(intent?.data)
        }
        setContent {
            IdcTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val loaded by tokenStore.loaded.collectAsStateWithLifecycle()
                    val lockLoaded by appLockStore.loaded.collectAsStateWithLifecycle()
                    val token by tokenStore.tokenFlow.collectAsStateWithLifecycle()
                    val locked by appLockStore.locked.collectAsStateWithLifecycle()
                    val deepLink by pendingDeepLink.collectAsStateWithLifecycle()

                    LaunchedEffect(Unit) {
                        configRepository.applyStoredOverride()
                        tokenStore.load()
                        appLockStore.load()
                    }
                    LaunchedEffect(token, lockLoaded) {
                        if (lockLoaded && token.isNullOrBlank()) appLockStore.unlock()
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
