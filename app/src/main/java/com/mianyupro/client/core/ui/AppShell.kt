package com.mianyupro.client.core.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.mianyupro.client.core.ui.glass.GlassBar
import com.mianyupro.client.core.ui.glass.GlassQuality
import com.mianyupro.client.core.ui.glass.LocalGlassQuality
import com.mianyupro.client.feature.account.AccountTab
import com.mianyupro.client.feature.commerce.OrdersTab
import com.mianyupro.client.feature.home.HomeTab
import com.mianyupro.client.feature.host.HostsTab
import com.mianyupro.client.feature.ticket.TicketsTab

private data class TabItem(val label: String, val icon: ImageVector, val content: @Composable () -> Unit)

private val WideLayoutBreakpoint = 600.dp

@Composable
fun AppShell(
    deepLink: DeepLink? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    var selected by rememberSaveable { mutableStateOf(0) }
    var pendingHostId by remember { mutableStateOf<Long?>(null) }
    var pendingProductId by remember { mutableStateOf<Long?>(null) }
    var pendingOrderId by remember { mutableStateOf<Long?>(null) }
    var pendingTicketId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(deepLink) {
        val link = deepLink ?: return@LaunchedEffect
        when (link) {
            is DeepLink.Host -> {
                pendingHostId = link.id
                selected = 1
            }
            is DeepLink.Product -> {
                pendingProductId = link.id
                selected = 1
            }
            is DeepLink.Order -> {
                pendingOrderId = link.id
                selected = 2
            }
            is DeepLink.Ticket -> {
                pendingTicketId = link.id
                selected = 3
            }
        }
        onDeepLinkConsumed()
    }

    val tabs = listOf(
        TabItem("首页", Icons.Filled.Home) {
            HomeTab(
                onOpenHosts = { selected = 1 },
                onOpenOrders = { selected = 2 },
                onOpenTickets = { selected = 3 },
                onOpenAccount = { selected = 4 },
                onOpenHost = { hostId ->
                    pendingHostId = hostId
                    selected = 1
                },
            )
        },
        TabItem("产品", Icons.Filled.Dns) {
            HostsTab(
                openHostId = pendingHostId,
                onOpenHostConsumed = { pendingHostId = null },
                openProductId = pendingProductId,
                onOpenProductConsumed = { pendingProductId = null },
            )
        },
        TabItem("订单", Icons.Filled.ReceiptLong) {
            OrdersTab(
                openOrderId = pendingOrderId,
                onOpenOrderConsumed = { pendingOrderId = null },
            )
        },
        TabItem("工单", Icons.Filled.SupportAgent) {
            TicketsTab(
                openTicketId = pendingTicketId,
                onOpenTicketConsumed = { pendingTicketId = null },
            )
        },
        TabItem("我的", Icons.Filled.Person) { AccountTab() },
    )

    val glassOn = LocalGlassQuality.current != GlassQuality.LITE

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        if (maxWidth >= WideLayoutBreakpoint) {
            Row(modifier = Modifier.fillMaxSize()) {
                GlassBar(modifier = Modifier.fillMaxHeight()) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = if (glassOn) Color.Transparent else MaterialTheme.colorScheme.surface,
                    ) {
                        tabs.forEachIndexed { index, tab ->
                            NavigationRailItem(
                                selected = selected == index,
                                onClick = { selected = index },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                ) {
                    tabs[selected].content()
                }
            }
        } else {
            Scaffold(
                bottomBar = {
                    GlassBar(modifier = Modifier.fillMaxWidth()) {
                        NavigationBar(
                            containerColor = if (glassOn) Color.Transparent else NavigationBarDefaults.containerColor,
                        ) {
                            tabs.forEachIndexed { index, tab ->
                                NavigationBarItem(
                                    selected = selected == index,
                                    onClick = { selected = index },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                )
                            }
                        }
                    }
                },
            ) { padding ->
                Box(modifier = Modifier.padding(padding)) {
                    tabs[selected].content()
                }
            }
        }
    }
}
