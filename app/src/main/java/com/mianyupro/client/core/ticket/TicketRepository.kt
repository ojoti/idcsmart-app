package com.mianyupro.client.core.ticket

import com.mianyupro.client.core.auth.TokenStore
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.network.ApiClient
import com.mianyupro.client.core.network.SessionEvents
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TicketRepository @Inject constructor(
    private val configRepository: ConfigRepository,
    private val tokenStore: TokenStore,
    private val sessionEvents: SessionEvents,
) {
    @Volatile
    private var cached: Pair<String, TicketApi>? = null

    fun api(): TicketApi {
        val base = configRepository.get().apiBase
        cached?.let { if (it.first == base) return it.second }
        val retrofit = ApiClient.create(
            baseUrl = base,
            tokenProvider = { tokenStore.token() },
            sessionEvents = sessionEvents,
        )
        val service = retrofit.create(TicketApi::class.java)
        cached = base to service
        return service
    }
}
