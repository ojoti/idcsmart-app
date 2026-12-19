package com.mianyupro.client.core.ui.gateway

enum class GatewayKind { WECHAT, ALIPAY, BALANCE, BANK, GENERIC }

/**
 * 支付图标按名称自动匹配：先匹配插件标识 name，再匹配显示标题 title。
 * Fork 者新增网关时，只需在对应关键词列表加一项。
 */
object GatewayIconResolver {

    private val wechatKeys = listOf("wx", "wechat", "weixin", "微信")
    private val alipayKeys = listOf("ali", "alipay", "支付宝")
    private val balanceKeys = listOf("credit", "balance", "余额")
    private val bankKeys = listOf("bank", "transfer", "银行", "转账")

    fun resolve(name: String, title: String): GatewayKind {
        val loweredName = name.lowercase()
        val loweredTitle = title.lowercase()

        val fromName = match(loweredName)
        if (fromName != null) return fromName
        return match(loweredTitle) ?: GatewayKind.GENERIC
    }

    private fun match(value: String): GatewayKind? = when {
        value.isBlank() -> null
        wechatKeys.any { value.contains(it) } -> GatewayKind.WECHAT
        alipayKeys.any { value.contains(it) } -> GatewayKind.ALIPAY
        balanceKeys.any { value.contains(it) } -> GatewayKind.BALANCE
        bankKeys.any { value.contains(it) } -> GatewayKind.BANK
        else -> null
    }
}