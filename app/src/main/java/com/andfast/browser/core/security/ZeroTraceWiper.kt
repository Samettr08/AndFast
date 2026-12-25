package com.andfast.browser.core.security

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewDatabase
import java.io.File

/**
 * Eradicates every trace of browsing activity: cookies, DOM storage, WebView cache,
 * form/auth databases, HTTP cache directories, and active WebView history/RAM state.
 */
object ZeroTraceWiper {

    fun wipeWebView(webView: WebView) {
        runCatching {
            webView.stopLoading()
            webView.clearHistory()
            webView.clearCache(true)
            webView.clearFormData()
            webView.clearSslPreferences()
            webView.loadUrl("about:blank")
        }
    }

    fun wipeAllTraces(context: Context, openWebViews: List<WebView> = emptyList()) {
        val appCtx = context.applicationContext

        openWebViews.forEach { wipeWebView(it) }

        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.removeSessionCookies(null)
            cm.flush()
        }

        runCatching {
            WebStorage.getInstance().deleteAllData()
        }

        runCatching {
            val db = WebViewDatabase.getInstance(appCtx)
            db.clearHttpAuthUsernamePassword()
            @Suppress("DEPRECATION")
            db.clearFormData()
            @Suppress("DEPRECATION")
            db.clearUsernamePassword()
        }

        // Purge WebView disk folders except Tor directory
        runCatching {
            appCtx.cacheDir?.listFiles()?.forEach { child ->
                if (!child.name.contains("TorService", ignoreCase = true)) {
                    child.deleteRecursively()
                }
            }
        }

        runCatching {
            val webViewDir = File(appCtx.dataDir, "app_webview")
            if (webViewDir.exists()) {
                webViewDir.listFiles()?.forEach { child ->
                    val name = child.name.lowercase()
                    if (name.contains("cache") ||
                        name.contains("cookie") ||
                        name.contains("storage") ||
                        name.contains("service") ||
                        name.contains("indexeddb") ||
                        name.contains("history")
                    ) {
                        child.deleteRecursively()
                    }
                }
            }
        }
    }
}
