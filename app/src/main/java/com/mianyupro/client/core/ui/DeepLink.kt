package com.mianyupro.client.core.ui

import android.net.Uri
import java.util.Locale

sealed interface DeepLink {
    data class Host(val id: Long) : DeepLink
    data class Order(val id: Long) : DeepLink
    data class Ticket(val id: Long) : DeepLink
    data class Product(val id: Long) : DeepLink

    companion object {
        const val SCHEME = "idcsmart"
        const val PATH_PREFIX = "app"

        fun parse(uri: Uri?): DeepLink? = parseString(uri?.toString())

        fun parseString(raw: String?): DeepLink? {
            if (raw.isNullOrBlank()) return null
            val trimmed = raw.trim().substringBefore('#').substringBefore('?')
            val colon = trimmed.indexOf("://")
            if (colon <= 0) return null
            val scheme = trimmed.substring(0, colon).lowercase(Locale.ROOT)
            if (scheme != SCHEME && scheme != "http" && scheme != "https") return null
            val rest = trimmed.substring(colon + 3)
            val slash = rest.indexOf('/')
            val host = (if (slash >= 0) rest.substring(0, slash) else rest).lowercase(Locale.ROOT)
            val path = if (slash >= 0) rest.substring(slash + 1) else ""
            val rawSegments = path.split('/').filter { it.isNotBlank() }
            val segments = if (scheme == SCHEME) {
                listOf(host) + rawSegments
            } else {
                val appIndex = rawSegments.indexOfFirst { it.equals(PATH_PREFIX, ignoreCase = true) }
                if (appIndex >= 0) rawSegments.drop(appIndex + 1) else rawSegments
            }
            if (segments.size < 2) return null
            val route = segments[segments.size - 2].lowercase(Locale.ROOT)
            val id = segments.last().toLongOrNull()?.takeIf { it > 0 } ?: return null
            return when (route) {
                "host" -> Host(id)
                "order" -> Order(id)
                "ticket" -> Ticket(id)
                "product" -> Product(id)
                else -> null
            }
        }
    }
}
