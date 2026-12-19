package com.mianyupro.client.core.plugin

internal fun pluginActionError(e: Throwable): String {
    val msg = e.message.orEmpty()
    val lower = msg.lowercase()
    val unavailable = listOf(
        "expected start of the object",
        "unexpected json token",
        "json input",
        "serializer",
        "jsondecoding",
        "use jsonreader.setlenient",
    ).any { lower.contains(it) }
    return if (unavailable) "该功能暂不可用（服务端未启用对应插件或路由）" else msg.ifBlank { "网络异常" }
}
