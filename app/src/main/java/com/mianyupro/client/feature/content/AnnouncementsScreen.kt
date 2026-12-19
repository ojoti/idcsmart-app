package com.mianyupro.client.feature.content

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import com.mianyupro.client.core.ui.glass.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mianyupro.client.core.config.ConfigRepository
import com.mianyupro.client.core.content.AnnouncementDetail
import com.mianyupro.client.core.content.AnnouncementItem
import com.mianyupro.client.core.content.ContentRepository
import com.mianyupro.client.core.ui.formatTimestamp
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AnnouncementsUiState(
    val loading: Boolean = true,
    val items: List<AnnouncementItem> = emptyList(),
    val page: Int = 1,
    val total: Int = 0,
    val loadingMore: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class AnnouncementsViewModel @Inject constructor(
    private val repository: ContentRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AnnouncementsUiState())
    val state: StateFlow<AnnouncementsUiState> = _state.asStateFlow()

    fun refresh() {
        _state.update { it.copy(page = 1) }
        load(append = false)
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || s.items.size >= s.total) return
        _state.update { it.copy(page = s.page + 1) }
        load(append = true)
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    private fun load(append: Boolean) {
        val s = _state.value
        viewModelScope.launch {
            _state.update {
                if (append) it.copy(loadingMore = true) else it.copy(loading = true)
            }
            runCatching { repository.api().announcements(page = s.page, limit = 20) }
                .onSuccess { response ->
                    val data = response.data
                    val merged = if (append) s.items + data?.list.orEmpty() else data?.list.orEmpty()
                    _state.update {
                        it.copy(
                            loading = false,
                            loadingMore = false,
                            items = merged,
                            total = data?.count ?: merged.size,
                            message = if (response.status != 200) response.msg else it.message,
                        )
                    }
                }
                .onFailure { e ->
                    _state.update {
                        it.copy(loading = false, loadingMore = false, message = e.message ?: "网络异常")
                    }
                }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnnouncementsScreen(
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    viewModel: AnnouncementsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(Unit) { viewModel.refresh() }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("公告") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Filled.Refresh, contentDescription = "刷新")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            when {
                state.loading && state.items.isEmpty() -> {
                    CircularProgressIndicator(Modifier.align(Alignment.Center))
                }

                state.items.isEmpty() -> {
                    Text(
                        "暂无公告",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }

                else -> {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(state.items, key = { it.id }) { item ->
                            Card(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .clickable { onOpen(item.id) },
                            ) {
                                Column(Modifier.padding(14.dp)) {
                                    Text(
                                        item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (item.type.isNotBlank()) {
                                            Text(
                                                item.type,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                            Spacer(Modifier.weight(1f))
                                        } else {
                                            Spacer(Modifier.weight(1f))
                                        }
                                        Text(
                                            formatTimestamp(item.createTime),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                        )
                                    }
                                }
                            }
                        }
                        if (state.items.size < state.total) {
                            item {
                                TextButton(
                                    onClick = viewModel::loadMore,
                                    modifier = Modifier.fillMaxWidth(),
                                    enabled = !state.loadingMore,
                                ) { Text(if (state.loadingMore) "加载中…" else "加载更多") }
                            }
                        }
                    }
                }
            }
        }
    }
}

data class AnnouncementDetailUiState(
    val loading: Boolean = true,
    val detail: AnnouncementDetail? = null,
    val message: String? = null,
)

@HiltViewModel
class AnnouncementDetailViewModel @Inject constructor(
    private val repository: ContentRepository,
    private val configRepository: ConfigRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AnnouncementDetailUiState())
    val state: StateFlow<AnnouncementDetailUiState> = _state.asStateFlow()

    fun baseUrl(): String = configRepository.baseUrlSync()

    fun load(id: Long) {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, detail = null) }
            runCatching { repository.api().announcement(id) }
                .onSuccess { response ->
                    if (response.status == 200) {
                        _state.update {
                            it.copy(
                                loading = false,
                                detail = response.data?.announcement,
                                message = if (response.data?.announcement == null) "公告不存在" else it.message,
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
fun AnnouncementDetailScreen(
    announcementId: Long,
    onBack: () -> Unit,
    onOpen: (Long) -> Unit,
    viewModel: AnnouncementDetailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(announcementId) { viewModel.load(announcementId) }
    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("公告详情") },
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
                Text("公告不存在", modifier = Modifier.padding(padding).padding(24.dp))
            }

            else -> {
                ContentDetailBody(
                    documentTitle = detail.title,
                    tag = detail.type,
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
