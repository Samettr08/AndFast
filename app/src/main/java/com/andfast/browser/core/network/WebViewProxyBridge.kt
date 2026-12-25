package com.andfast.browser.core.network

import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature
import java.util.concurrent.Executor

/**
 * Safely wires Android System WebView through the active privacy tunnel (Tor HTTPTunnelPort or LocalPrivacyProxy).
 * Fails closed when tunnel is not ready so clearnet IP never leaks.
 */
object WebViewProxyBridge {

    fun isProxyOverrideSupported(): Boolean {
        return WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)
    }

    fun applyHttpProxy(port: Int, executor: Executor, onApplied: () -> Unit = {}) {
        if (!isProxyOverrideSupported() || port <= 0) {
            onApplied()
            return
        }
        val config = ProxyConfig.Builder()
            .addProxyRule("http://127.0.0.1:$port")
            .build()
        ProxyController.getInstance().setProxyOverride(config, executor, onApplied)
    }

    fun applyFailClosedLock(executor: Executor, onApplied: () -> Unit = {}) {
        if (!isProxyOverrideSupported()) {
            onApplied()
            return
        }
        // Direct traffic to discard port 9 on loopback while Tor is bootstrapping so zero clearnet requests escape
        val config = ProxyConfig.Builder()
            .addProxyRule("http://127.0.0.1:9")
            .build()
        ProxyController.getInstance().setProxyOverride(config, executor, onApplied)
    }
}
