package com.mianyupro.client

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
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mianyupro.client.core.auth.TokenStore
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.ui.AppNav
import com.mianyupro.client.core.ui.theme.IdcTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var tokenStore: TokenStore

    @Inject
    lateinit var configRepository: ConfigRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IdcTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val loaded by tokenStore.loaded.collectAsStateWithLifecycle()
                    val token by tokenStore.tokenFlow.collectAsStateWithLifecycle()

                    LaunchedEffect(Unit) {
                        configRepository.applyStoredOverride()
                        tokenStore.load()
                    }

                    if (!loaded) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    } else {
                        key(!token.isNullOrBlank()) {
                            AppNav(startLoggedIn = !token.isNullOrBlank())
                        }
                    }
                }
            }
        }
    }
}