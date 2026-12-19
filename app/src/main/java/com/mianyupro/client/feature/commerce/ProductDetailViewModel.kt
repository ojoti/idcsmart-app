package com.mianyupro.client.feature.commerce

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.commerce.CommerceRepository
import com.mianyupro.client.core.commerce.ConfigOption
import com.mianyupro.client.core.commerce.ProductDetail
import com.mianyupro.client.core.config.ConfigRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProductDetailUiState(
    val loading: Boolean = true,
    val detail: ProductDetail? = null,
    val nativeConfigSupported: Boolean = false,
    val stockQty: Int? = null,
    val message: String? = null,
)

@HiltViewModel
class ProductDetailViewModel @Inject constructor(
    private val commerceRepository: CommerceRepository,
    private val configRepository: ConfigRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProductDetailUiState())
    val state: StateFlow<ProductDetailUiState> = _state.asStateFlow()

    fun load(productId: Long) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, message = null) }
            runCatching {
                val detailResponse = commerceRepository.api().product(productId)
                val optionResponse = runCatching {
                    commerceRepository.api().resellerOrderPage(productId)
                }.getOrNull()
                val stockResponse = runCatching {
                    commerceRepository.api().productStock(productId)
                }.getOrNull()
                Triple(detailResponse, optionResponse, stockResponse)
            }.onSuccess { (detailResponse, optionResponse, stockResponse) ->
                if (detailResponse.status == 200) {
                    val supported = optionResponse?.product != null &&
                        optionResponse.option.all { it.optionType in SUPPORTED_TYPES }
                    val stock = stockResponse?.takeIf { it.status == 200 }?.data?.product
                    val product = detailResponse.data?.product
                    val stockQty = when {
                        stock != null && stock.stockControl == 1 -> stock.qty
                        product != null && product.stockControl == 1 -> product.qty
                        else -> null
                    }
                    _state.update {
                        it.copy(
                            loading = false,
                            detail = product,
                            nativeConfigSupported = supported,
                            stockQty = stockQty,
                        )
                    }
                } else {
                    _state.update {
                        it.copy(loading = false, message = detailResponse.msg.ifBlank { "加载失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
            }
        }
    }

    fun webConfigUrl(productId: Long): String =
        configRepository.baseUrlSync().trimEnd('/') + "/cart/goods.htm?product_id=$productId"

    fun clearMessage() = _state.update { it.copy(message = null) }

    companion object {
        /** 原生支持的配置项类型；未知类型回退模块网页 */
        val SUPPORTED_TYPES = setOf(1, 2, 3, 5, 6, 8, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19)
    }
}