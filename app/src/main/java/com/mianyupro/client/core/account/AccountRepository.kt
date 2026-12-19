package com.mianyupro.client.core.account

import com.mianyupro.client.core.auth.TokenStore
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.network.ApiClient
import com.mianyupro.client.core.network.SessionEvents
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountRepository @Inject constructor(
    private val configRepository: ConfigRepository,
    private val tokenStore: TokenStore,
    private val sessionEvents: SessionEvents,
) {
    @Volatile
    private var cached: Pair<String, AccountApi>? = null

    fun api(): AccountApi {
        val base = configRepository.get().apiBase
        cached?.let { if (it.first == base) return it.second }
        val retrofit = ApiClient.create(
            baseUrl = base,
            tokenProvider = { tokenStore.token() },
            sessionEvents = sessionEvents,
        )
        val service = retrofit.create(AccountApi::class.java)
        cached = base to service
        return service
    }
}
