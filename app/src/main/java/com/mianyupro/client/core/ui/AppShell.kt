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
import com.mianyupro.client.feature.account.AccountScreen
import com.mianyupro.client.feature.home.HomeScreen
import com.mianyupro.client.feature.home.OrdersScreen
import com.mianyupro.client.feature.home.ProductsScreen
import com.mianyupro.client.feature.home.TicketsScreen

private data class TabItem(val label: String, val icon: ImageVector, val content: @Composable () -> Unit)

@Composable
fun AppShell() {
    var selected by remember { mutableStateOf(0) }
    val tabs = listOf(
        TabItem("首页", Icons.Filled.Home) { HomeScreen() },
        TabItem("产品", Icons.Filled.Dns) { ProductsScreen() },
        TabItem("订单", Icons.Filled.ReceiptLong) { OrdersScreen() },
        TabItem("工单", Icons.Filled.SupportAgent) { TicketsScreen() },
        TabItem("我的", Icons.Filled.Person) { AccountScreen() },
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