package com.andfast.browser.core.privacy

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.GeolocationPermissions
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import java.io.ByteArrayInputStream

data class WebViewCallbacks(
    val onPageStarted: (url: String) -> Unit,
    val onPageFinished: (url: String, title: String?) -> Unit,
    val onProgressChanged: (progress: Int) -> Unit,
    val onNavigationStateChanged: (canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    val onTrackerBlocked: (hostOrUrl: String) -> Unit,
    val onUrlCleaned: (removedParams: List<String>) -> Unit,
    val onDownloadRequested: (url: String, filename: String) -> Unit,
    val onErrorPage: (description: String, failingUrl: String) -> Unit,
    val onKillSwitchBlocked: () -> Unit
)

/**
 * Permanently hardened WebView factory.
 * - Zero cookies, zero DOM storage, zero history, zero telemetry
 * - Mandatory Ad/Tracker blocking, HTTPS-Only clearnet, URL sanitization, Fingerprint & WebRTC shield
 * - Strict Kill-Switch enforcement: refuses every navigation and request if Tor is disconnected
 */
object AndFastWebViewFactory {

    @SuppressLint("SetJavaScriptEnabled")
    fun createWebView(
        context: Context,
        isJavascriptEnabledProvider: () -> Boolean,
        isTorHealthyProvider: () -> Boolean,
        blocklistEngine: BlocklistEngine,
        callbacks: WebViewCallbacks
    ): WebView {
        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        applyHardenedSettings(
            webView = webView,
            javascriptEnabled = isJavascriptEnabledProvider(),
            isDesktop = false
        )

        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            val script = FingerprintShield.buildShieldScript(
                fingerprintProtection = true,
                webrtcBlock = true,
                blockBeacon = true
            )
            if (script.isNotEmpty()) {
                WebViewCompat.addDocumentStartJavaScript(webView, script, setOf("*"))
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                callbacks.onProgressChanged(newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                val url = view?.url ?: return
                callbacks.onPageFinished(url, title)
            }

            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                callback?.invoke(origin, false, false)
            }
        }

        webView.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val rawUrl = uri.toString()

                if (rawUrl == UrlSanitizer.HOME_URL) return false

                // Block non-HTTP(S) intent escapes (tel:, intent:, mailto:, market:)
                val scheme = uri.scheme?.lowercase()
                if (scheme != "http" && scheme != "https") {
                    return true
                }

                // Kill-Switch Gate: refuse navigation if Tor circuit is not active & healthy
                if (!isTorHealthyProvider()) {
                    view?.stopLoading()
                    callbacks.onKillSwitchBlocked()
                    return true
                }

                val upgraded = UrlSanitizer.enforceHttps(rawUrl)
                val sanitized = UrlSanitizer.sanitizeUrl(upgraded)
                if (sanitized.removedParams.isNotEmpty()) {
                    callbacks.onUrlCleaned(sanitized.removedParams)
                }

                if (sanitized.cleanUrl != rawUrl) {
                    view?.loadUrl(sanitized.cleanUrl)
                    return true
                }
                return false
            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val req = request ?: return null
                val url = req.url?.toString() ?: return null
                if (url.startsWith("about:") || url.startsWith("data:") || url.startsWith("blob:")) {
                    return null
                }

                // Kill-Switch Gate: refuse EVERY subresource if Tor is disconnected
                if (!isTorHealthyProvider()) {
                    callbacks.onKillSwitchBlocked()
                    return emptyBlockedResponse()
                }

                // Enforce HTTPS-Only on clearnet subresources
                if (url.startsWith("http://", ignoreCase = true) &&
                    !UrlSanitizer.isOnionUrl(url) && !UrlSanitizer.isLocalHost(url)
                ) {
                    return emptyBlockedResponse()
                }

                val pageHost = runCatching { req.requestHeaders["Referer"] }
                    .getOrNull()?.let { UrlSanitizer.extractHost(it) }
                if (blocklistEngine.isBlockedUrl(url, pageHost)) {
                    val blockedHost = UrlSanitizer.extractHost(url) ?: url
                    callbacks.onTrackerBlocked(blockedHost)
                    return emptyBlockedResponse()
                }
                return null
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val currentUrl = url ?: return
                if (!isTorHealthyProvider() && currentUrl != UrlSanitizer.HOME_URL) {
                    view?.stopLoading()
                    callbacks.onKillSwitchBlocked()
                    return
                }
                val shieldJs = FingerprintShield.buildShieldScript(
                    fingerprintProtection = true,
                    webrtcBlock = true,
                    blockBeacon = true
                )
                if (shieldJs.isNotEmpty() && view != null) {
                    view.evaluateJavascript(shieldJs, null)
                }
                callbacks.onPageStarted(currentUrl)
                if (view != null) {
                    callbacks.onNavigationStateChanged(view.canGoBack(), view.canGoForward())
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                val currentUrl = url ?: return
                val shieldJs = FingerprintShield.buildShieldScript(
                    fingerprintProtection = true,
                    webrtcBlock = true,
                    blockBeacon = true
                )
                if (shieldJs.isNotEmpty() && view != null) {
                    view.evaluateJavascript(shieldJs, null)
                }
                callbacks.onPageFinished(currentUrl, view?.title)
                if (view != null) {
                    callbacks.onNavigationStateChanged(view.canGoBack(), view.canGoForward())
                }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    if (!isTorHealthyProvider()) {
                        callbacks.onKillSwitchBlocked()
                    } else {
                        callbacks.onErrorPage(
                            error?.description?.toString() ?: "Bağlantı kurulamadı",
                            request.url?.toString().orEmpty()
                        )
                    }
                }
            }
        }

        webView.setDownloadListener { url, _, contentDisposition, mimeType, _ ->
            val guessName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            callbacks.onDownloadRequested(url, guessName)
        }

        return webView
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun applyHardenedSettings(webView: WebView, javascriptEnabled: Boolean, isDesktop: Boolean) {
        val ws = webView.settings
        ws.javaScriptEnabled = javascriptEnabled
        ws.javaScriptCanOpenWindowsAutomatically = false
        ws.setSupportMultipleWindows(false)
        ws.domStorageEnabled = false
        @Suppress("DEPRECATION")
        ws.databaseEnabled = false
        ws.cacheMode = WebSettings.LOAD_NO_CACHE
        ws.allowFileAccess = false
        ws.allowContentAccess = false
        @Suppress("DEPRECATION")
        ws.allowFileAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        ws.allowUniversalAccessFromFileURLs = false
        @Suppress("DEPRECATION")
        ws.saveFormData = false
        ws.setGeolocationEnabled(false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ws.safeBrowsingEnabled = false
        }
        ws.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        ws.builtInZoomControls = true
        ws.displayZoomControls = false
        ws.useWideViewPort = true
        ws.loadWithOverviewMode = true
        ws.mediaPlaybackRequiresUserGesture = true
        ws.userAgentString = if (isDesktop) {
            FingerprintShield.GENERIC_DESKTOP_USER_AGENT
        } else {
            FingerprintShield.GENERIC_MOBILE_USER_AGENT
        }

        // Zero cookies permanently
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(false)
        cm.setAcceptThirdPartyCookies(webView, false)
    }

    private fun emptyBlockedResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain",
            "UTF-8",
            204,
            "Blocked by AndFast Shield",
            emptyMap(),
            ByteArrayInputStream(ByteArray(0))
        )
    }
}
