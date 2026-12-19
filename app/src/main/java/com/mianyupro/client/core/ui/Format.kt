package com.mianyupro.client.core.ui

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA)

fun formatTimestamp(seconds: Long): String {
    if (seconds <= 0) return "-"
    return dateFormat.format(Date(seconds * 1000))
}

fun hostStatusText(status: String): String = when (status) {
    "Unpaid" -> "未付款"
    "Pending" -> "开通中"
    "Active" -> "使用中"
    "Suspended" -> "已暂停"
    "Deleted" -> "已删除"
    "Failed" -> "开通失败"
    else -> status
}