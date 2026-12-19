package com.mianyupro.client.core.plugin

import com.mianyupro.client.core.auth.VerifyMethod
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

fun JsonElement?.textValue(): String = when {
    this == null || this is JsonNull -> ""
    this is JsonPrimitive -> content
    else -> ""
}

fun JsonElement?.intValue(default: Int = 0): Int = when (this) {
    null, is JsonNull -> default
    is JsonPrimitive -> content.trim().toIntOrNull()
        ?: booleanOrNull?.let { if (it) 1 else 0 }
        ?: default
    else -> default
}

fun JsonElement?.flagValue(default: Boolean = false): Boolean = when (this) {
    null, is JsonNull -> default
    is JsonPrimitive -> when {
        isString -> content.trim().lowercase() !in setOf("", "0", "false")
        else -> booleanOrNull ?: (content.trim().toIntOrNull()?.let { it != 0 } ?: default)
    }
    else -> default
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

@Serializable
data class SubAccountItem(
    val id: Long = 0,
    val status: Int = 0,
    val username: String = "",
    @SerialName("last_action_time") val lastActionTime: Long = 0,
)

@Serializable
data class SubAccountPage(val list: List<SubAccountItem> = emptyList(), val count: Int = 0)

@Serializable
data class SubAccountDetail(
    val id: Long = 0,
    val username: String = "",
    val email: String = "",
    @SerialName("phone_code") val phoneCode: JsonElement? = null,
    val phone: String = "",
    val auth: List<JsonElement> = emptyList(),
    val notice: List<JsonElement> = emptyList(),
    @SerialName("visible_product") val visibleProduct: String = "",
    val module: List<JsonElement> = emptyList(),
    @SerialName("host_id") val hostId: List<JsonElement> = emptyList(),
) {
    val phoneCodeInt: Int get() = phoneCode.intValue(44)
    val authIds: Set<Long> get() = auth.mapNotNull { it.textValue().toLongOrNull() }.toSet()
    val noticeValues: Set<String> get() = notice.map { it.textValue() }.filter { it.isNotBlank() }.toSet()
    val moduleNames: Set<String> get() = module.map { it.textValue() }.filter { it.isNotBlank() }.toSet()
    val hostIds: Set<Long> get() = hostId.mapNotNull { it.textValue().toLongOrNull() }.toSet()
}

@Serializable
data class SubAccountDetailWrap(val account: SubAccountDetail? = null)

@Serializable
data class SubAccountSaveRequest(
    val username: String? = null,
    val email: String? = null,
    @SerialName("phone_code") val phoneCode: Int? = null,
    val phone: String? = null,
    val password: String? = null,
    val auth: List<Long>,
    val notice: List<String>,
    @SerialName("visible_product") val visibleProduct: String,
    val module: List<String>,
    @SerialName("host_id") val hostId: List<Long>,
)

@Serializable
data class SubAccountStatusRequest(val status: Int)

@Serializable
data class AuthNode(
    val id: Long = 0,
    val title: String = "",
    val url: String = "",
    val order: Int = 0,
    @SerialName("parent_id") val parentId: Long = 0,
    val rules: List<JsonElement> = emptyList(),
    val child: List<AuthNode> = emptyList(),
)

@Serializable
data class AuthListData(val list: List<AuthNode> = emptyList())

@Serializable
data class ModuleItem(
    val name: String = "",
    @SerialName("display_name") val displayName: String = "",
    val version: String = "",
)

@Serializable
data class ModuleListData(val list: List<ModuleItem> = emptyList())

@Serializable
data class CertPersonInfo(
    val username: String = "",
    val company: String = "",
    @SerialName("card_name") val cardName: String = "",
    @SerialName("card_number") val cardNumber: String = "",
    val status: JsonElement? = null,
    @SerialName("create_time") val createTime: Long = 0,
    @SerialName("certify_id") val certifyId: String = "",
    @SerialName("auth_fail") val authFail: String = "",
) {
    val statusValue: Int get() = status.intValue(0)
}

@Serializable
data class CertCompanyInfo(
    val username: String = "",
    val company: String = "",
    @SerialName("card_name") val cardName: String = "",
    @SerialName("card_number") val cardNumber: String = "",
    @SerialName("certification_company") val certificationCompany: String = "",
    @SerialName("company_organ_code") val companyOrganCode: String = "",
    val status: JsonElement? = null,
    @SerialName("create_time") val createTime: Long = 0,
    @SerialName("certify_id") val certifyId: String = "",
    @SerialName("auth_fail") val authFail: String = "",
) {
    val statusValue: Int get() = status.intValue(0)
}

@Serializable
data class CertificationInfo(
    @SerialName("certification_open") val certificationOpen: JsonElement? = null,
    @SerialName("certification_company_open") val certificationCompanyOpen: JsonElement? = null,
    @SerialName("certification_upload") val certificationUpload: JsonElement? = null,
    @SerialName("certification_uncertified_cannot_buy_product") val uncertifiedCannotBuy: JsonElement? = null,
    @SerialName("certification_show_certify_id") val showCertifyId: JsonElement? = null,
    @SerialName("certification_company_need_person") val companyNeedPerson: JsonElement? = null,
    @SerialName("certification_auth_template_open") val authTemplateOpen: JsonElement? = null,
    @SerialName("certification_auth_template_url") val authTemplateUrl: String = "",
    @SerialName("is_certification") val isCertification: JsonElement? = null,
    val person: CertPersonInfo? = null,
    val company: CertCompanyInfo? = null,
) {
    val open: Boolean get() = certificationOpen.flagValue(false)
    val companyOpen: Boolean get() = certificationCompanyOpen.flagValue(false)
    val uploadRequired: Boolean get() = certificationUpload.flagValue(false)
    val cannotBuyWhenUncertified: Boolean get() = uncertifiedCannotBuy.flagValue(false)
    val showCertifyIdFlag: Boolean get() = showCertifyId.flagValue(false)
    val needPerson: Boolean get() = companyNeedPerson.flagValue(false)
    val authTemplate: Boolean get() = authTemplateOpen.flagValue(false)
    val certified: Boolean get() = isCertification.flagValue(false)
}

@Serializable
data class CertPlugin(
    val id: Long = 0,
    val name: String = "",
    val title: String = "",
    @SerialName("certification_type") val certificationType: List<String> = emptyList(),
)

@Serializable
data class CertPluginList(val list: List<CertPlugin> = emptyList(), val count: Int = 0)

@Serializable
data class CertCustomField(
    val title: String = "",
    val type: String = "text",
    val options: JsonElement? = null,
    val tip: String = "",
    val required: JsonElement? = null,
    val field: String = "",
    val value: JsonElement? = null,
) {
    val requiredFlag: Boolean get() = required.flagValue(false)
    val optionPairs: List<Pair<String, String>>
        get() = when (val opt = options) {
            is JsonObject -> opt.entries.map { it.key to it.value.textValue() }
            is JsonArray -> opt.mapIndexed { index, item -> index.toString() to item.textValue() }
            else -> emptyList()
        }
    val valueText: String get() = value.textValue()
}

@Serializable
data class CertCustomFieldData(
    @SerialName("custom_fields") val customFields: List<CertCustomField> = emptyList(),
)

data class CertOrderInfo(val id: Long = 0, val status: String = "", val amount: String = "")

@Serializable
data class CertPluginConfig(
    val free: JsonElement? = null,
    val amount: JsonElement? = null,
    val pay: JsonElement? = null,
    val order: JsonElement? = null,
) {
    val needPay: Boolean get() = pay.flagValue(false)
    val orderInfo: CertOrderInfo?
        get() {
            val obj = order as? JsonObject ?: return null
            val id = obj["id"].textValue().toLongOrNull() ?: 0
            val status = obj["status"].textValue()
            if (id <= 0 && status.isBlank()) return null
            return CertOrderInfo(id = id, status = status, amount = obj["amount"].textValue())
        }
}

@Serializable
data class CertOrderRequest(val name: String, val type: String)

@Serializable
data class CertOrderData(@SerialName("order_id") val orderId: JsonElement? = null) {
    val orderIdValue: Long get() = orderId.textValue().toLongOrNull() ?: 0
}

@Serializable
data class CertAuthData(
    val html: String = "",
    val code: JsonElement? = null,
) {
    val codeValue: Int get() = code.intValue(0)
}

@Serializable
data class CertStatusData(
    val code: JsonElement? = null,
    val refresh: JsonElement? = null,
) {
    val codeValue: Int get() = code.intValue(0)
    val refreshValue: Int get() = refresh.intValue(0)
}

@Serializable
data class CertPersonRequest(
    @SerialName("plugin_name") val pluginName: String,
    @SerialName("card_name") val cardName: String,
    @SerialName("card_type") val cardType: Int,
    @SerialName("card_number") val cardNumber: String,
    val phone: String? = null,
    @SerialName("img_one") val imgOne: String? = null,
    @SerialName("img_two") val imgTwo: String? = null,
    @SerialName("custom_fields") val customFields: Map<String, JsonElement>? = null,
)

@Serializable
data class CertCompanyRequest(
    @SerialName("plugin_name") val pluginName: String,
    val company: String,
    @SerialName("company_organ_code") val companyOrganCode: String,
    @SerialName("legal_person_type") val legalPersonType: Int,
    @SerialName("card_name") val cardName: String,
    @SerialName("card_type") val cardType: Int,
    @SerialName("card_number") val cardNumber: String,
    val phone: String? = null,
    @SerialName("img_three") val imgThree: String? = null,
    @SerialName("auth_letter") val authLetter: String? = null,
    @SerialName("custom_fields") val customFields: Map<String, JsonElement>? = null,
)
