package com.mianyupro.client.core.config

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AppConfig(
    @SerialName("base_url") val baseUrl: String = "http://localhost/",
    @SerialName("site_name") val siteName: String = "客户中心",
    @SerialName("aes_key") val aesKey: String = "idcsmart.finance",
    @SerialName("aes_iv") val aesIv: String = "9311019310287172",
    @SerialName("allow_cleartext") val allowCleartext: Boolean = true,
) {
    val apiBase: String get() = baseUrl.trimEnd('/') + "/console/v1/"

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun parse(text: String): AppConfig =
            json.decodeFromString<AppConfig>(text).let {
                it.copy(baseUrl = it.baseUrl.trimEnd('/') + "/")
            }
    }
}