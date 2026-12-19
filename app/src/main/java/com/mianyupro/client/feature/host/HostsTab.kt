package com.mianyupro.client.feature.host

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mianyupro.client.feature.commerce.CatalogFlow
import com.mianyupro.client.feature.commerce.PayScreen
import com.mianyupro.client.feature.flowpacket.FlowPacketScreen

private sealed interface HostsDest {
    data object List : HostsDest
    data object Catalog : HostsDest
    data class Detail(val id: Long, val module: String?) : HostsDest
    data class Manage(val hostId: Long, val productId: Long, val prefix: String) : HostsDest
    data class Advanced(val hostId: Long, val productId: Long, val prefix: String) : HostsDest
    data class FlowPackets(
        val hostId: Long?,
        val hostLabel: String?,
        val startBuy: Boolean,
        val back: HostsDest,
    ) : HostsDest
    data class Upgrade(val hostId: Long, val productId: Long) : HostsDest
    data class Refund(val hostId: Long, val billingCycle: String) : HostsDest
    data class Pay(val orderId: Long, val hostId: Long) : HostsDest
}

@Composable
fun HostsTab(
    openHostId: Long? = null,
    onOpenHostConsumed: () -> Unit = {},
    openProductId: Long? = null,
    onOpenProductConsumed: () -> Unit = {},
) {
    var dest by remember { mutableStateOf<HostsDest>(HostsDest.List) }
    var catalogProductId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(openHostId) {
        if (openHostId != null) {
            dest = HostsDest.Detail(openHostId, null)
            onOpenHostConsumed()
        }
    }
    LaunchedEffect(openProductId) {
        if (openProductId != null) {
            catalogProductId = openProductId
            dest = HostsDest.Catalog
            onOpenProductConsumed()
        }
    }

    BackHandler(enabled = dest != HostsDest.List && dest != HostsDest.Catalog) {
        dest = when (val current = dest) {
            is HostsDest.Advanced -> HostsDest.Manage(current.hostId, current.productId, current.prefix)
            is HostsDest.Manage -> HostsDest.Detail(current.hostId, null)
            is HostsDest.FlowPackets -> current.back
            is HostsDest.Upgrade -> HostsDest.Detail(current.hostId, null)
            is HostsDest.Refund -> HostsDest.Detail(current.hostId, null)
            is HostsDest.Pay -> HostsDest.Detail(current.hostId, null)
            is HostsDest.Detail -> HostsDest.List
            else -> HostsDest.List
        }
    }

    when (val current = dest) {
        HostsDest.List -> HostsScreen(
            onOpen = { dest = HostsDest.Detail(it.id, it.module) },
            onOpenCatalog = { dest = HostsDest.Catalog },
            onOpenFlowPackets = { dest = HostsDest.FlowPackets(null, null, false, HostsDest.List) },
        )

        HostsDest.Catalog -> CatalogFlow(
            onExit = { dest = HostsDest.List },
            onOrderPaid = { dest = HostsDest.List },
            initialProductId = catalogProductId,
            onInitialProductConsumed = { catalogProductId = null },
        )

        is HostsDest.Detail -> HostDetailScreen(
            hostId = current.id,
            module = current.module,
            onBack = { dest = HostsDest.List },
            onManage = { hostId, productId, prefix ->
                dest = HostsDest.Manage(hostId, productId, prefix)
            },
            onPay = { orderId -> dest = HostsDest.Pay(orderId, current.id) },
            onUpgrade = { hostId, productId -> dest = HostsDest.Upgrade(hostId, productId) },
            onRefund = { hostId, billingCycle -> dest = HostsDest.Refund(hostId, billingCycle) },
        )

        is HostsDest.Manage -> HostManageScreen(
            hostId = current.hostId,
            productId = current.productId,
            prefix = current.prefix,
            onBack = { dest = HostsDest.Detail(current.hostId, null) },
            onAdvanced = { dest = HostsDest.Advanced(current.hostId, current.productId, current.prefix) },
        )

        is HostsDest.Advanced -> HostAdvancedScreen(
            hostId = current.hostId,
            productId = current.productId,
            prefix = current.prefix,
            onBack = { dest = HostsDest.Manage(current.hostId, current.productId, current.prefix) },
            onOrderCreated = { orderId -> dest = HostsDest.Pay(orderId, current.hostId) },
            onOpenFlowPackets = {
                dest = HostsDest.FlowPackets(current.hostId, null, true, current)
            },
        )

        is HostsDest.FlowPackets -> FlowPacketScreen(
            presetHostId = current.hostId,
            presetHostLabel = current.hostLabel,
            startBuy = current.startBuy,
            onBack = { dest = current.back },
            onOrderCreated = { orderId, hostId -> dest = HostsDest.Pay(orderId, hostId) },
        )

        is HostsDest.Upgrade -> UpgradeScreen(
            hostId = current.hostId,
            onBack = { dest = HostsDest.Detail(current.hostId, null) },
            onOrderCreated = { orderId ->
                dest = HostsDest.Pay(orderId, current.hostId)
            },
        )

        is HostsDest.Refund -> RefundScreen(
            hostId = current.hostId,
            billingCycle = current.billingCycle,
            onBack = { dest = HostsDest.Detail(current.hostId, null) },
        )

        is HostsDest.Pay -> PayScreen(
            orderId = current.orderId,
            onBack = { dest = HostsDest.Detail(current.hostId, null) },
            onPaid = { dest = HostsDest.Detail(current.hostId, null) },
        )
    }
}
