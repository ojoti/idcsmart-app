package com.mianyupro.client.feature.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Text("首页", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            "会员中心首页、业务提醒与公告将在交易链路任务接入。",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
fun ProductsScreen() {
    PlaceholderScreen(
        title = "产品",
        body = "产品列表与云主机/独立服务器原生管理页将在产品任务接入。",
    )
}

@Composable
fun OrdersScreen() {
    PlaceholderScreen(
        title = "订单",
        body = "订单列表、支付与账单将在交易链路任务接入。",
    )
}

@Composable
fun TicketsScreen() {
    PlaceholderScreen(
        title = "工单",
        body = "工单列表、详情与回复将在工单任务接入。",
    )
}

@Composable
private fun PlaceholderScreen(title: String, body: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium)
    }
}