package com.mianyupro.client.feature.home

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mianyupro.client.feature.commerce.CatalogFlow

@Composable
fun HomeTab(
    onOpenHosts: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenTickets: () -> Unit,
    onOpenAccount: () -> Unit,
) {
    var showCatalog by remember { mutableStateOf(false) }
    if (showCatalog) {
        CatalogFlow(
            onExit = { showCatalog = false },
            onOrderPaid = {
                showCatalog = false
                onOpenOrders()
            },
        )
    } else {
        HomeScreen(
            onOpenCatalog = { showCatalog = true },
            onOpenHosts = onOpenHosts,
            onOpenOrders = onOpenOrders,
            onOpenTickets = onOpenTickets,
            onOpenAccount = onOpenAccount,
        )
    }
}
