package com.mianyupro.client.core.host

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class IndexAccount(
    val id: Long = 0,
    val username: String = "",
    val email: String = "",
    @SerialName("phone_code") val phoneCode: Int = 0,
    val phone: String = "",
    val credit: String = "0.00",
    @SerialName("host_num") val hostNum: Int = 0,
    @SerialName("host_active_num") val hostActiveNum: Int = 0,
    @SerialName("expiring_count") val expiringCount: Int = 0,
    @SerialName("unpaid_order") val unpaidOrder: Int = 0,
    val consume: String = "0.00",
    @SerialName("this_month_consume") val thisMonthConsume: String = "0.00",
)

@Serializable
data class IndexData(val account: IndexAccount? = null)

@Serializable
data class IndexHost(
    val id: Long = 0,
    @SerialName("product_id") val productId: Long = 0,
    @SerialName("product_name") val productName: String = "",
    val name: String = "",
    @SerialName("due_time") val dueTime: Long = 0,
    val status: String = "",
    @SerialName("client_notes") val clientNotes: String = "",
    val type: String = "",
    val ip: String = "",
)

@Serializable
data class IndexHostPage(
    val list: List<IndexHost> = emptyList(),
    val count: Int = 0,
    @SerialName("expiring_count") val expiringCount: Int = 0,
)

@Serializable
data class HostItem(
    val id: Long = 0,
    @SerialName("product_id") val productId: Long = 0,
    @SerialName("product_name") val productName: String = "",
    val name: String = "",
    @SerialName("active_time") val activeTime: Long = 0,
    @SerialName("due_time") val dueTime: Long = 0,
    @SerialName("first_payment_amount") val firstPaymentAmount: String = "0.00",
    @SerialName("billing_cycle") val billingCycle: String = "",
    val status: String = "",
    @SerialName("renew_amount") val renewAmount: String = "0.00",
    @SerialName("client_notes") val clientNotes: String = "",
    @SerialName("dedicate_ip") val dedicateIp: String = "",
    @SerialName("ip_num") val ipNum: Int = 0,
    @SerialName("assign_ip") val assignIp: String = "",
    val module: String? = null,
    @SerialName("show_base_info") val showBaseInfo: Int = 0,
    @SerialName("renew_forbidden") val renewForbidden: Int = 0,
)

@Serializable
data class HostPage(val list: List<HostItem> = emptyList(), val count: Int = 0)

@Serializable
data class HostDetail(
    val id: Long = 0,
    @SerialName("order_id") val orderId: Long = 0,
    @SerialName("product_id") val productId: Long = 0,
    val name: String = "",
    val notes: String = "",
    @SerialName("first_payment_amount") val firstPaymentAmount: String = "0.00",
    @SerialName("renew_amount") val renewAmount: String = "0.00",
    @SerialName("billing_cycle") val billingCycle: String = "",
    @SerialName("billing_cycle_name") val billingCycleName: String = "",
    @SerialName("billing_cycle_time") val billingCycleTime: Long = 0,
    @SerialName("active_time") val activeTime: Long = 0,
    @SerialName("due_time") val dueTime: Long = 0,
    val status: String = "",
    @SerialName("suspend_type") val suspendType: String = "",
    @SerialName("suspend_reason") val suspendReason: String = "",
    @SerialName("base_price") val basePrice: String = "0.00",
    @SerialName("auto_release_time") val autoReleaseTime: Long = 0,
    @SerialName("next_payment_time") val nextPaymentTime: Long = 0,
    @SerialName("renew_forbidden") val renewForbidden: Int = 0,
    @SerialName("product_name") val productName: String = "",
    @SerialName("upstream_host_id") val upstreamHostId: Long = 0,
    val agent: Int = 0,
    val mode: String = "",
    val addition: JsonElement? = null,
    @SerialName("auto_renew") val autoRenew: Int = 0,
    @SerialName("pay_type") val payType: String = "",
    val module: String? = null,
    @SerialName("change_billing_cycle_id") val changeBillingCycleId: Long = 0,
    @SerialName("keep_time_price") val keepTimePrice: String = "0.0000",
    @SerialName("on_demand_flow_price") val onDemandFlowPrice: String = "0.0000",
    @SerialName("product_on_demand") val productOnDemand: ProductOnDemand? = null,
)

@Serializable
data class ProductOnDemand(
    @SerialName("client_auto_delete") val clientAutoDelete: Int = 0,
    @SerialName("on_demand_to_duration") val onDemandToDuration: Int = 0,
    @SerialName("duration_to_on_demand") val durationToOnDemand: Int = 0,
)

@Serializable
data class HostDetailWrap(
    val host: HostDetail? = null,
    @SerialName("self_defined_field") val selfDefinedField: JsonElement? = null,
)

@Serializable
data class HostViewData(val content: String = "")

@Serializable
data class HostNotesRequest(val notes: String = "")

@Serializable
data class SuspendRequest(
    @SerialName("suspend_type") val suspendType: String,
    @SerialName("suspend_reason") val suspendReason: String? = null,
)

@Serializable
data class HostSpecificInfo(
    val id: Long = 0,
    val name: String = "",
    @SerialName("renew_amount") val renewAmount: String = "0.00",
    @SerialName("billing_cycle_name") val billingCycleName: String = "",
    @SerialName("due_time") val dueTime: Long = 0,
    @SerialName("ip_num") val ipNum: Int = 0,
    @SerialName("dedicate_ip") val dedicateIp: String = "",
    @SerialName("assign_ip") val assignIp: String = "",
    val country: String = "",
    @SerialName("country_code") val countryCode: String = "",
    @SerialName("country_id") val countryId: Long = 0,
    val city: String = "",
    val area: String = "",
)

@Serializable
data class HostIpData(
    @SerialName("dedicate_ip") val dedicateIp: String = "",
    @SerialName("assign_ip") val assignIp: String = "",
    @SerialName("ip_num") val ipNum: Int = 0,
)

@Serializable
data class HostStatusData(val status: String = "", val desc: String = "")

@Serializable
data class HostRealData(
    @SerialName("cpu_usage") val cpuUsage: String = "-",
    @SerialName("memory_total") val memoryTotal: String = "-",
    @SerialName("memory_usable") val memoryUsable: String = "-",
    @SerialName("memory_usage") val memoryUsage: String = "-1",
)

@Serializable
data class HostIpItem(
    val ip: String = "",
    @SerialName("subnet_mask") val subnetMask: String = "",
    val gateway: String = "",
)

@Serializable
data class HostIpPage(val list: List<HostIpItem> = emptyList(), val count: Int = 0)

@Serializable
data class HostLogItem(
    val id: Long = 0,
    val description: String = "",
    @SerialName("create_time") val createTime: Long = 0,
    val ip: String = "",
)

@Serializable
data class HostLogPage(val list: List<HostLogItem> = emptyList(), val count: Int = 0)

data class HostImageItem(val id: Long, val name: String)
data class HostImageGroup(val id: Long, val name: String, val images: List<HostImageItem>)

@Serializable
data class AutoReleaseRequest(@SerialName("auto_release_time") val autoReleaseTime: Long)

@Serializable
data class CreatedOrderData(
    val id: Long = 0,
    val amount: String = "0.00",
)

@Serializable
data class ConversionDuration(
    val id: Long = 0,
    val price: String = "0.00",
    @SerialName("name_show") val nameShow: String = "",
    @SerialName("base_price") val basePrice: String = "",
    val duration: Long = 0,
    @SerialName("billing_cycle") val billingCycle: String = "",
)

@Serializable
data class OnDemandDurationsData(
    val duration: List<ConversionDuration> = emptyList(),
    @SerialName("renew_forbidden") val renewForbidden: Int = 0,
)

@Serializable
data class DurationIdRequest(@SerialName("duration_id") val durationId: Long)

@Serializable
data class OnDemandPriceData(
    @SerialName("on_demand_price") val onDemandPrice: String = "0.00",
    @SerialName("base_renew_price") val baseRenewPrice: String = "",
    @SerialName("keep_time_price") val keepTimePrice: String = "",
    @SerialName("billing_cycle") val billingCycle: String = "",
    @SerialName("billing_cycle_name") val billingCycleName: String = "",
)

@Serializable
data class RenewCycle(
    val id: Long = 0,
    @SerialName("billing_cycle") val billingCycle: String = "",
    val price: String = "0.00",
    val duration: Long = 0,
    @SerialName("base_price") val basePrice: String = "",
    @SerialName("name_show") val nameShow: String = "",
)

@Serializable
data class RenewOptionsData(
    val host: List<RenewCycle> = emptyList(),
    @SerialName("renew_forbidden") val renewForbidden: Int = 0,
)

@Serializable
data class RenewRequest(
    @SerialName("billing_cycle") val billingCycle: String,
    val customfield: kotlinx.serialization.json.JsonObject = kotlinx.serialization.json.JsonObject(emptyMap()),
)

@Serializable
data class UpgradeProduct(
    val id: Long = 0,
    val name: String = "",
    @SerialName("pay_type") val payType: String = "",
    val price: String = "0.00",
    val cycle: String = "",
)

@Serializable
data class UpgradeProductList(val list: List<UpgradeProduct> = emptyList())

/**
 * 根据产品详情/列表项推断主机管理接口前缀：
 * mf_cloud -> remf_cloud，mf_dcim -> remf_dcim，代理商/分销(agent=1) -> remf_finance。
 */
fun resolveHostModulePrefix(module: String?, agent: Int): String? = when {
    module == "mf_cloud" -> "remf_cloud"
    module == "mf_dcim" -> "remf_dcim"
    module == "mf_finance" || (module == null && agent == 1) -> "remf_finance"
    else -> null
}
