package com.mianyupro.client.core.ticket

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class TicketType(val id: Long = 0, val name: String = "")

@Serializable
data class TicketTypeList(val list: List<TicketType> = emptyList())

@Serializable
data class TicketStatusItem(
    val id: Long = 0,
    val name: String = "",
    val color: String = "",
    val status: Int = 0,
    @SerialName("default") val defaultShow: Int = 0,
)

@Serializable
data class TicketStatusList(val list: List<TicketStatusItem> = emptyList())

@Serializable
data class TicketItem(
    val id: Long = 0,
    @SerialName("ticket_num") val ticketNum: String = "",
    val title: String = "",
    val name: String = "",
    @SerialName("post_time") val postTime: Long = 0,
    @SerialName("last_reply_time") val lastReplyTime: Long = 0,
    val status: String = "",
    val color: String = "",
    @SerialName("status_id") val statusId: Long = 0,
    @SerialName("last_urge_time") val lastUrgeTime: String = "0",
)

@Serializable
data class TicketPage(val list: List<TicketItem> = emptyList(), val count: Int = 0)

@Serializable
data class TicketAttachment(
    val url: String = "",
    val name: String = "",
    @SerialName("save_name") val saveName: String = "",
)

@Serializable
data class TicketReply(
    val id: Long = 0,
    val content: String = "",
    val attachment: List<TicketAttachment> = emptyList(),
    @SerialName("create_time") val createTime: Long = 0,
    val type: String = "",
    @SerialName("client_name") val clientName: String = "",
    @SerialName("admin_name") val adminName: String? = null,
    @SerialName("client_id") val clientId: Long = 0,
    @SerialName("quote_reply_id") val quoteReplyId: Long = 0,
)

@Serializable
data class TicketDetail(
    val id: Long = 0,
    @SerialName("ticket_num") val ticketNum: String = "",
    @SerialName("client_id") val clientId: Long = 0,
    val title: String = "",
    val content: String = "",
    @SerialName("ticket_type_id") val ticketTypeId: Long = 0,
    val status: String = "",
    val color: String = "",
    @SerialName("create_time") val createTime: Long = 0,
    val attachment: List<TicketAttachment> = emptyList(),
    @SerialName("last_reply_time") val lastReplyTime: Long = 0,
    val username: String = "",
    @SerialName("admin_name") val adminName: String? = null,
    @SerialName("host_ids") val hostIds: List<Long> = emptyList(),
    val replies: List<TicketReply> = emptyList(),
    @SerialName("can_operate") val canOperate: Int = 0,
)

@Serializable
data class TicketDetailWrap(val ticket: TicketDetail? = null)

@Serializable
data class TicketCreateRequest(
    val title: String,
    @SerialName("ticket_type_id") val ticketTypeId: Long,
    @SerialName("host_ids") val hostIds: List<Long> = emptyList(),
    val content: String = "",
    val attachment: List<String> = emptyList(),
)

@Serializable
data class TicketReplyRequest(
    val content: String,
    val attachment: List<String> = emptyList(),
)

@Serializable
data class UploadResult(
    @SerialName("save_name") val saveName: String = "",
    @SerialName("image_url") val imageUrl: String = "",
    @SerialName("image_base64") val imageBase64: String? = null,
)
