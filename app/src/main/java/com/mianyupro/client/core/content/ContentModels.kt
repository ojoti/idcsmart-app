package com.mianyupro.client.core.content

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NavigationRef(
    val id: Long = 0,
    val title: String = "",
)

@Serializable
data class AnnouncementItem(
    val id: Long = 0,
    val title: String = "",
    val img: String = "",
    val type: String = "",
    @SerialName("create_time") val createTime: Long = 0,
)

@Serializable
data class AnnouncementList(
    val list: List<AnnouncementItem> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class AnnouncementDetail(
    val id: Long = 0,
    val type: String = "",
    val title: String = "",
    val content: String = "",
    @SerialName("create_time") val createTime: Long = 0,
    @SerialName("update_time") val updateTime: Long = 0,
    val prev: NavigationRef = NavigationRef(),
    val next: NavigationRef = NavigationRef(),
)

@Serializable
data class AnnouncementDetailWrap(val announcement: AnnouncementDetail? = null)

@Serializable
data class HelpBrief(
    val id: Long = 0,
    val title: String = "",
)

@Serializable
data class HelpCategory(
    val id: Long = 0,
    val name: String = "",
    val helps: List<HelpBrief> = emptyList(),
)

@Serializable
data class HelpIndexData(val index: List<HelpCategory> = emptyList())

@Serializable
data class HelpListData(
    val list: List<HelpCategory> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class HelpDetail(
    val id: Long = 0,
    val title: String = "",
    val content: String = "",
    @SerialName("create_time") val createTime: Long = 0,
    @SerialName("update_time") val updateTime: Long = 0,
    val prev: NavigationRef = NavigationRef(),
    val next: NavigationRef = NavigationRef(),
)

@Serializable
data class HelpDetailWrap(val help: HelpDetail? = null)

@Serializable
data class NewsItem(
    val id: Long = 0,
    val title: String = "",
    val img: String = "",
    val type: String = "",
    @SerialName("create_time") val createTime: Long = 0,
)

@Serializable
data class NewsList(
    val list: List<NewsItem> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class NewsDetail(
    val id: Long = 0,
    val type: String = "",
    val title: String = "",
    val content: String = "",
    @SerialName("create_time") val createTime: Long = 0,
    @SerialName("update_time") val updateTime: Long = 0,
    val prev: NavigationRef = NavigationRef(),
    val next: NavigationRef = NavigationRef(),
)

@Serializable
data class NewsDetailWrap(val news: NewsDetail? = null)
