package com.mianyupro.client.core.ui

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

fun mobileHtml(html: String): String {
    val head = """
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <style>
          html, body { margin: 0; padding: 0; }
          body { font-size: 15px; line-height: 1.65; word-break: break-word; }
          img, video, iframe, table { max-width: 100% !important; height: auto !important; }
          pre { white-space: pre-wrap; word-break: break-word; }
        </style>
    """.trimIndent()
    val headClose = Regex("</head>", RegexOption.IGNORE_CASE)
    val bodyOpen = Regex("<body[^>]*>", RegexOption.IGNORE_CASE)
    return when {
        headClose.containsMatchIn(html) -> headClose.replaceFirst(html, "$head</head>")
        bodyOpen.containsMatchIn(html) -> bodyOpen.replaceFirst(html, "<head>$head</head>$0")
        else -> "<!DOCTYPE html><html><head>$head</head><body>$html</body></html>"
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RichContent(
    html: String,
    baseUrl: String,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier.fillMaxWidth(),
        factory = { ctx ->
            val siteHost = runCatching { Uri.parse(baseUrl).host }.getOrNull()
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                setBackgroundColor(Color.TRANSPARENT)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest,
                    ): Boolean {
                        val uri = request.url
                        val scheme = uri.scheme?.lowercase()
                        if (scheme != "http" && scheme != "https") {
                            runCatching {
                                view.context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            }
                            return true
                        }
                        if (siteHost != null && uri.host == siteHost) return false
                        return runCatching {
                            view.context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                            true
                        }.getOrDefault(true)
                    }
                }
            }
        },
        update = { view ->
            val doc = mobileHtml(html)
            if (view.tag != doc) {
                view.tag = doc
                view.loadDataWithBaseURL(baseUrl, doc, "text/html", "UTF-8", null)
            }
        },
    )
}
