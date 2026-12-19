package com.mianyupro.client.core.host

import com.mianyupro.client.core.auth.TokenStore
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.network.ApiClient
import com.mianyupro.client.core.network.SessionEvents
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HostRepository @Inject constructor(
    private val configRepository: ConfigRepository,
    private val tokenStore: TokenStore,
    private val sessionEvents: SessionEvents,
) {
    @Volatile
    private var cached: Pair<String, HostApi>? = null

    fun api(): HostApi {
        val base = configRepository.get().apiBase
        cached?.let { if (it.first == base) return it.second }
        val retrofit = ApiClient.create(
            baseUrl = base,
            tokenProvider = { tokenStore.token() },
            sessionEvents = sessionEvents,
        )
        val service = retrofit.create(HostApi::class.java)
        cached = base to service
        return service
    }
}
