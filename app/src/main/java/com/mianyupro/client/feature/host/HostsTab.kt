package com.mianyupro.client.feature.host

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mianyupro.client.feature.commerce.CatalogFlow

private sealed interface HostsDest {
    data object List : HostsDest
    data object Catalog : HostsDest
    data class Detail(val id: Long, val module: String?) : HostsDest
    data class Manage(val hostId: Long, val productId: Long, val prefix: String) : HostsDest
}

@Composable
fun HostsTab() {
    var dest by remember { mutableStateOf<HostsDest>(HostsDest.List) }

    BackHandler(enabled = dest != HostsDest.List && dest != HostsDest.Catalog) {
        dest = when (val current = dest) {
            is HostsDest.Manage -> HostsDest.Detail(current.hostId, null)
            is HostsDest.Detail -> HostsDest.List
            else -> HostsDest.List
        }
    }

    when (val current = dest) {
        HostsDest.List -> HostsScreen(
            onOpen = { dest = HostsDest.Detail(it.id, it.module) },
            onOpenCatalog = { dest = HostsDest.Catalog },
        )

        HostsDest.Catalog -> CatalogFlow(
            onExit = { dest = HostsDest.List },
            onOrderPaid = { dest = HostsDest.List },
        )

        is HostsDest.Detail -> HostDetailScreen(
            hostId = current.id,
            module = current.module,
            onBack = { dest = HostsDest.List },
            onManage = { hostId, productId, prefix ->
                dest = HostsDest.Manage(hostId, productId, prefix)
            },
        )

        is HostsDest.Manage -> HostManageScreen(
            hostId = current.hostId,
            productId = current.productId,
            prefix = current.prefix,
            onBack = { dest = HostsDest.Detail(current.hostId, null) },
        )
    }
}
