package com.mianyupro.client.core.ui.gateway

import org.junit.Assert.assertEquals
import org.junit.Test

class GatewayIconResolverTest {

    @Test
    fun `matches by plugin name first`() {
        assertEquals(GatewayKind.WECHAT, GatewayIconResolver.resolve("WxPay", ""))
        assertEquals(GatewayKind.ALIPAY, GatewayIconResolver.resolve("AliPayDmf", ""))
    }

    @Test
    fun `falls back to chinese title`() {
        assertEquals(GatewayKind.WECHAT, GatewayIconResolver.resolve("foo", "微信支付"))
        assertEquals(GatewayKind.ALIPAY, GatewayIconResolver.resolve("foo", "支付宝"))
        assertEquals(GatewayKind.BALANCE, GatewayIconResolver.resolve("", "余额支付"))
        assertEquals(GatewayKind.BANK, GatewayIconResolver.resolve("user_custom", "银行转账"))
    }

    @Test
    fun `balance matches credit name`() {
        assertEquals(GatewayKind.BALANCE, GatewayIconResolver.resolve("credit", "余额支付"))
    }

    @Test
    fun `unknown gateway gets generic icon`() {
        assertEquals(GatewayKind.GENERIC, GatewayIconResolver.resolve("foo", "bar"))
        assertEquals(GatewayKind.GENERIC, GatewayIconResolver.resolve("", ""))
    }
}