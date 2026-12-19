package com.mianyupro.client.core.commerce

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class ProductGroup(
    val id: Long,
    val name: String = "",
    @SerialName("parent_id") val parentId: Long = 0,
    val description: String = "",
    val type: String = "",
)

@Serializable
data class ProductGroupList(
    val list: List<ProductGroup> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class ProductItem(
    val id: Long,
    val name: String = "",
    val description: String = "",
    val price: String = "0.00",
    val cycle: String = "",
    @SerialName("pay_type") val payType: String = "",
    @SerialName("stock_control") val stockControl: Int = 0,
    val qty: Int = 0,
    @SerialName("product_group_id_second") val groupIdSecond: Long = 0,
    @SerialName("product_group_name_second") val groupNameSecond: String = "",
    @SerialName("product_group_id_first") val groupIdFirst: Long = 0,
    @SerialName("product_group_name_first") val groupNameFirst: String = "",
    val recommend: Int = 0,
)

@Serializable
data class ProductPage(
    val list: List<ProductItem> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class ProductDetail(
    val id: Long,
    val name: String = "",
    val description: String = "",
    val price: String = "0.00",
    val cycle: String = "",
    @SerialName("pay_type") val payType: String = "",
    @SerialName("stock_control") val stockControl: Int = 0,
    val qty: Int = 0,
    @SerialName("product_group_id") val groupId: Long = 0,
    @SerialName("product_group_id_first") val groupIdFirst: Long = 0,
    val module: String? = null,
    val show: Int = 0,
    val customfield: List<JsonObject> = emptyList(),
)

@Serializable
data class ProductDetailWrap(val product: ProductDetail)

@Serializable
data class CartItem(
    @SerialName("product_id") val productId: Long,
    val name: String = "",
    val description: String = "",
    @SerialName("config_options") val configOptions: JsonObject? = null,
    val qty: Int = 1,
    val customfield: JsonObject? = null,
    @SerialName("self_defined_field") val selfDefinedField: JsonObject? = null,
    @SerialName("stock_control") val stockControl: Int = 0,
    @SerialName("stock_qty") val stockQty: Int = 0,
) {
    val promoCode: String?
        get() = (customfield?.get("promo_code") as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
}

@Serializable
data class CartData(val list: List<CartItem> = emptyList())

@Serializable
data class AddCartRequest(
    @SerialName("product_id") val productId: Long,
    @SerialName("config_options") val configOptions: JsonObject,
    val qty: Int = 1,
    val customfield: JsonObject = JsonObject(emptyMap()),
    @SerialName("self_defined_field") val selfDefinedField: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class SettleCartRequest(
    val positions: List<Int>,
    val customfield: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class SettleProductRequest(
    @SerialName("product_id") val productId: Long,
    @SerialName("config_options") val configOptions: JsonObject,
    val qty: Int = 1,
    val customfield: JsonObject = JsonObject(emptyMap()),
    @SerialName("self_defined_field") val selfDefinedField: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class SettleResult(
    @SerialName("order_id") val orderId: Long = 0,
)

@Serializable
data class Gateway(
    val id: Long = 0,
    val name: String = "",
    val title: String = "",
    val url: String? = null,
)

@Serializable
data class GatewayList(
    val list: List<Gateway> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class PayRequest(val id: Long, val gateway: String)

@Serializable
data class PayData(val html: String? = null)

@Serializable
data class CreditRequest(val id: Long, val use: Int)

@Serializable
data class RechargeRequest(val amount: String, val gateway: String)

@Serializable
data class OrderItem(
    val id: Long = 0,
    val description: String = "",
    val amount: String = "0.00",
    @SerialName("host_id") val hostId: Long = 0,
    @SerialName("product_name") val productName: String = "",
    @SerialName("host_name") val hostName: String = "",
    @SerialName("billing_cycle") val billingCycle: String = "",
    @SerialName("host_status") val hostStatus: String = "",
)

@Serializable
data class Order(
    val id: Long,
    val type: String = "",
    val amount: String = "0.00",
    @SerialName("create_time") val createTime: Long = 0,
    @SerialName("pay_time") val payTime: Long = 0,
    val status: String = "",
    val gateway: String = "",
    @SerialName("gateway_sign") val gatewaySign: String = "",
    val credit: String = "0.00",
    val notes: String = "",
    @SerialName("amount_unpaid") val amountUnpaid: String = "0.00",
    val voucher: List<JsonObject> = emptyList(),
    @SerialName("review_fail_reason") val reviewFailReason: String = "",
    @SerialName("unpaid_timeout") val unpaidTimeout: Long = 0,
    @SerialName("remain_pay_time") val remainPayTime: Long = 0,
    val description: String = "",
    val items: List<OrderItem> = emptyList(),
    @SerialName("product_names") val productNames: List<String> = emptyList(),
    @SerialName("host_id") val hostId: Long = 0,
    @SerialName("host_name") val hostName: String = "",
)

@Serializable
data class OrderPage(
    val list: List<Order> = emptyList(),
    val count: Int = 0,
)

@Serializable
data class OrderDetailWrap(val order: Order)

@Serializable
data class ChangeGatewayRequest(val gateway: String)

@Serializable
data class OrderIdsRequest(val id: List<Long>)

@Serializable
data class VoucherRequest(val voucher: List<String>)

@Serializable
data class CombineRequest(val ids: List<Long>)

@Serializable
data class CombineResult(
    val id: Long = 0,
    val amount: String = "0.00",
)

@Serializable
data class OrderTransaction(
    @SerialName("create_time") val createTime: Long = 0,
    @SerialName("host_id") val hostId: Long = 0,
    @SerialName("host_name") val hostName: String = "",
    @SerialName("product_id") val productId: Long = 0,
    @SerialName("product_name") val productName: String = "",
    val description: String = "",
    val amount: String = "0.00",
)

@Serializable
data class OrderTransactionList(val list: List<OrderTransaction> = emptyList())

// ===== 上游 reseller 配置页（mf_finance 系列） =====

@Serializable
data class OptionPageResponse(
    val status: Int = 0,
    val msg: String = "",
    val servers: List<JsonObject> = emptyList(),
    val product: OptionPageProduct? = null,
    val option: List<ConfigOption> = emptyList(),
)

@Serializable
data class OptionPageProduct(
    val id: Long = 0,
    val name: String = "",
    val description: String = "",
    @SerialName("allow_qty") val allowQty: Int = 1,
    @SerialName("stock_control") val stockControl: Int = 0,
    val qty: Int = 0,
    val host: JsonObject? = null,
    val password: JsonObject? = null,
    val cycle: List<BillingCycle> = emptyList(),
)

@Serializable
data class BillingCycle(
    val billingcycle: String = "monthly",
    @SerialName("billingcycle_zh") val nameZh: String = "",
)

@Serializable
data class ConfigOption(
    val id: Long,
    @SerialName("option_name") val optionName: String = "",
    @SerialName("option_type") val optionType: Int = 0,
    @SerialName("qty_minimum") val qtyMinimum: Long = 0,
    @SerialName("qty_maximum") val qtyMaximum: Long = 0,
    val unit: String = "",
    val description: String = "",
    val sub: List<ConfigOptionSub> = emptyList(),
)

@Serializable
data class ConfigOptionSub(
    val id: Long = 0,
    @SerialName("option_name") val optionName: String = "",
    val pricing: String = "0.00",
    @SerialName("qty_minimum") val qtyMinimum: Long = 0,
    @SerialName("qty_maximum") val qtyMaximum: Long = 0,
    @SerialName("show_pricing") val showPricing: String = "",
    @SerialName("country_code") val countryCode: String = "",
    val area: List<ConfigArea> = emptyList(),
)

@Serializable
data class ConfigArea(
    val id: Long = 0,
    val pricing: String = "0.00",
    @SerialName("area_zh") val areaZh: String = "",
    val area: String = "",
)

@Serializable
data class ConfigPreview(
    val name: String = "",
    val value: String = "",
    val price: String = "0",
)

@Serializable
data class ConfigPrice(
    val price: String = "0.00",
    @SerialName("price_total") val priceTotal: String = "0.00",
    @SerialName("price_promo_code_discount") val pricePromoCodeDiscount: String? = null,
    @SerialName("base_price") val basePrice: String = "0.00",
    @SerialName("renew_price") val renewPrice: String = "0.00",
    @SerialName("billing_cycle") val billingCycle: String = "",
    val duration: Long = 0,
    val preview: List<ConfigPreview> = emptyList(),
)

@Serializable
data class ConfigCalcRequest(
    @SerialName("product_id") val productId: Long,
    @SerialName("config_options") val configOptions: JsonObject,
    val qty: Int = 1,
    val customfield: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class PromoCodeApplyRequest(
    val scene: String,
    @SerialName("promo_code") val promoCode: String,
    @SerialName("product_id") val productId: Long,
    val qty: Int,
    val amount: String,
    @SerialName("billing_cycle_time") val billingCycleTime: Long,
)

@Serializable
data class PromoCodeApplyData(
    val discount: String = "0.00",
    val id: Long = 0,
    val loop: Int = 0,
    val renew: Int = 0,
    @SerialName("exclude_with_client_level") val excludeWithClientLevel: Int = 0,
)

@Serializable
data class PromoCodeHostData(
    @SerialName("promo_code") val promoCodes: List<String> = emptyList(),
)

@Serializable
data class SelfDefinedField(
    val id: Long = 0,
    @SerialName("field_name") val fieldName: String = "",
    @SerialName("field_type") val fieldType: String = "",
    val description: String = "",
    val regexpr: String = "",
    @SerialName("field_option") val fieldOption: String = "",
    @SerialName("is_required") val isRequired: Int = 0,
    @SerialName("show_client_host_list") val showClientHostList: Int = 0,
    @SerialName("explain_content") val explainContent: String = "",
) {
    val isExplain: Boolean get() = fieldType == "explain"
    val required: Boolean get() = isRequired == 1
    val options: List<String> get() = fieldOption.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}

@Serializable
data class SelfDefinedFieldListData(val data: List<SelfDefinedField> = emptyList())

@Serializable
data class ProductStock(
    val id: Long = 0,
    @SerialName("stock_control") val stockControl: Int = 0,
    val qty: Int = 0,
)

@Serializable
data class ProductStockWrap(val product: ProductStock? = null)

@Serializable
data class UpdateCartRequest(
    val position: Int,
    @SerialName("product_id") val productId: Long,
    @SerialName("config_options") val configOptions: JsonObject,
    val qty: Int,
    val customfield: JsonObject = JsonObject(emptyMap()),
    @SerialName("self_defined_field") val selfDefinedField: JsonObject = JsonObject(emptyMap()),
)

@Serializable
data class BatchDeletePositionsRequest(val positions: List<Int>)

/** 配置页 price 为 qty 件合计原价，优惠码 apply 的 amount 需要单件价格 */
internal fun promoUnitAmount(total: String, qty: Int): String = runCatching {
    java.math.BigDecimal(total)
        .divide(java.math.BigDecimal(qty.coerceAtLeast(1)), 2, java.math.RoundingMode.HALF_UP)
        .toPlainString()
}.getOrDefault(total)