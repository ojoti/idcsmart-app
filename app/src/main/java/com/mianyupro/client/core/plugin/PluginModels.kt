package com.mianyupro.client.core.plugin

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SshKeyItem(
    val id: Long = 0,
    val name: String = "",
    @SerialName("public_key") val publicKey: String = "",
    @SerialName("finger_print") val fingerPrint: String = "",
)

@Serializable
data class SshKeyPage(val list: List<SshKeyItem> = emptyList(), val count: Int = 0)

@Serializable
data class SshKeyCreateRequest(
    val name: String,
    @SerialName("public_key") val publicKey: String,
)

@Serializable
data class SshKeyUpdateRequest(
    val id: Long,
    val name: String,
    @SerialName("public_key") val publicKey: String,
)

@Serializable
data class FileFolderItem(
    val id: Long = 0,
    val name: String = "",
    val default: Int = 0,
    @SerialName("file_num") val fileNum: Int = 0,
)

@Serializable
data class FileFolderPage(val list: List<FileFolderItem> = emptyList(), val count: Int = 0)

@Serializable
data class DownloadFileItem(
    val id: Long = 0,
    val name: String = "",
    val filetype: String = "",
    val filesize: Long = 0,
    @SerialName("create_time") val createTime: Long = 0,
    val description: String = "",
)

@Serializable
data class FilePage(val list: List<DownloadFileItem> = emptyList(), val count: Int = 0)

@Serializable
data class FileDownloadData(val url: String = "")

@Serializable
data class SearchHostItem(
    val id: Long = 0,
    val name: String = "",
    @SerialName("product_name") val productName: String = "",
)

@Serializable
data class GlobalSearchData(val hosts: List<SearchHostItem> = emptyList())

@Serializable
data class FeedbackRequest(
    val type: Int,
    val title: String,
    val description: String,
    val contact: String? = null,
)

@Serializable
data class ConsultRequest(
    val contact: String,
    val company: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val matter: String,
)
