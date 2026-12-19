package com.mianyupro.client.core.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.mianyupro.client.feature.account.AccountTab
import com.mianyupro.client.feature.commerce.OrdersTab
import com.mianyupro.client.feature.home.HomeTab
import com.mianyupro.client.feature.host.HostsTab
import com.mianyupro.client.feature.ticket.TicketsTab

private data class TabItem(val label: String, val icon: ImageVector, val content: @Composable () -> Unit)

@Composable
fun AppShell() {
    var selected by remember { mutableStateOf(0) }
    var pendingHostId by remember { mutableStateOf<Long?>(null) }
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
            )
        },
        TabItem("订单", Icons.Filled.ReceiptLong) { OrdersTab() },
        TabItem("工单", Icons.Filled.SupportAgent) { TicketsTab() },
        TabItem("我的", Icons.Filled.Person) { AccountTab() },
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        androidx.compose.foundation.layout.Box(modifier = Modifier.padding(padding)) {
            tabs[selected].content()
        }
    }
}
