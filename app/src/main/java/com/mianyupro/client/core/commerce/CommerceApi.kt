package com.mianyupro.client.core.commerce

import com.mianyupro.client.core.network.ApiResponse
import com.mianyupro.client.core.ticket.UploadResult
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface CommerceApi {

    @GET("product/group/first")
    suspend fun groupFirst(): ApiResponse<ProductGroupList>

    @GET("product/group/second")
    suspend fun groupSecond(@Query("id") parentId: Long): ApiResponse<ProductGroupList>

    @GET("product")
    suspend fun products(
        @Query("id") groupId: Long? = null,
        @Query("keywords") keywords: String? = null,
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<ProductPage>

    @GET("product/{id}")
    suspend fun product(@Path("id") id: Long): ApiResponse<ProductDetailWrap>

    @GET("product/{id}/remf_finance/order_page")
    suspend fun resellerOrderPage(@Path("id") id: Long): OptionPageResponse

    @GET("product/{id}/remf_finance/image")
    suspend fun resellerImages(@Path("id") id: Long): JsonElement

    @POST("product/{id}/config_option")
    suspend fun calculateConfig(
        @Path("id") id: Long,
        @Body request: ConfigCalcRequest,
    ): ApiResponse<ConfigPrice>

    @GET("product/{id}/stock")
    suspend fun productStock(@Path("id") id: Long): ApiResponse<ProductStockWrap>

    @GET("product/{id}/self_defined_field/order_page")
    suspend fun selfDefinedFields(@Path("id") id: Long): ApiResponse<SelfDefinedFieldListData>

    @POST("promo_code/apply")
    suspend fun applyPromoCode(@Body request: PromoCodeApplyRequest): ApiResponse<PromoCodeApplyData>

    @GET("cart")
    suspend fun cart(): ApiResponse<CartData>

    @POST("cart")
    suspend fun addCart(@Body request: AddCartRequest): ApiResponse<JsonElement>

    @PUT("cart/{position}")
    suspend fun updateCart(@Path("position") position: Int, @Body request: UpdateCartRequest): ApiResponse<JsonElement>

    @PUT("cart/{position}/qty")
    suspend fun updateCartQty(@Path("position") position: Int, @Body body: JsonObject): ApiResponse<JsonElement>

    @DELETE("cart/{position}")
    suspend fun deleteCartItem(@Path("position") position: Int): ApiResponse<JsonElement>

    @HTTP(method = "DELETE", path = "cart/batch", hasBody = true)
    suspend fun batchDeleteCart(@Body request: BatchDeletePositionsRequest): ApiResponse<JsonElement>

    @DELETE("cart")
    suspend fun clearCart(): ApiResponse<JsonElement>

    @POST("cart/settle")
    suspend fun settleCart(@Body request: SettleCartRequest): ApiResponse<SettleResult>

    @POST("product/settle")
    suspend fun settleProduct(@Body request: SettleProductRequest): ApiResponse<SettleResult>

    @GET("gateway")
    suspend fun gateways(): ApiResponse<GatewayList>

    @POST("pay")
    suspend fun pay(@Body request: PayRequest): ApiResponse<PayData>

    @GET("pay/{id}/status")
    suspend fun payStatus(@Path("id") id: Long): ApiResponse<JsonElement>

    @POST("credit")
    suspend fun credit(@Body request: CreditRequest): ApiResponse<JsonElement>

    @POST("recharge")
    suspend fun recharge(@Body request: RechargeRequest): ApiResponse<JsonElement>

    @GET("order")
    suspend fun orders(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
    ): ApiResponse<OrderPage>

    @GET("order/{id}")
    suspend fun order(@Path("id") id: Long): ApiResponse<OrderDetailWrap>

    @DELETE("order/{id}")
    suspend fun deleteOrder(@Path("id") id: Long): ApiResponse<JsonElement>

    @PUT("order/{id}/gateway")
    suspend fun changeGateway(@Path("id") id: Long, @Body body: ChangeGatewayRequest): ApiResponse<JsonElement>

    @GET("order/{id}/transaction_record")
    suspend fun orderTransactions(@Path("id") id: Long): ApiResponse<OrderTransactionList>

    @HTTP(method = "DELETE", path = "order", hasBody = true)
    suspend fun batchDeleteOrders(@Body request: OrderIdsRequest): ApiResponse<JsonElement>

    @POST("order/{id}/submit_application")
    suspend fun submitApplication(@Path("id") id: Long): ApiResponse<JsonElement>

    @PUT("order/{id}/voucher")
    suspend fun uploadVoucher(@Path("id") id: Long, @Body request: VoucherRequest): ApiResponse<JsonElement>

    @POST("order/on_demand/combine")
    suspend fun combineOnDemand(@Body request: CombineRequest): ApiResponse<CombineResult>

    @Multipart
    @POST("upload")
    suspend fun upload(@Part file: MultipartBody.Part): ApiResponse<UploadResult>
}