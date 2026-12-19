package com.mianyupro.client.feature.content

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mianyupro.client.core.content.NavigationRef
import com.mianyupro.client.core.ui.RichContent
import com.mianyupro.client.core.ui.formatTimestamp

@Composable
fun ContentDetailBody(
    documentTitle: String,
    tag: String,
    time: Long,
    html: String,
    baseUrl: String,
    prev: NavigationRef,
    next: NavigationRef,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(documentTitle, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (tag.isNotBlank()) {
                    Text(
                        tag,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    formatTimestamp(time),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
        HorizontalDivider()
        RichContent(
            html = html,
            baseUrl = baseUrl,
            modifier = Modifier.weight(1f),
        )
        if (prev.id > 0 || next.id > 0) {
            HorizontalDivider()
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                TextButton(
                    onClick = { onOpen(prev.id) },
                    enabled = prev.id > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        if (prev.id > 0) "上一篇：${prev.title.ifBlank { "#${prev.id}" }}" else "上一篇",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                TextButton(
                    onClick = { onOpen(next.id) },
                    enabled = next.id > 0,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        if (next.id > 0) "下一篇：${next.title.ifBlank { "#${next.id}" }}" else "下一篇",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
