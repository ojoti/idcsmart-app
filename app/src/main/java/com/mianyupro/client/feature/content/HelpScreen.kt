package com.mianyupro.client.feature.content

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.content.ContentRepository
import com.mianyupro.client.core.content.HelpCategory
import com.mianyupro.client.core.content.HelpDetail
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HelpUiState(
    val loading: Boolean = true,
    val categories: List<HelpCategory> = emptyList(),
    val keywords: String = "",
    val searching: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class HelpViewModel @Inject constructor(
    private val repository: ContentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HelpUiState())
    val state: StateFlow<HelpUiState> = _state.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching { repository.api().helpIndex() }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                loading = false,
                                categories = response.data?.index.orEmpty(),
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(loading = false, message = response.msg.ifBlank { "加载失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun setKeywords(value: String) = _state.update { it.copy(keywords = value) }

    fun search() {
        val keywords = _state.value.keywords.trim()
        if (keywords.isEmpty()) {
            load()
            return
        }
        if (_state.value.searching) return
        viewModelScope.launch {
            _state.update { it.copy(searching = true) }
            runCatching { repository.api().helps(keywords = keywords, page = 1, limit = 50) }
                .onSuccess { response ->
                    val list = response.data?.list.orEmpty()
                    _state.update {
                        it.copy(
                            searching = false,
                            loading = false,
                            categories = list,
                            message = when {
                                response.status != 200 -> response.msg.ifBlank { "搜索失败" }
                                list.isEmpty() -> "未找到相关内容"
                                else -> it.message
                            },
                        )
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(searching = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpScreen(
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    viewModel: HelpViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.load() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("帮助中心") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OutlinedTextField(
                value = state.keywords,
                onValueChange = viewModel::setKeywords,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                placeholder = { Text("搜索帮助文档") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = viewModel::search, enabled = !state.searching) {
                        Icon(Icons.Filled.Search, contentDescription = "搜索")
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.search() }),
            )
            when {
                (state.loading || state.searching) && state.categories.isEmpty() -> {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                }

                state.categories.isEmpty() -> {
                    Text(
                        "暂无帮助文档",
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                else -> {
                    LazyColumn(Modifier.fillMaxSize().weight(1f)) {
                        state.categories.forEachIndexed { ci, category ->
                            if (category.name.isNotBlank()) {
                                item(key = "cat-$ci-${category.id}") {
                                    Text(
                                        category.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(
                                            start = 16.dp,
                                            end = 16.dp,
                                            top = 12.dp,
                                            bottom = 6.dp,
                                        ),
                                    )
                                }
                            }
                            items(category.helps, key = { "help-$ci-${it.id}" }) { help ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpen(help.id) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                ) {
                                    Text(
                                        help.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Icon(
                                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                HorizontalDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

data class HelpDetailUiState(
    val loading: Boolean = true,
    val detail: HelpDetail? = null,
    val message: String? = null,
)

@HiltViewModel
class HelpDetailViewModel @Inject constructor(
    private val repository: ContentRepository,
    private val configRepository: ConfigRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(HelpDetailUiState())
    val state: StateFlow<HelpDetailUiState> = _state.asStateFlow()

    fun baseUrl(): String = configRepository.baseUrlSync()

    fun load(id: Long) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, detail = null) }
            runCatching { repository.api().help(id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                loading = false,
                                detail = response.data?.help,
                                message = if (response.data?.help == null) "帮助文档不存在" else it.message,
                            )
                        }
                    } else {
                        _state.update {
                            it.copy(loading = false, message = response.msg.ifBlank { "加载失败" })
                        }
                    }
                }
                .onFailure { e ->
                    _state.update { it.copy(loading = false, message = e.message ?: "网络异常") }
                }
        }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpDetailScreen(
    helpId: Long,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    viewModel: HelpDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(helpId) { viewModel.load(helpId) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("帮助详情") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val detail = state.detail
        when {
            state.loading -> {
                Box(
                    Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center,
                ) { CircularProgressIndicator() }
            }

            detail == null -> {
                Text("帮助文档不存在", modifier = Modifier.padding(padding).padding(24.dp))
            }

            else -> {
                ContentDetailBody(
                    documentTitle = detail.title,
                    tag = "",
                    time = detail.createTime,
                    html = detail.content,
                    baseUrl = viewModel.baseUrl(),
                    prev = detail.prev,
                    next = detail.next,
                    onOpen = onOpen,
                    modifier = Modifier.padding(padding),
                )
            }
        }
    }
}
