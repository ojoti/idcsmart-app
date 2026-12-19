package com.mianyupro.client.feature.account

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.plugin.CertCompanyRequest
import com.mianyupro.client.core.plugin.CertCustomField
import com.mianyupro.client.core.plugin.CertOrderRequest
import com.mianyupro.client.core.plugin.CertPersonRequest
import com.mianyupro.client.core.plugin.CertPlugin
import com.mianyupro.client.core.plugin.CertificationInfo
import com.mianyupro.client.core.plugin.PluginRepository
import com.mianyupro.client.core.plugin.pluginActionError
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import javax.inject.Inject

data class CertificationUiState(
    val loading: Boolean = true,
    val info: CertificationInfo? = null,
    val message: String? = null,
    val formLoading: Boolean = false,
    val formType: String = "person",
    val formSessionActive: Boolean = false,
    val step: Int = 0,
    val plugins: List<CertPlugin> = emptyList(),
    val pluginName: String = "",
    val customFields: List<CertCustomField> = emptyList(),
    val customValues: Map<String, String> = emptyMap(),
    val cardName: String = "",
    val cardType: Int = 1,
    val cardNumber: String = "",
    val phone: String = "",
    val company: String = "",
    val companyOrganCode: String = "",
    val legalPersonType: Int = 1,
    val uploads: Map<String, String> = emptyMap(),
    val uploadingSlot: String? = null,
    val proceeding: Boolean = false,
    val submitting: Boolean = false,
    val submitted: Boolean = false,
    val payOrderId: Long? = null,
    val html: String? = null,
    val continuing: Boolean = false,
)

@HiltViewModel
class CertificationViewModel @Inject constructor(
    private val pluginRepository: PluginRepository,
    private val configRepository: ConfigRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(CertificationUiState())
    val state: StateFlow<CertificationUiState> = _state.asStateFlow()

    fun baseUrl(): String = configRepository.baseUrlSync()

    fun load() = loadInfo(showLoading = true)

    private fun loadInfo(showLoading: Boolean) {
        viewModelScope.launch {
            if (showLoading) _state.update { it.copy(loading = true) }
            runCatching { pluginRepository.api().certificationInfo() }
                .onSuccess { res ->
                    val info = res.data
                    if (res.status == 200 && info != null) {
                        _state.update { it.copy(loading = false, info = info) }
                    } else {
                        _state.update {
                            it.copy(
                                loading = false,
                                message = res.msg.ifBlank { "加载实名认证信息失败" },
                            )
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = pluginActionError(e)) }
                }
        }
    }

    fun continueAuth() {
        if (_state.value.continuing) return
        viewModelScope.launch {
            _state.update { it.copy(continuing = true, message = null) }
            runCatching { pluginRepository.api().certificationAuth() }
                .onSuccess { res ->
                    val html = res.data?.html.orEmpty()
                    if (res.status == 200 && html.isNotBlank()) {
                        _state.update { it.copy(continuing = false, html = html) }
                    } else {
                        val code = res.data?.codeValue ?: 0
                        val msg = when (code) {
                            10000 -> "请重新提交实名认证资料"
                            10001 -> "当前状态无需继续认证，已为您刷新"
                            else -> res.msg.ifBlank { "暂无法获取认证页面" }
                        }
                        _state.update { it.copy(continuing = false, message = msg) }
                        loadInfo(showLoading = false)
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(continuing = false, message = pluginActionError(e)) }
                }
        }
    }

    fun onAuthReturn() {
        viewModelScope.launch {
            var attempts = 0
            while (attempts < 15) {
                val res = runCatching { pluginRepository.api().certificationStatus() }.getOrNull() ?: break
                if (res.status != 200) break
                val data = res.data ?: break
                if (!(data.codeValue == 2 && data.refreshValue == 0)) break
                attempts++
                delay(3000)
            }
            loadInfo(showLoading = false)
        }
    }

    fun consumeHtml() = _state.update { it.copy(html = null) }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun consumeSubmitted() = _state.update { it.copy(submitted = false) }

    fun consumePayOrder() = _state.update { it.copy(payOrderId = null) }

    fun openForm(type: String) {
        val s = _state.value
        if (s.formType == type && s.formSessionActive) return
        _state.update {
            it.copy(
                formLoading = true,
                formType = type,
                formSessionActive = true,
                step = 0,
                plugins = emptyList(),
                pluginName = "",
                customFields = emptyList(),
                customValues = emptyMap(),
                cardName = "",
                cardType = 1,
                cardNumber = "",
                phone = "",
                company = "",
                companyOrganCode = "",
                legalPersonType = 1,
                uploads = emptyMap(),
                uploadingSlot = null,
                proceeding = false,
                submitting = false,
                submitted = false,
                payOrderId = null,
                message = null,
            )
        }
        viewModelScope.launch {
            runCatching {
                val api = pluginRepository.api()
                if (_state.value.info == null) {
                    val infoRes = runCatching { api.certificationInfo() }.getOrNull()
                    val info = infoRes?.data
                    if (infoRes?.status == 200 && info != null) {
                        _state.update { it.copy(info = info) }
                    }
                }
                api.certificationPlugins()
            }.onSuccess { res ->
                if (res.status == 200) {
                    val plugins = res.data?.list.orEmpty().filter { it.certificationType.contains(type) }
                    _state.update {
                        it.copy(
                            formLoading = false,
                            plugins = plugins,
                            pluginName = plugins.firstOrNull()?.name.orEmpty(),
                        )
                    }
                } else {
                    _state.update {
                        it.copy(formLoading = false, message = res.msg.ifBlank { "加载认证方式失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(formLoading = false, message = pluginActionError(e)) }
            }
        }
    }

    fun selectPlugin(name: String) = _state.update {
        if (it.pluginName == name) {
            it
        } else {
            it.copy(
                pluginName = name,
                customFields = emptyList(),
                customValues = emptyMap(),
                uploads = emptyMap(),
            )
        }
    }

    fun backToSelect() = _state.update { it.copy(step = 0) }

    fun proceed() {
        val s = _state.value
        if (s.proceeding || s.formLoading) return
        val plugin = s.plugins.firstOrNull { it.name == s.pluginName } ?: return
        val type = s.formType
        viewModelScope.launch {
            _state.update { it.copy(proceeding = true, message = null) }
            runCatching { pluginRepository.api().certificationPluginConfig(plugin.name, type) }
                .onSuccess { res ->
                    val cfg = res.data
                    if (res.status != 200 || cfg == null) {
                        _state.update {
                            it.copy(proceeding = false, message = res.msg.ifBlank { "加载认证配置失败" })
                        }
                        return@onSuccess
                    }
                    val order = cfg.orderInfo
                    if (order != null && order.status in listOf("WaitUpload", "WaitReview", "ReviewFail")) {
                        _state.update {
                            it.copy(
                                proceeding = false,
                                message = "您已有待处理的实名认证订单，请先完成支付",
                            )
                        }
                        return@onSuccess
                    }
                    if (order != null && order.status == "Unpaid" && order.id > 0) {
                        _state.update { it.copy(proceeding = false, payOrderId = order.id) }
                        return@onSuccess
                    }
                    if (cfg.needPay && (order == null || order.status == "Cancelled")) {
                        runCatching {
                            pluginRepository.api().certificationPluginOrder(
                                CertOrderRequest(name = plugin.name, type = type),
                            )
                        }.onSuccess { orderRes ->
                            val orderId = orderRes.data?.orderIdValue ?: 0
                            if (orderRes.status == 200 && orderId > 0) {
                                _state.update { it.copy(proceeding = false, payOrderId = orderId) }
                            } else {
                                _state.update {
                                    it.copy(
                                        proceeding = false,
                                        message = orderRes.msg.ifBlank { "创建实名认证订单失败" },
                                    )
                                }
                            }
                        }.onFailure { e ->
                            _state.update { it.copy(proceeding = false, message = pluginActionError(e)) }
                        }
                        return@onSuccess
                    }
                    val fieldsOk = fetchCustomFields(plugin.name)
                    _state.update {
                        if (fieldsOk) it.copy(proceeding = false, step = 1) else it.copy(proceeding = false)
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(proceeding = false, message = pluginActionError(e)) }
                }
        }
    }

    private suspend fun fetchCustomFields(name: String): Boolean {
        val type = _state.value.formType
        return runCatching { pluginRepository.api().certificationCustomFields(name, type) }
            .fold(
                onSuccess = { res ->
                    if (res.status != 200) {
                        _state.update { it.copy(message = res.msg.ifBlank { "加载认证资料项失败" }) }
                        false
                    } else {
                        val fields = res.data?.customFields.orEmpty()
                        _state.update { current ->
                            val values = fields.associate { field ->
                                val existing = current.customValues[field.field].orEmpty().trim()
                                val initial = when (field.type) {
                                    "select" -> {
                                        val keys = field.optionPairs.map { it.first }
                                        existing.takeIf { it in keys }
                                            ?: field.valueText.takeIf { it in keys }
                                            ?: keys.firstOrNull().orEmpty()
                                    }
                                    "file" -> existing
                                    else -> existing.ifBlank { field.valueText }
                                }
                                field.field to initial
                            }
                            current.copy(customFields = fields, customValues = values)
                        }
                        true
                    }
                },
                onFailure = { e ->
                    _state.update { it.copy(message = pluginActionError(e)) }
                    false
                },
            )
    }

    fun setCardName(value: String) = _state.update { it.copy(cardName = value.take(50)) }

    fun setCardType(value: Int) = _state.update {
        if (value in 1..8) it.copy(cardType = value) else it
    }

    fun setCardNumber(value: String) = _state.update { it.copy(cardNumber = value.take(50)) }

    fun setPhone(value: String) =
        _state.update { it.copy(phone = value.filter { ch -> ch.isDigit() }.take(20)) }

    fun setCompany(value: String) = _state.update { it.copy(company = value.take(100)) }

    fun setCompanyOrganCode(value: String) =
        _state.update { it.copy(companyOrganCode = value.take(50)) }

    fun setLegalPersonType(value: Int) = _state.update {
        if (value == 1 || value == 2) it.copy(legalPersonType = value) else it
    }

    fun setCustomValue(field: String, value: String) = _state.update {
        it.copy(customValues = it.customValues + (field to value))
    }

    fun removeUpload(slot: String) {
        _state.update { current ->
            if (slot.startsWith("custom:")) {
                val field = slot.removePrefix("custom:")
                current.copy(customValues = current.customValues + (field to ""))
            } else {
                current.copy(uploads = current.uploads - slot)
            }
        }
    }

    fun uploadFile(slot: String, uri: Uri) {
        if (_state.value.uploadingSlot != null) return
        viewModelScope.launch {
            _state.update { it.copy(uploadingSlot = slot, message = null) }
            runCatching {
                val resolver = context.contentResolver
                val name = queryDisplayName(uri) ?: "file_${System.currentTimeMillis()}"
                val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: throw IllegalStateException("无法读取文件")
                val mime = resolver.getType(uri) ?: "application/octet-stream"
                val part = MultipartBody.Part.createFormData(
                    "file",
                    name,
                    bytes.toRequestBody(mime.toMediaTypeOrNull()),
                )
                pluginRepository.api().upload(part)
            }.onSuccess { res ->
                val saveName = res.data?.saveName.orEmpty()
                if (res.status == 200 && saveName.isNotBlank()) {
                    _state.update { current ->
                        if (slot.startsWith("custom:")) {
                            val field = slot.removePrefix("custom:")
                            current.copy(
                                uploadingSlot = null,
                                customValues = current.customValues + (field to saveName),
                            )
                        } else {
                            current.copy(uploadingSlot = null, uploads = current.uploads + (slot to saveName))
                        }
                    }
                } else {
                    _state.update {
                        it.copy(uploadingSlot = null, message = res.msg.ifBlank { "上传失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(uploadingSlot = null, message = pluginActionError(e)) }
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull()

    private fun fail(message: String) = _state.update { it.copy(message = message) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val plugin = s.plugins.firstOrNull { it.name == s.pluginName }
        if (plugin == null) {
            fail("请选择认证方式")
            return
        }
        for (field in s.customFields) {
            val value = s.customValues[field.field].orEmpty().trim()
            if (field.requiredFlag && value.isBlank()) {
                fail(
                    when (field.type) {
                        "file" -> "请上传${field.title}"
                        "select" -> "请选择${field.title}"
                        else -> "请填写${field.title}"
                    },
                )
                return
            }
        }
        val type = s.formType
        val authTemplate = s.info?.authTemplate == true
        if (type == "person") {
            if (s.cardName.isBlank()) {
                fail("请输入姓名")
                return
            }
            if (s.cardNumber.isBlank()) {
                fail("请输入证件号码")
                return
            }
            if (s.info?.uploadRequired == true) {
                if (s.uploads["img_one"].isNullOrBlank()) {
                    fail("请上传身份证人像页")
                    return
                }
                if (s.uploads["img_two"].isNullOrBlank()) {
                    fail("请上传身份证国徽页")
                    return
                }
            }
        } else {
            if (s.company.isBlank()) {
                fail("请输入企业名称")
                return
            }
            if (s.companyOrganCode.isBlank()) {
                fail("请输入统一社会信用代码")
                return
            }
            if (authTemplate && s.legalPersonType == 2 && s.uploads["auth_letter"].isNullOrBlank()) {
                fail("请上传授权委托书")
                return
            }
            if (s.info?.uploadRequired == true && s.uploads["img_three"].isNullOrBlank()) {
                fail("请上传营业执照")
                return
            }
        }
        val custom = buildMap<String, JsonElement> {
            for (field in s.customFields) {
                val value = s.customValues[field.field].orEmpty().trim()
                if (value.isBlank()) continue
                put(
                    field.field,
                    if (field.type == "file") {
                        JsonArray(listOf(JsonPrimitive(value)))
                    } else {
                        JsonPrimitive(value)
                    },
                )
            }
        }
        val customMap: Map<String, JsonElement>? = if (custom.isEmpty()) null else custom
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching {
                val api = pluginRepository.api()
                if (type == "person") {
                    api.certificationPerson(
                        CertPersonRequest(
                            pluginName = plugin.name,
                            cardName = s.cardName.trim(),
                            cardType = s.cardType,
                            cardNumber = s.cardNumber.trim(),
                            phone = s.phone.trim().ifBlank { null },
                            imgOne = s.uploads["img_one"]?.takeIf { v -> v.isNotBlank() },
                            imgTwo = s.uploads["img_two"]?.takeIf { v -> v.isNotBlank() },
                            customFields = customMap,
                        ),
                    )
                } else {
                    api.certificationCompany(
                        CertCompanyRequest(
                            pluginName = plugin.name,
                            company = s.company.trim(),
                            companyOrganCode = s.companyOrganCode.trim(),
                            legalPersonType = if (authTemplate) s.legalPersonType else 1,
                            cardName = "",
                            cardType = 1,
                            cardNumber = "",
                            phone = null,
                            imgThree = s.uploads["img_three"]?.takeIf { v -> v.isNotBlank() },
                            authLetter = if (authTemplate && s.legalPersonType == 2) {
                                s.uploads["auth_letter"]?.takeIf { v -> v.isNotBlank() }
                            } else {
                                null
                            },
                            customFields = customMap,
                        ),
                    )
                }
            }.onSuccess { res ->
                if (res.status == 200) {
                    _state.update {
                        it.copy(
                            submitting = false,
                            submitted = true,
                            formSessionActive = false,
                            message = res.msg.ifBlank { "实名认证资料已提交" },
                        )
                    }
                    requestAuthHtml()
                } else {
                    _state.update {
                        it.copy(submitting = false, message = res.msg.ifBlank { "提交失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(submitting = false, message = pluginActionError(e)) }
            }
        }
    }

    private fun requestAuthHtml() {
        viewModelScope.launch {
            runCatching { pluginRepository.api().certificationAuth() }
                .onSuccess { res ->
                    val html = res.data?.html.orEmpty()
                    if (res.status == 200 && html.isNotBlank()) {
                        _state.update { it.copy(html = html) }
                    }
                }
        }
    }
}
