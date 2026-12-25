package com.andfast.browser.core.privacy

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.andfast.browser.core.model.CookiePolicy
import com.andfast.browser.core.model.NetworkMode
import com.andfast.browser.core.model.PrivacySettings
import java.io.ByteArrayInputStream

data class WebViewCallbacks(
    val onPageStarted: (url: String) -> Unit,
    val onPageFinished: (url: String, title: String?) -> Unit,
    val onProgressChanged: (progress: Int) -> Unit,
    val onNavigationStateChanged: (canGoBack: Boolean, canGoForward: Boolean) -> Unit,
    val onTrackerBlocked: (hostOrUrl: String) -> Unit,
    val onUrlCleaned: (removedParams: List<String>) -> Unit,
    val onDownloadRequested: (url: String, filename: String) -> Unit,
    val onErrorPage: (description: String, failingUrl: String) -> Unit
)

object AndFastWebViewFactory {

    @SuppressLint("SetJavaScriptEnabled")
    fun createWebView(
        context: Context,
        settingsProvider: () -> PrivacySettings,
        isTunnelReadyProvider: () -> Boolean,
        blocklistEngine: BlocklistEngine,
        callbacks: WebViewCallbacks
    ): WebView {
        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        applyHardenedSettings(webView, settingsProvider(), isDesktop = false)

        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            val s = settingsProvider()
            val script = FingerprintShield.buildShieldScript(
                fingerprintProtection = s.fingerprintShield,
                webrtcBlock = s.webrtcBlock,
                blockBeacon = s.adTrackerBlocker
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
                callback: android.webkit.GeolocationPermissions.Callback?
            ) {
                // Always deny geolocation silently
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
                val s = settingsProvider()

                if (rawUrl == "about:blank") return false

                // Block non-http(s) external intent schemes (intent://, tel:, mailto:, market:)
                val scheme = uri.scheme?.lowercase()
                if (scheme != "http" && scheme != "https") {
                    return true
                }

                // Fail-closed: refuse network navigation if Tor is selected and not connected yet
                if (s.networkMode == NetworkMode.TOR && !isTunnelReadyProvider()) {
                    return true
                }

                // Upgrade http -> https if HTTPS-Only (never touches .onion or localhost)
                val upgraded = UrlSanitizer.enforceHttpsIfNeeded(rawUrl, s.httpsOnly)
                val cleaned = if (s.urlSanitizer) {
                    val res = UrlSanitizer.sanitizeUrl(upgraded)
                    if (res.removedParams.isNotEmpty()) {
                        callbacks.onUrlCleaned(res.removedParams)
                    }
                    res.cleanUrl
                } else {
                    upgraded
                }

                if (cleaned != rawUrl) {
                    view?.loadUrl(cleaned)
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

                val s = settingsProvider()

                // Fail-closed Tor protection: block subresources/requests if Tor isn't ready
                if (s.networkMode == NetworkMode.TOR && !isTunnelReadyProvider()) {
                    return emptyBlockedResponse()
                }

                // Enforce HTTPS-Only for clearnet subresources too
                if (s.httpsOnly && url.startsWith("http://", ignoreCase = true) &&
                    !UrlSanitizer.isOnionUrl(url) && !UrlSanitizer.isLocalHost(url)
                ) {
                    return emptyBlockedResponse()
                }

                if (s.adTrackerBlocker) {
                    val pageHost = runCatching { req.requestHeaders["Referer"] }
                        .getOrNull()?.let { UrlSanitizer.extractHost(it) }
                    if (blocklistEngine.isBlockedUrl(url, pageHost)) {
                        val blockedHost = UrlSanitizer.extractHost(url) ?: url
                        callbacks.onTrackerBlocked(blockedHost)
                        return emptyBlockedResponse()
                    }
                }
                return null
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                val currentUrl = url ?: return
                val s = settingsProvider()
                val shieldJs = FingerprintShield.buildShieldScript(
                    fingerprintProtection = s.fingerprintShield,
                    webrtcBlock = s.webrtcBlock,
                    blockBeacon = s.adTrackerBlocker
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
                val s = settingsProvider()
                val shieldJs = FingerprintShield.buildShieldScript(
                    fingerprintProtection = s.fingerprintShield,
                    webrtcBlock = s.webrtcBlock,
                    blockBeacon = s.adTrackerBlocker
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
                error: android.webkit.WebResourceError?
            ) {
                if (request?.isForMainFrame == true) {
                    callbacks.onErrorPage(
                        error?.description?.toString() ?: "Bağlantı kurulamadı",
                        request.url?.toString().orEmpty()
                    )
                }
            }
        }

        webView.setDownloadListener { url, _, contentDisposition, mimeType, _ ->
            val guessName = android.webkit.URLUtil.guessFileName(url, contentDisposition, mimeType)
            callbacks.onDownloadRequested(url, guessName)
        }

        return webView
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun applyHardenedSettings(webView: WebView, settings: PrivacySettings, isDesktop: Boolean) {
        val ws = webView.settings
        ws.javaScriptEnabled = settings.javascriptEnabled
        ws.javaScriptCanOpenWindowsAutomatically = false
        ws.setSupportMultipleWindows(false)
        ws.domStorageEnabled = settings.cookiePolicy == CookiePolicy.SESSION_RAM_ONLY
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
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            ws.safeBrowsingEnabled = false // Prevent Google Safe Browsing URL telemetry leaks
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

        val cm = CookieManager.getInstance()
        val acceptCookies = settings.cookiePolicy == CookiePolicy.SESSION_RAM_ONLY
        cm.setAcceptCookie(acceptCookies)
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
