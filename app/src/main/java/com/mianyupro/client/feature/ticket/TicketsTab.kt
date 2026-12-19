package com.mianyupro.client.feature.ticket

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

private sealed interface TicketsDest {
    data object List : TicketsDest
    data object Create : TicketsDest
    data class Detail(val id: Long) : TicketsDest
}

@Composable
fun TicketsTab(
    openTicketId: Long? = null,
    onOpenTicketConsumed: () -> Unit = {},
) {
    var dest by remember { mutableStateOf<TicketsDest>(TicketsDest.List) }

    LaunchedEffect(openTicketId) {
        if (openTicketId != null) {
            dest = TicketsDest.Detail(openTicketId)
            onOpenTicketConsumed()
        }
    }

    BackHandler(enabled = dest != TicketsDest.List) {
        dest = when (val current = dest) {
            is TicketsDest.Detail -> TicketsDest.List
            TicketsDest.Create -> TicketsDest.List
            TicketsDest.List -> TicketsDest.List
        }
    }

    when (val current = dest) {
        TicketsDest.List -> TicketsScreen(
            onOpen = { dest = TicketsDest.Detail(it) },
            onCreate = { dest = TicketsDest.Create },
        )

        TicketsDest.Create -> TicketCreateScreen(
            onBack = { dest = TicketsDest.List },
            onCreated = { id ->
                dest = if (id > 0) TicketsDest.Detail(id) else TicketsDest.List
            },
        )

        is TicketsDest.Detail -> TicketDetailScreen(
            ticketId = current.id,
            onBack = { dest = TicketsDest.List },
        )
    }
}
