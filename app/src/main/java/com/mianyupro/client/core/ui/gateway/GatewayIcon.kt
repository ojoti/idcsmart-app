package com.mianyupro.client.core.ui.gateway

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.mianyupro.client.R

@Composable
fun GatewayIcon(kind: GatewayKind, modifier: Modifier = Modifier) {
    val res = when (kind) {
        GatewayKind.WECHAT -> R.drawable.gateway_wechat
        GatewayKind.ALIPAY -> R.drawable.gateway_alipay
        GatewayKind.BALANCE -> R.drawable.gateway_wallet
        GatewayKind.BANK -> R.drawable.gateway_bank
        GatewayKind.GENERIC -> R.drawable.gateway_generic
    }
    Image(
        painter = painterResource(res),
        contentDescription = kind.name,
        modifier = modifier.size(32.dp),
    )
}