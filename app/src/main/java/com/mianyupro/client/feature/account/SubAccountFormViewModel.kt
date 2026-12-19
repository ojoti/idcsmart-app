package com.mianyupro.client.feature.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.account.AccountRepository
import com.mianyupro.client.core.account.Country
import com.mianyupro.client.core.account.CountryPage
import com.mianyupro.client.core.host.HostItem
import com.mianyupro.client.core.host.HostPage
import com.mianyupro.client.core.host.HostRepository
import com.mianyupro.client.core.network.ApiResponse
import com.mianyupro.client.core.plugin.AuthListData
import com.mianyupro.client.core.plugin.AuthNode
import com.mianyupro.client.core.plugin.ModuleItem
import com.mianyupro.client.core.plugin.ModuleListData
import com.mianyupro.client.core.plugin.PluginRepository
import com.mianyupro.client.core.plugin.SubAccountDetailWrap
import com.mianyupro.client.core.plugin.SubAccountSaveRequest
import com.mianyupro.client.core.plugin.pluginActionError
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

internal val SUB_ACCOUNT_NOTICE_OPTIONS = listOf(
    "product" to "产品通知",
    "marketing" to "营销通知",
    "ticket" to "工单通知",
    "cost" to "费用通知",
    "recommend" to "推介通知",
    "system" to "系统通知",
)

private val SUB_ACCOUNT_EMAIL_REGEX = Regex("^[A-Za-z0-9_-]+@[A-Za-z0-9_-]+(\\.[A-Za-z0-9_-]+)+$")

internal fun isValidSubAccountEmail(value: String): Boolean = SUB_ACCOUNT_EMAIL_REGEX.matches(value)

internal fun isValidSubAccountPassword(value: String): Boolean =
    value.length in 6..32 && value.none {
        it.isWhitespace() || it in '\u3400'..'\u4DBF' || it in '\u4E00'..'\u9FEF'
    }

internal fun authSubtreeIds(node: AuthNode): List<Long> =
    listOf(node.id) + node.child.flatMap { authSubtreeIds(it) }

internal fun authLeafIds(node: AuthNode): List<Long> =
    if (node.child.isEmpty()) listOf(node.id) else node.child.flatMap { authLeafIds(it) }

internal fun authFindNode(tree: List<AuthNode>, id: Long): AuthNode? {
    for (node in tree) {
        if (node.id == id) return node
        authFindNode(node.child, id)?.let { return it }
    }
    return null
}

private val ACCOUNT_INFO_TITLES = setOf("账户信息", "賬戶信息", "account information")
private val OUTLINE_TITLES = setOf("概要", "summary")

internal fun findOutlineAuthId(tree: List<AuthNode>): Long? {
    fun anyOutline(nodes: List<AuthNode>): AuthNode? {
        for (node in nodes) {
            if (node.title.trim().lowercase() in OUTLINE_TITLES) return node
            anyOutline(node.child)?.let { return it }
        }
        return null
    }
    fun underAccountInfo(nodes: List<AuthNode>, inside: Boolean): AuthNode? {
        for (node in nodes) {
            val isAccountInfo = inside || node.title.trim().lowercase() in ACCOUNT_INFO_TITLES
            if (isAccountInfo && node.title.trim().lowercase() in OUTLINE_TITLES) return node
            underAccountInfo(node.child, isAccountInfo)?.let { return it }
        }
        return null
    }
    return underAccountInfo(tree, false)?.id ?: anyOutline(tree)?.id
}

internal fun authIdsForSubmit(tree: List<AuthNode>, selected: Set<Long>, requiredId: Long?): List<Long> {
    val result = mutableSetOf<Long>()
    if (requiredId != null) result += requiredId
    fun collect(nodes: List<AuthNode>, ancestors: List<Long>) {
        for (node in nodes) {
            val path = ancestors + node.id
            if (node.id in selected) result += path
            collect(node.child, path)
        }
    }
    collect(tree, emptyList())
    return result.sorted()
}

internal enum class AuthCheckState { Unchecked, Indeterminate, Checked }

internal fun authCheckState(node: AuthNode, selected: Set<Long>): AuthCheckState {
    val leaves = authLeafIds(node)
    if (leaves.isEmpty()) return if (node.id in selected) AuthCheckState.Checked else AuthCheckState.Unchecked
    val count = leaves.count { it in selected }
    return when {
        count == 0 -> AuthCheckState.Unchecked
        count == leaves.size -> AuthCheckState.Checked
        else -> AuthCheckState.Indeterminate
    }
}

data class SubAccountFormUiState(
    val loading: Boolean = true,
    val editingId: Long? = null,
    val username: String = "",
    val email: String = "",
    val phoneCode: Int = 44,
    val phone: String = "",
    val password: String = "",
    val visibleProduct: String = "module",
    val modules: List<ModuleItem> = emptyList(),
    val selectedModules: Set<String> = emptySet(),
    val hosts: List<HostItem> = emptyList(),
    val selectedHostIds: Set<Long> = emptySet(),
    val authTree: List<AuthNode> = emptyList(),
    val selectedAuth: Set<Long> = emptySet(),
    val requiredAuthId: Long? = null,
    val notice: Set<String> = emptySet(),
    val countries: List<Country> = emptyList(),
    val showCountryPicker: Boolean = false,
    val submitting: Boolean = false,
    val saved: Boolean = false,
    val message: String? = null,
)

private data class SubAccountFormLoad(
    val auth: ApiResponse<AuthListData>,
    val modules: ApiResponse<ModuleListData>?,
    val hosts: ApiResponse<HostPage>?,
    val countries: ApiResponse<CountryPage>?,
    val detail: ApiResponse<SubAccountDetailWrap>?,
)

@HiltViewModel
class SubAccountFormViewModel @Inject constructor(
    private val pluginRepository: PluginRepository,
    private val hostRepository: HostRepository,
    private val accountRepository: AccountRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SubAccountFormUiState())
    val state: StateFlow<SubAccountFormUiState> = _state.asStateFlow()

    fun load(accountId: Long?) {
        _state.value = SubAccountFormUiState(loading = true, editingId = accountId)
        viewModelScope.launch {
            runCatching {
                val pluginApi = pluginRepository.api()
                val hostApi = hostRepository.api()
                val accountApi = accountRepository.api()
                coroutineScope {
                    val authDef = async { pluginApi.authList() }
                    val moduleDef = async { runCatching { pluginApi.moduleList() }.getOrNull() }
                    val hostDef = async { runCatching { hostApi.hosts(page = 1, limit = 100) }.getOrNull() }
                    val countryDef = async { runCatching { accountApi.countries(null) }.getOrNull() }
                    val detailDef = accountId?.let { id ->
                        async { runCatching { pluginApi.subAccountDetail(id) }.getOrNull() }
                    }
                    SubAccountFormLoad(
                        auth = authDef.await(),
                        modules = moduleDef.await(),
                        hosts = hostDef.await(),
                        countries = countryDef.await(),
                        detail = detailDef?.await(),
                    )
                }
            }.onSuccess { res ->
                val authRes = res.auth
                if (authRes.status != 200) {
                    _state.update {
                        it.copy(loading = false, message = authRes.msg.ifBlank { "加载权限列表失败" })
                    }
                    return@onSuccess
                }
                val tree = authRes.data?.list.orEmpty()
                val requiredId = findOutlineAuthId(tree)
                val modules = res.modules?.data?.list.orEmpty()
                val hosts = res.hosts?.data?.list.orEmpty()
                val countries = res.countries?.data?.list.orEmpty()
                val detailResponse = res.detail
                val detail = detailResponse?.data?.account
                if (accountId != null && detail == null) {
                    val msg = detailResponse?.msg?.ifBlank { null } ?: "加载子账户信息失败"
                    _state.update { it.copy(loading = false, message = msg) }
                    return@onSuccess
                }
                val allLeafIds = tree.flatMap { authLeafIds(it) }.toSet()
                _state.update { current ->
                    if (detail == null) {
                        current.copy(
                            loading = false,
                            authTree = tree,
                            requiredAuthId = requiredId,
                            selectedAuth = setOfNotNull(requiredId),
                            modules = modules,
                            hosts = hosts,
                            countries = countries,
                        )
                    } else {
                        val moduleNames = modules.map { it.name }.toSet()
                        val detailModules = if (modules.isEmpty()) {
                            detail.moduleNames
                        } else {
                            detail.moduleNames.filter { it in moduleNames }.toSet()
                        }
                        current.copy(
                            loading = false,
                            authTree = tree,
                            requiredAuthId = requiredId,
                            selectedAuth = (detail.authIds intersect allLeafIds) + setOfNotNull(requiredId),
                            modules = modules,
                            hosts = hosts,
                            countries = countries,
                            username = detail.username,
                            email = detail.email,
                            phoneCode = detail.phoneCodeInt.takeIf { it > 0 } ?: 44,
                            phone = detail.phone,
                            visibleProduct = detail.visibleProduct
                                .takeIf { it == "module" || it == "host" } ?: "module",
                            selectedModules = detailModules,
                            selectedHostIds = detail.hostIds,
                            notice = detail.noticeValues
                                .filter { value -> SUB_ACCOUNT_NOTICE_OPTIONS.any { it.first == value } }
                                .toSet(),
                        )
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(loading = false, message = pluginActionError(e)) }
            }
        }
    }

    fun setUsername(value: String) = _state.update { it.copy(username = value.take(50)) }

    fun setEmail(value: String) = _state.update { it.copy(email = value.take(100)) }

    fun setPhone(value: String) =
        _state.update { it.copy(phone = value.filter { ch -> ch.isDigit() }.take(11)) }

    fun setPassword(value: String) = _state.update { it.copy(password = value.take(32)) }

    fun openCountryPicker() = _state.update { it.copy(showCountryPicker = true) }

    fun closeCountryPicker() = _state.update { it.copy(showCountryPicker = false) }

    fun selectCountry(country: Country) = _state.update {
        val code = country.phoneCodeInt
        it.copy(phoneCode = if (code > 0) code else it.phoneCode, showCountryPicker = false)
    }

    fun setVisibleProduct(value: String) = _state.update {
        if (value == "module" || value == "host") it.copy(visibleProduct = value) else it
    }

    fun toggleModule(name: String) = _state.update {
        it.copy(
            selectedModules = if (name in it.selectedModules) {
                it.selectedModules - name
            } else {
                it.selectedModules + name
            },
        )
    }

    fun toggleHost(id: Long) = _state.update {
        it.copy(
            selectedHostIds = if (id in it.selectedHostIds) {
                it.selectedHostIds - id
            } else {
                it.selectedHostIds + id
            },
        )
    }

    fun toggleNotice(value: String) = _state.update {
        it.copy(notice = if (value in it.notice) it.notice - value else it.notice + value)
    }

    fun toggleAuth(id: Long) {
        _state.update { current ->
            if (id == current.requiredAuthId) return@update current
            val node = authFindNode(current.authTree, id) ?: return@update current
            val subtree = authSubtreeIds(node).toSet()
            val checked = authLeafIds(node).all { it in current.selectedAuth }
            val newSelected = if (checked) current.selectedAuth - subtree else current.selectedAuth + subtree
            val withRequired = current.requiredAuthId?.let { newSelected + it } ?: newSelected
            current.copy(selectedAuth = withRequired)
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    fun consumeSaved() = _state.update { it.copy(saved = false) }

    private fun fail(message: String) = _state.update { it.copy(message = message) }

    fun submit() {
        val s = _state.value
        if (s.submitting) return
        val editing = s.editingId != null
        val username = s.username.trim()
        val email = s.email.trim()
        val phone = s.phone.trim()
        if (!editing && username.isBlank()) {
            fail("请输入账户名称")
            return
        }
        if (email.isBlank() && phone.isBlank()) {
            fail("邮箱与手机号至少填写一项")
            return
        }
        if (email.isNotBlank() && !isValidSubAccountEmail(email)) {
            fail("请输入正确的邮箱地址")
            return
        }
        if (phone.isNotBlank() && (phone.length > 11 || phone.any { !it.isDigit() })) {
            fail("请输入正确的手机号")
            return
        }
        val password = s.password
        if (!editing && password.isBlank()) {
            fail("请输入登录密码")
            return
        }
        if (password.isNotBlank() && !isValidSubAccountPassword(password)) {
            fail("密码需为 6~32 位字符，不能包含空格或中文")
            return
        }
        val requiredId = s.requiredAuthId
        if (requiredId != null && requiredId !in s.selectedAuth) {
            fail("请勾选「账户信息 - 概要」基础权限")
            return
        }
        val auth = authIdsForSubmit(s.authTree, s.selectedAuth, requiredId)
        if (auth.isEmpty()) {
            fail("请至少选择一项权限")
            return
        }
        val moduleList = if (s.visibleProduct == "module") s.selectedModules.toList() else emptyList()
        if (s.visibleProduct == "module" && moduleList.isEmpty()) {
            fail("请至少选择一个可见的产品类型")
            return
        }
        val hostIds = if (s.visibleProduct == "host") s.selectedHostIds.toList() else emptyList()
        if (s.visibleProduct == "host" && hostIds.isEmpty()) {
            fail("请至少选择一个可见的具体产品")
            return
        }
        val notice = SUB_ACCOUNT_NOTICE_OPTIONS.map { it.first }.filter { it in s.notice }
        val request = SubAccountSaveRequest(
            username = if (editing) null else username,
            email = email.ifBlank { null },
            phoneCode = if (phone.isBlank()) null else s.phoneCode,
            phone = phone.ifBlank { null },
            password = password.ifBlank { null },
            auth = auth,
            notice = notice,
            visibleProduct = s.visibleProduct,
            module = moduleList,
            hostId = hostIds,
        )
        viewModelScope.launch {
            _state.update { it.copy(submitting = true, message = null) }
            runCatching {
                val api = pluginRepository.api()
                if (editing) {
                    api.updateSubAccount(s.editingId ?: 0L, request)
                } else {
                    api.createSubAccount(request)
                }
            }.onSuccess { res ->
                if (res.status == 200) {
                    _state.update {
                        it.copy(
                            submitting = false,
                            saved = true,
                            message = res.msg.ifBlank { "保存成功" },
                        )
                    }
                } else {
                    _state.update {
                        it.copy(submitting = false, message = res.msg.ifBlank { "保存失败" })
                    }
                }
            }.onFailure { e ->
                _state.update { it.copy(submitting = false, message = pluginActionError(e)) }
            }
        }
    }
}
