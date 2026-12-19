package com.mianyupro.client.core.account

import com.mianyupro.client.core.auth.VerifyMethod
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

private val accountJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

fun JsonElement?.jsonText(fallback: String = ""): String {
    val p = this as? JsonPrimitive ?: return fallback
    if (p is JsonNull) return fallback
    return p.content
}

fun JsonElement?.jsonFlag(default: Boolean = false): Boolean {
    val p = this as? JsonPrimitive ?: return default
    if (p is JsonNull) return default
    p.booleanOrNull?.let { return it }
    return p.content == "1" || p.content.equals("true", ignoreCase = true)
}

@Serializable
data class AccountDetail(
    val id: Long = 0,
    val username: String = "",
    val email: String = "",
    @SerialName("phone_code") val phoneCode: Int = 0,
    val phone: String = "",
    val company: String = "",
    @SerialName("country_id") val countryId: JsonElement? = null,
    val address: String = "",
    val language: String = "zh-cn",
    val notes: String = "",
    val status: Int = 0,
    @SerialName("register_time") val registerTime: Long = 0,
    val credit: String = "0.00",
    @SerialName("notice_open") val noticeOpen: Int = 1,
    @SerialName("notice_method") val noticeMethod: String = "all",
    @SerialName("freeze_credit") val freezeCredit: String = "0.00",
    @SerialName("credit_remind") val creditRemind: Int = 0,
    @SerialName("credit_remind_amount") val creditRemindAmount: String = "100.00",
    @SerialName("total_credit") val totalCredit: String = "0.00",
    @SerialName("currency_prefix") val currencyPrefix: String = "¥",
    @SerialName("set_operate_password") val setOperatePassword: Boolean = false,
) {
    val countryIdValue: Long
        get() = countryId.jsonText().toLongOrNull() ?: 0L

    val hasPhone: Boolean get() = phone.isNotBlank()

    val phoneDisplay: String
        get() = if (phone.isBlank()) "" else "+$phoneCode $phone"
}

@Serializable
data class AccountWrap(val account: AccountDetail? = null)

@Serializable
data class AccountUpdateRequest(
    val username: String,
    val company: String,
    @SerialName("country_id") val countryId: Long,
    val address: String,
    val language: String,
    val notes: String,
    @SerialName("notice_open") val noticeOpen: Int,
    @SerialName("notice_method") val noticeMethod: String,
)

@Serializable
data class CodeOnlyRequest(val code: String)

@Serializable
data class UpdatePhoneRequest(
    @SerialName("phone_code") val phoneCode: Int,
    val phone: String,
    val code: String,
)

@Serializable
data class UpdateEmailRequest(val email: String, val code: String)

@Serializable
data class UpdatePasswordRequest(
    @SerialName("old_password") val oldPassword: String,
    @SerialName("new_password") val newPassword: String,
    val repassword: String,
    @SerialName("security_verify_method") val securityVerifyMethod: String? = null,
    @SerialName("security_verify_value") val securityVerifyValue: String? = null,
    @SerialName("certify_id") val certifyId: String? = null,
)

@Serializable
data class CodeUpdatePasswordRequest(
    val type: String,
    val code: String,
    val password: String,
    @SerialName("re_password") val rePassword: String,
)

@Serializable
data class OperatePasswordRequest(
    @SerialName("operate_password") val operatePassword: String,
    @SerialName("re_operate_password") val reOperatePassword: String,
    @SerialName("security_verify_method") val securityVerifyMethod: String? = null,
    @SerialName("security_verify_value") val securityVerifyValue: String? = null,
    @SerialName("certify_id") val certifyId: String? = null,
)

data class SecurityVerifyData(
    val needSecurityVerify: Boolean = false,
    val availableMethods: List<VerifyMethod> = emptyList(),
)

fun parseSecurityVerify(element: JsonElement?): SecurityVerifyData? {
    val obj = element as? JsonObject ?: return null
    val need = (obj["need_security_verify"] as? JsonPrimitive)?.let {
        it.booleanOrNull ?: (it.content == "1" || it.content.equals("true", ignoreCase = true))
    } ?: false
    if (!need) return null
    val methods = runCatching {
        val raw = obj["available_methods"] ?: return@runCatching emptyList()
        accountJson.decodeFromString(ListSerializer(VerifyMethod.serializer()), raw.toString())
    }.getOrDefault(emptyList())
    return SecurityVerifyData(needSecurityVerify = true, availableMethods = methods)
}

@Serializable
data class TrafficWarning(
    val module: String = "",
    @SerialName("warning_switch") val warningSwitch: Int = 0,
    @SerialName("leave_percent") val leavePercent: Int = 0,
)

@Serializable
data class TrafficWarningUpdate(
    val module: String,
    @SerialName("warning_switch") val warningSwitch: Int,
    @SerialName("leave_percent") val leavePercent: Int,
)

@Serializable
data class FreezeItem(
    val id: Long = 0,
    val amount: String = "0.00",
    @SerialName("client_notes") val clientNotes: String = "",
    @SerialName("create_time") val createTime: Long = 0,
)

@Serializable
data class FreezePage(
    val list: List<FreezeItem> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class CreditRecord(
    val id: Long = 0,
    val type: String = "",
    val amount: String = "0.00",
    val credit: String = "0.00",
    val notes: String = "",
    @SerialName("create_time") val createTime: Long = 0,
    @SerialName("admin_name") val adminName: String = "",
)

@Serializable
data class CreditPage(
    val list: List<CreditRecord> = emptyList(),
    val count: Int = 0,
    @SerialName("page_total_amount") val pageTotalAmount: String = "0.00",
    @SerialName("total_amount") val totalAmount: String = "0.00",
)

@Serializable
data class CreditRemindRequest(
    @SerialName("credit_remind") val creditRemind: Int,
    @SerialName("credit_remind_amount") val creditRemindAmount: String,
)

@Serializable
data class ApiKeyItem(
    val id: Long = 0,
    val name: String = "",
    val token: String = "",
    @SerialName("create_time") val createTime: Long = 0,
    val status: Int = 0,
    val ip: String = "",
)

@Serializable
data class ApiKeyPage(
    val list: List<ApiKeyItem> = emptyList(),
    val count: Int = 0,
    @SerialName("create_api") val createApi: Int = 0,
)

@Serializable
data class CreateApiKeyRequest(val name: String)

@Serializable
data class CreatedApiKey(
    val name: String = "",
    val id: Long = 0,
    val token: String = "",
    @SerialName("private_key") val privateKey: String = "",
    @SerialName("create_time") val createTime: Long = 0,
    @SerialName("api_url") val apiUrl: String = "",
)

@Serializable
data class ApiWhitelistRequest(
    val status: Int,
    val ip: String? = null,
)

@Serializable
data class HostRef(
    val id: Long = 0,
    val name: String = "",
)

@Serializable
data class TransactionItem(
    val id: Long = 0,
    val amount: String = "0.00",
    val gateway: String = "",
    @SerialName("transaction_number") val transactionNumber: String = "",
    @SerialName("order_id") val orderId: Long = 0,
    @SerialName("create_time") val createTime: Long = 0,
    val type: String = "",
    val hosts: List<HostRef> = emptyList(),
    val descriptions: List<String> = emptyList(),
)

@Serializable
data class TransactionPage(
    val list: List<TransactionItem> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class LogItem(
    val id: Long = 0,
    val description: String = "",
    @SerialName("create_time") val createTime: Long = 0,
    val ip: String = "",
)

@Serializable
data class LogPage(
    val list: List<LogItem> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class Country(
    val id: Long = 0,
    val name: String = "",
    @SerialName("name_zh") val nameZh: String = "",
    @SerialName("phone_code") val phoneCode: JsonElement? = null,
    val iso: String = "",
) {
    val displayName: String get() = nameZh.ifBlank { name }

    val phoneCodeText: String get() = phoneCode.jsonText()

    val phoneCodeInt: Int get() = phoneCodeText.toIntOrNull() ?: 0
}

@Serializable
data class CountryPage(
    val list: List<Country> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class FeedbackType(
    val id: Int = 0,
    val name: String = "",
    val description: String = "",
)

@Serializable
data class LangOption(
    @SerialName("display_name") val displayName: String = "",
    @SerialName("display_lang") val displayLang: String = "",
)

@Serializable
data class CommonConfig(
    @SerialName("lang_list") val langList: List<LangOption> = emptyList(),
    @SerialName("prohibit_user_information_changes") val prohibitChanges: List<JsonElement> = emptyList(),
    @SerialName("captcha_client_verify") val captchaClientVerify: JsonElement? = null,
    @SerialName("captcha_client_update") val captchaClientUpdate: JsonElement? = null,
    @SerialName("captcha_client_security_verify") val captchaClientSecurityVerify: JsonElement? = null,
    @SerialName("recharge_open") val rechargeOpen: JsonElement? = null,
    @SerialName("recharge_min") val rechargeMin: JsonElement? = null,
    @SerialName("recharge_max") val rechargeMax: JsonElement? = null,
    @SerialName("currency_code") val currencyCode: JsonElement? = null,
    @SerialName("currency_prefix") val currencyPrefix: JsonElement? = null,
    @SerialName("currency_suffix") val currencySuffix: JsonElement? = null,
    @SerialName("balance_notice_show") val balanceNoticeShow: JsonElement? = null,
    @SerialName("recharge_money_notice_content") val rechargeMoneyNotice: JsonElement? = null,
    @SerialName("recharge_pay_notice_content") val rechargePayNotice: JsonElement? = null,
    @SerialName("feedback_type") val feedbackType: List<FeedbackType> = emptyList(),
) {
    val captchaVerifyRequired: Boolean get() = captchaClientVerify.jsonFlag()
    val captchaUpdateRequired: Boolean get() = captchaClientUpdate.jsonFlag()
    val captchaSecurityVerifyRequired: Boolean get() = captchaClientSecurityVerify.jsonFlag()
    val rechargeEnabled: Boolean get() = rechargeOpen.jsonFlag(default = true)
    val rechargeMinAmount: Double get() = rechargeMin.jsonText().toDoubleOrNull() ?: 0.0
    val rechargeMaxAmount: Double get() = rechargeMax.jsonText().toDoubleOrNull() ?: 0.0
    val balanceNoticeVisible: Boolean get() = balanceNoticeShow.jsonFlag()
    val prefix: String get() = currencyPrefix.jsonText().ifBlank { "¥" }
    val suffix: String get() = currencySuffix.jsonText()
    val rechargeMoneyNoticeText: String get() = rechargeMoneyNotice.jsonText()
    val rechargePayNoticeText: String get() = rechargePayNotice.jsonText()
    val prohibitedFields: Set<String>
        get() = prohibitChanges.mapNotNull { (it as? JsonPrimitive)?.content }.toSet()
    val languages: List<LangOption>
        get() = langList.filter { it.displayLang.isNotBlank() }
}
