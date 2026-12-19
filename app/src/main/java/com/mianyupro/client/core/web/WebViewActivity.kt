package com.mianyupro.client.core.web

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import com.mianyupro.client.core.auth.TokenStore
import com.mianyupro.client.core.config.ConfigRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * 仅用于三处：模块 VNC 画布、支付 data.html、富文本（帮助/公告）。
 * 进入前注入 idcsmart_jwt Cookie；拦截支付宝/微信 scheme 唤起对应 App。
 */
@AndroidEntryPoint
class WebViewActivity : ComponentActivity() {

    @Inject
    lateinit var tokenStore: TokenStore

    @Inject
    lateinit var configRepository: ConfigRepository

    companion object {
        private const val EXTRA_URL = "url"
        private const val EXTRA_HTML = "html"

        fun newIntent(activity: Activity, url: String, html: String? = null): Intent =
            Intent(activity, WebViewActivity::class.java)
                .putExtra(EXTRA_URL, url)
                .putExtra(EXTRA_HTML, html)
    }

    private lateinit var webView: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targetUrl = intent.getStringExtra(EXTRA_URL) ?: configRepository.baseUrlSync()
        val html = intent.getStringExtra(EXTRA_HTML)

        webView = WebView(this)
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            useWideViewPort = true
            loadWithOverviewMode = true
        }

        val jwt = tokenStore.token()
        if (!jwt.isNullOrBlank()) {
            CookieManager.getInstance().setCookie(targetUrl, WebCookieBridge.cookieFor(jwt))
            CookieManager.getInstance().flush()
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest,
            ): Boolean = handleUrl(request.url.toString())

            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView, url: String): Boolean =
                handleUrl(url)
        }

        if (html != null) {
            webView.loadDataWithBaseURL(
                configRepository.baseUrlSync(),
                html,
                "text/html",
                "UTF-8",
                null,
            )
        } else {
            webView.loadUrl(targetUrl)
        }

        setContentView(webView)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) webView.goBack() else finish()
            }
        })
    }

    private fun handleUrl(url: String): Boolean {
        val scheme = runCatching { Uri.parse(url).scheme?.lowercase() }.getOrNull()
        return when {
            scheme == null -> false
            scheme == "alipays" || scheme == "alipay" ||
                scheme == "weixin" || scheme == "wechat" ->
                openExternal(url)

            scheme == "http" || scheme == "https" -> {
                val host = runCatching { Uri.parse(url).host }.getOrNull()
                val configHost = runCatching {
                    Uri.parse(configRepository.baseUrlSync()).host
                }.getOrNull()
                if (host != null && host == configHost) false else openExternal(url)
            }

            else -> openExternal(url)
        }
    }

    private fun openExternal(url: String): Boolean = runCatching {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        true
    }.getOrDefault(true)

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}