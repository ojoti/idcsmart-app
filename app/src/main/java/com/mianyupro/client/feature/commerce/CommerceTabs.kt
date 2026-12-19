package com.mianyupro.client.feature.commerce

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.mianyupro.client.core.web.WebViewActivity

private sealed interface ProductsDest {
    data object Catalog : ProductsDest
    data class Detail(val id: Long) : ProductsDest
    data class Config(val id: Long) : ProductsDest
    data object Cart : ProductsDest
    data class Pay(val orderId: Long) : ProductsDest
}

@Composable
fun CatalogFlow(
    onExit: () -> Unit,
    onOrderPaid: () -> Unit,
    initialProductId: Long? = null,
    onInitialProductConsumed: () -> Unit = {},
) {
    var dest by remember { mutableStateOf<ProductsDest>(ProductsDest.Catalog) }

    LaunchedEffect(initialProductId) {
        if (initialProductId != null) {
            dest = ProductsDest.Detail(initialProductId)
            onInitialProductConsumed()
        }
    }
    val context = LocalContext.current
    val webLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {}

    fun openWeb(url: String) {
        webLauncher.launch(WebViewActivity.newIntent(context as Activity, url))
    }

    BackHandler {
        dest = when (val current = dest) {
            is ProductsDest.Config -> ProductsDest.Detail(current.id)
            is ProductsDest.Detail -> ProductsDest.Catalog
            ProductsDest.Cart -> ProductsDest.Catalog
            is ProductsDest.Pay -> ProductsDest.Catalog
            ProductsDest.Catalog -> {
                onExit()
                ProductsDest.Catalog
            }
        }
    }

    when (val current = dest) {
        ProductsDest.Catalog -> CatalogScreen(
            onProductClick = { dest = ProductsDest.Detail(it) },
            onCartClick = { dest = ProductsDest.Cart },
            onBack = onExit,
        )

        is ProductsDest.Detail -> ProductDetailScreen(
            productId = current.id,
            onBack = { dest = ProductsDest.Catalog },
            onConfig = { dest = ProductsDest.Config(it) },
            onWebConfig = ::openWeb,
            onCart = { dest = ProductsDest.Cart },
        )

        is ProductsDest.Config -> ConfigScreen(
            productId = current.id,
            onBack = { dest = ProductsDest.Detail(current.id) },
            onOrderCreated = { dest = ProductsDest.Pay(it) },
            onAddedToCart = { dest = ProductsDest.Cart },
        )

        ProductsDest.Cart -> CartScreen(
            onBack = { dest = ProductsDest.Catalog },
            onOrderCreated = { dest = ProductsDest.Pay(it) },
        )

        is ProductsDest.Pay -> PayScreen(
            orderId = current.orderId,
            onBack = { dest = ProductsDest.Catalog },
            onPaid = onOrderPaid,
        )
    }
}

private sealed interface OrdersDest {
    data object List : OrdersDest
    data class Detail(val id: Long) : OrdersDest
    data class Pay(val id: Long, val returnDetailId: Long? = null) : OrdersDest
}

@Composable
fun OrdersTab(
    openOrderId: Long? = null,
    onOpenOrderConsumed: () -> Unit = {},
) {
    var dest by remember { mutableStateOf<OrdersDest>(OrdersDest.List) }

    LaunchedEffect(openOrderId) {
        if (openOrderId != null) {
            dest = OrdersDest.Detail(openOrderId)
            onOpenOrderConsumed()
        }
    }

    BackHandler(enabled = dest != OrdersDest.List) {
        dest = when (val current = dest) {
            is OrdersDest.Pay -> current.returnDetailId?.let { OrdersDest.Detail(it) } ?: OrdersDest.List
            is OrdersDest.Detail -> OrdersDest.List
            OrdersDest.List -> OrdersDest.List
        }
    }

    when (val current = dest) {
        OrdersDest.List -> OrdersScreen(
            onOpen = { dest = OrdersDest.Detail(it) },
            onPay = { dest = OrdersDest.Pay(it) },
        )
        is OrdersDest.Detail -> OrderDetailScreen(
            orderId = current.id,
            onBack = { dest = OrdersDest.List },
            onPay = { dest = OrdersDest.Pay(it, returnDetailId = current.id) },
            onDeleted = { dest = OrdersDest.List },
        )

        is OrdersDest.Pay -> PayScreen(
            orderId = current.id,
            onBack = {
                dest = current.returnDetailId?.let { OrdersDest.Detail(it) } ?: OrdersDest.List
            },
            onPaid = { dest = OrdersDest.List },
        )
    }
}
