package com.mianyupro.client.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mianyupro.client.feature.commerce.CatalogFlow
import com.mianyupro.client.feature.content.ContentEntry
import com.mianyupro.client.feature.content.ContentFlow

private sealed interface HomeDest {
    data object Home : HomeDest
    data object Catalog : HomeDest
    data object Search : HomeDest
    data class Content(
        val entry: ContentEntry,
        val announcementId: Long? = null,
    ) : HomeDest
}

@Composable
fun HomeTab(
    onOpenHosts: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenTickets: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenHost: (Long) -> Unit,
) {
    var dest by remember { mutableStateOf<HomeDest>(HomeDest.Home) }
    when (val current = dest) {
        HomeDest.Home -> HomeScreen(
            onOpenCatalog = { dest = HomeDest.Catalog },
            onOpenHosts = onOpenHosts,
            onOpenOrders = onOpenOrders,
            onOpenTickets = onOpenTickets,
            onOpenAccount = onOpenAccount,
            onOpenSearch = { dest = HomeDest.Search },
            onOpenAnnouncements = { dest = HomeDest.Content(ContentEntry.ANNOUNCEMENTS) },
            onOpenAnnouncement = { id ->
                dest = HomeDest.Content(ContentEntry.ANNOUNCEMENTS, id)
            },
            onOpenHelp = { dest = HomeDest.Content(ContentEntry.HELP) },
        )

        HomeDest.Catalog -> CatalogFlow(
            onExit = { dest = HomeDest.Home },
            onOrderPaid = {
                dest = HomeDest.Home
                onOpenOrders()
            },
        )

        HomeDest.Search -> GlobalSearchScreen(
            onBack = { dest = HomeDest.Home },
            onOpenHost = onOpenHost,
        )

        is HomeDest.Content -> ContentFlow(
            initial = current.entry,
            initialAnnouncementId = current.announcementId,
            onExit = { dest = HomeDest.Home },
        )
    }
}
