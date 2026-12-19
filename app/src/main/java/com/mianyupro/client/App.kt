package com.mianyupro.client

import android.app.Application
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.mianyupro.client.core.auth.AppLockStore
import com.mianyupro.client.core.auth.TokenStore
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class App : Application() {

    @Inject
    lateinit var tokenStore: TokenStore

    @Inject
    lateinit var appLockStore: AppLockStore

    override fun onCreate() {
        super.onCreate()
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                if (!tokenStore.token().isNullOrBlank()) appLockStore.lock()
            }
        })
    }
}
