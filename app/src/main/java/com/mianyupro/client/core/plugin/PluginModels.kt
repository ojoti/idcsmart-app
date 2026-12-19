package com.mianyupro.client.core.plugin

import com.mianyupro.client.core.auth.VerifyMethod
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

fun JsonElement?.textValue(): String = when {
    this == null || this is JsonNull -> ""
    this is JsonPrimitive -> content
    else -> ""
}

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

@Serializable
data class RefundReason(val id: Long = 0, val content: String = "")

@Serializable
data class RefundHostInfo(
    @SerialName("create_time") val createTime: Long = 0,
    @SerialName("first_payment_amount") val firstPaymentAmount: JsonElement? = null,
    val amount: JsonElement? = null,
)

@Serializable
data class RefundPageData(
    @SerialName("allow_refund") val allowRefund: Int = 0,
    @SerialName("reason_custom") val reasonCustom: Int = 0,
    val reasons: List<RefundReason> = emptyList(),
    val host: RefundHostInfo? = null,
    @SerialName("config_option") val configOption: JsonElement? = null,
    @SerialName("need_security_verify") val needSecurityVerify: Boolean = false,
    @SerialName("available_methods") val availableMethods: List<VerifyMethod> = emptyList(),
)

@Serializable
data class RefundRecord(
    val id: Long = 0,
    val amount: JsonElement? = null,
    @SerialName("suspend_reason") val suspendReason: String = "",
    val type: String = "",
    val status: String = "",
    @SerialName("reject_reason") val rejectReason: String? = null,
    @SerialName("create_time") val createTime: Long = 0,
)

@Serializable
data class HostRefundInfoData(val refund: RefundRecord? = null)

@Serializable
data class RefundApplyRequest(
    @SerialName("host_id") val hostId: Long,
    @SerialName("suspend_reason") val suspendReason: JsonElement,
    val type: String,
    @SerialName("security_verify_method") val securityVerifyMethod: String? = null,
    @SerialName("security_verify_value") val securityVerifyValue: String? = null,
    @SerialName("certify_id") val certifyId: String? = null,
)

@Serializable
data class WithdrawMethod(val id: Int = 0, val name: String = "")

@Serializable
data class WithdrawRuleData(
    val method: List<WithdrawMethod> = emptyList(),
    val process: String = "",
    val min: String = "",
    val max: String = "",
    val cycle: String = "",
    @SerialName("cycle_limit") val cycleLimit: String = "",
    @SerialName("withdraw_fee_type") val withdrawFeeType: String = "",
    @SerialName("withdraw_fee") val withdrawFee: String = "",
    val percent: String = "",
    @SerialName("percent_min") val percentMin: String = "",
    val status: Int = 1,
)

@Serializable
data class WithdrawRecord(
    val id: Long = 0,
    val amount: String = "0.00",
    val fee: String = "0.00",
    val method: String = "",
    @SerialName("withdraw_amount") val withdrawAmount: String = "0.00",
    val status: Int = 0,
    val reason: String? = null,
    @SerialName("create_time") val createTime: Long = 0,
)

@Serializable
data class WithdrawPage(val list: List<WithdrawRecord> = emptyList(), val count: Int = 0)

@Serializable
data class WithdrawApplyRequest(
    @SerialName("method_id") val methodId: Int,
    val amount: String,
    @SerialName("card_number") val cardNumber: String? = null,
    val name: String? = null,
    val account: String? = null,
    val notes: String? = null,
)
