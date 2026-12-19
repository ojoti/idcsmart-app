package com.mianyupro.client.feature.content

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

enum class ContentEntry { ANNOUNCEMENTS, HELP, NEWS }

private sealed interface ContentDest {
    data class List(val entry: ContentEntry) : ContentDest
    data class Detail(val entry: ContentEntry, val id: Long) : ContentDest
}

@Composable
fun ContentFlow(
    initial: ContentEntry,
    initialAnnouncementId: Long? = null,
    onExit: () -> Unit,
) {
    var stack by remember(initial, initialAnnouncementId) {
        mutableStateOf(
            buildList<ContentDest> {
                add(ContentDest.List(initial))
                if (initial == ContentEntry.ANNOUNCEMENTS && initialAnnouncementId != null) {
                    add(ContentDest.Detail(ContentEntry.ANNOUNCEMENTS, initialAnnouncementId))
                }
            },
        )
    }

    fun pop() {
        if (stack.size > 1) {
            stack = stack.dropLast(1)
        } else {
            onExit()
        }
    }

    fun push(dest: ContentDest) {
        stack = stack + dest
    }

    fun replaceTop(dest: ContentDest) {
        stack = stack.dropLast(1) + dest
    }

    BackHandler { pop() }

    when (val current = stack.last()) {
        is ContentDest.List -> when (current.entry) {
            ContentEntry.ANNOUNCEMENTS -> AnnouncementsScreen(
                onBack = ::pop,
                onOpen = { id -> push(ContentDest.Detail(ContentEntry.ANNOUNCEMENTS, id)) },
            )

            ContentEntry.HELP -> HelpScreen(
                onBack = ::pop,
                onOpen = { id -> push(ContentDest.Detail(ContentEntry.HELP, id)) },
            )

            ContentEntry.NEWS -> NewsScreen(
                onBack = ::pop,
                onOpen = { id -> push(ContentDest.Detail(ContentEntry.NEWS, id)) },
            )
        }

        is ContentDest.Detail -> when (current.entry) {
            ContentEntry.ANNOUNCEMENTS -> AnnouncementDetailScreen(
                announcementId = current.id,
                onBack = ::pop,
                onOpen = { id -> replaceTop(ContentDest.Detail(ContentEntry.ANNOUNCEMENTS, id)) },
            )

            ContentEntry.HELP -> HelpDetailScreen(
                helpId = current.id,
                onBack = ::pop,
                onOpen = { id -> replaceTop(ContentDest.Detail(ContentEntry.HELP, id)) },
            )

            ContentEntry.NEWS -> NewsDetailScreen(
                newsId = current.id,
                onBack = ::pop,
                onOpen = { id -> replaceTop(ContentDest.Detail(ContentEntry.NEWS, id)) },
            )
        }
    }
}
