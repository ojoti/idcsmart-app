package com.mianyupro.client.feature.commerce

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.commerce.ChangeGatewayRequest
import com.mianyupro.client.core.commerce.CombineRequest
import com.mianyupro.client.core.commerce.CommerceRepository
import com.mianyupro.client.core.commerce.Gateway
import com.mianyupro.client.core.commerce.Order
import com.mianyupro.client.core.commerce.OrderIdsRequest
import com.mianyupro.client.core.commerce.OrderTransaction
import com.mianyupro.client.core.commerce.VoucherRequest
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

enum class OrderTab { ALL, UNPAID, PAID }

data class VoucherItem(
    val url: String,
    val name: String,
    val saveName: String,
)

fun Order.vouchers(): List<VoucherItem> = voucher.map { obj ->
    val url = (obj["url"] as? JsonPrimitive)?.contentOrNull.orEmpty()
    val saveName = (obj["save_name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
    val name = (obj["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
        .ifBlank { saveName.substringAfterLast("^", saveName) }
    VoucherItem(url = url, name = name, saveName = saveName)
}

private val deletableStatuses = setOf("Unpaid", "WaitUpload", "WaitReview", "ReviewFail")

fun canDeleteOrder(order: Order): Boolean =
    order.status in deletableStatuses &&
        !(order.status == "Unpaid" && order.type == "on_demand")

fun canCombineOrder(order: Order): Boolean =
    order.status == "Unpaid" && order.type == "on_demand"

data class OrdersUiState(
    val loading: Boolean = true,
    val orders: List<Order> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    val tab: OrderTab = OrderTab.ALL,
    val selecting: Boolean = false,
    val selected: Set<Long> = emptySet(),
    val busy: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class OrdersViewModel @Inject constructor(
    private val repository: CommerceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(OrdersUiState())
    val state: StateFlow<OrdersUiState> = _state.asStateFlow()

    fun selectTab(tab: OrderTab) = _state.update {
        it.copy(tab = tab, selecting = false, selected = emptySet())
    }

    fun refresh() {
        _state.update { it.copy(page = 1) }
        load(append = false)
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.orders.size >= s.total) return
        _state.update { it.copy(page = s.page + 1) }
        load(append = true)
    }

    fun filteredOrders(): List<Order> {
        val tab = _state.value.tab
        return _state.value.orders.filter {
            when (tab) {
                OrderTab.ALL -> true
                OrderTab.UNPAID -> it.status == "Unpaid"
                OrderTab.PAID -> it.status == "Paid"
            }
        }
    }

    fun toggleSelecting() = _state.update {
        it.copy(selecting = !it.selecting, selected = emptySet())
    }

    fun toggleSelected(id: Long) = _state.update {
        val next = if (id in it.selected) it.selected - id else it.selected + id
        it.copy(selected = next)
    }

    fun exitSelection() = _state.update { it.copy(selecting = false, selected = emptySet()) }

    fun delete(id: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.api().deleteOrder(id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        refresh()
                        onDone()
                    } else {
                        _state.update { it.copy(message = response.msg) }
                    }
                }
                .onFailure { e -> _state.update { it.copy(message = e.message) } }
        }
    }

    fun batchDelete() {
        val s = _state.value
        if (s.busy || s.selected.isEmpty()) return
        val ids = s.selected.toList()
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching { repository.api().batchDeleteOrders(OrderIdsRequest(ids)) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                busy = false,
                                selecting = false,
                                selected = emptySet(),
                                message = response.msg.ifBlank { "删除成功" },
                            )
                        }
                        refresh()
                    } else {
                        _state.update {
                            it.copy(busy = false, message = response.msg.ifBlank { "删除失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(busy = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun combineSelected(onPay: (Long) -> Unit) {
        val s = _state.value
        if (s.busy || s.selected.isEmpty()) return
        val selectedOrders = s.orders.filter { it.id in s.selected }
        if (selectedOrders.isEmpty() || !selectedOrders.all(::canCombineOrder)) {
            _state.update { it.copy(message = "仅支持合并未支付且类型为按需计费的订单") }
            return
        }
        val ids = selectedOrders.map { it.id }
        viewModelScope.launch {
            _state.update { it.copy(busy = true) }
            runCatching { repository.api().combineOnDemand(CombineRequest(ids)) }
                .onSuccess { response ->
                    val data = response.data
                    when {
                        response.code == "Paid" -> {
                            _state.update {
                                it.copy(
                                    busy = false,
                                    selecting = false,
                                    selected = emptySet(),
                                    message = response.msg.ifBlank { "合并成功，订单已支付" },
                                )
                            }
                            refresh()
                        }

                        response.status == 200 && data != null && data.id > 0 -> {
                            _state.update {
                                it.copy(busy = false, selecting = false, selected = emptySet())
                            }
                            onPay(data.id)
                            refresh()
                        }

                        else -> _state.update {
                            it.copy(busy = false, message = response.msg.ifBlank { "合并失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(busy = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun load(append: Boolean = false) {
        val s = _state.value
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching { repository.api().orders(page = s.page, limit = 20) }
                .onSuccess { response ->
                    val data = response.data
                    val merged = if (append) s.orders + data?.list.orEmpty() else data?.list.orEmpty()
                    _state.update {
                        it.copy(
                            loading = false,
                            orders = merged,
                            total = data?.count ?: merged.size,
                            message = if (response.status != 200) response.msg else it.message,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }
}

data class PendingVoucher(val saveName: String, val name: String)

data class OrderDetailUiState(
    val loading: Boolean = true,
    val order: Order? = null,
    val gateways: List<Gateway> = emptyList(),
    val transactions: List<OrderTransaction> = emptyList(),
    val pendingVouchers: List<PendingVoucher> = emptyList(),
    val changingGateway: Boolean = false,
    val submittingApplication: Boolean = false,
    val uploading: Boolean = false,
    val submittingVoucher: Boolean = false,
    val message: String? = null,
    val deleted: Boolean = false,
)

@HiltViewModel
class OrderDetailViewModel @Inject constructor(
    private val repository: CommerceRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(OrderDetailUiState())
    val state: StateFlow<OrderDetailUiState> = _state.asStateFlow()

    fun load(id: Long, showLoading: Boolean = true) {
        viewModelScope.launch {
            _state.update {
                if (showLoading) {
                    it.copy(loading = true, deleted = false, pendingVouchers = emptyList())
                } else {
                    it.copy(loading = false)
                }
            }
            runCatching {
                val order = repository.api().order(id)
                val gateways = repository.api().gateways()
                val transactions = runCatching { repository.api().orderTransactions(id) }.getOrNull()
                Triple(order, gateways, transactions)
            }.onSuccess { (orderResponse, gatewayResponse, transactionResponse) ->
                if (orderResponse.status == 200) {
                    _state.update {
                        it.copy(
                            loading = false,
                            order = orderResponse.data?.order,
                            gateways = gatewayResponse.data?.list.orEmpty(),
                            transactions = transactionResponse?.data?.list.orEmpty(),
                        )
                    }
                } else {
                    _state.update {
                        it.copy(loading = false, message = orderResponse.msg)
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun changeGateway(sign: String) {
        val order = _state.value.order ?: return
        viewModelScope.launch {
            _state.update { it.copy(changingGateway = true) }
            runCatching { repository.api().changeGateway(order.id, ChangeGatewayRequest(sign)) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update { it.copy(changingGateway = false) }
                        load(order.id, showLoading = false)
                    } else {
                        _state.update { it.copy(changingGateway = false, message = response.msg) }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(changingGateway = false, message = e.message) }
                }
        }
    }

    fun submitApplication() {
        val order = _state.value.order ?: return
        if (_state.value.submittingApplication) return
        viewModelScope.launch {
            _state.update { it.copy(submittingApplication = true) }
            runCatching { repository.api().submitApplication(order.id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                submittingApplication = false,
                                message = response.msg.ifBlank { "已提交，请上传支付凭证" },
                            )
                        }
                        load(order.id, showLoading = false)
                    } else {
                        _state.update {
                            it.copy(
                                submittingApplication = false,
                                message = response.msg.ifBlank { "提交失败" },
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(submittingApplication = false, message = e.message) }
                }
        }
    }

    fun addVoucher(uri: Uri) {
        if (_state.value.uploading) return
        viewModelScope.launch {
            _state.update { it.copy(uploading = true) }
            runCatching {
                val resolver = context.contentResolver
                val name = queryDisplayName(uri) ?: "voucher_${System.currentTimeMillis()}"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("无法读取文件")
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                val part = MultipartBody.Part.createFormData(
                    "file",
                    name,
                    bytes.toRequestBody(mime.toMediaTypeOrNull()),
                )
                repository.api().upload(part) to name
            }.onSuccess { (response, name) ->
                val result = response.data
                if (response.status == 200 && result != null && result.saveName.isNotBlank()) {
                    _state.update {
                        it.copy(
                            uploading = false,
                            pendingVouchers = it.pendingVouchers + PendingVoucher(result.saveName, name),
                        )
                    }
                } else {
                    _state.update {
                        it.copy(uploading = false, message = response.msg.ifBlank { "上传失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(uploading = false, message = e.message ?: "上传失败") }
            }
        }
    }

    fun removePendingVoucher(saveName: String) = _state.update { state ->
        state.copy(pendingVouchers = state.pendingVouchers.filterNot { it.saveName == saveName })
    }

    fun submitVouchers() {
        val s = _state.value
        val order = s.order ?: return
        if (s.submittingVoucher || s.uploading) return
        val existing = order.vouchers().map { it.saveName }.filter { it.isNotBlank() }
        val added = s.pendingVouchers.map { it.saveName }
        val all = (existing + added).distinct()
        if (all.isEmpty()) {
            _state.update { it.copy(message = "请先上传支付凭证") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(submittingVoucher = true) }
            runCatching { repository.api().uploadVoucher(order.id, VoucherRequest(all)) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                submittingVoucher = false,
                                pendingVouchers = emptyList(),
                                message = response.msg.ifBlank { "凭证已提交，等待审核" },
                            )
                        }
                        load(order.id, showLoading = false)
                    } else {
                        _state.update {
                            it.copy(
                                submittingVoucher = false,
                                message = response.msg.ifBlank { "提交失败" },
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(submittingVoucher = false, message = e.message) }
                }
        }
    }

    fun delete() {
        val order = _state.value.order ?: return
        viewModelScope.launch {
            runCatching { repository.api().deleteOrder(order.id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update { it.copy(deleted = true) }
                    } else {
                        _state.update { it.copy(message = response.msg) }
                    }
                }
                .onFailure { e -> _state.update { it.copy(message = e.message) } }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull()
}
