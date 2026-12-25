package com.andfast.browser.core.privacy

import android.content.Context
import java.io.InputStream
import java.net.URI

/**
 * Offline O(labels) tracker, ad, telemetry, cryptominer, and fingerprinting blocker.
 * Bundled locally in assets/blocklist.txt so it never leaks requests for remote filter updates.
 */
class BlocklistEngine(
    private val blockedDomains: Set<String>
) {

    fun isBlockedHost(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val normalized = host.trim().lowercase().trimEnd('.')
        if (normalized in blockedDomains) return true

        var dotIndex = normalized.indexOf('.')
        while (dotIndex != -1 && dotIndex + 1 < normalized.length) {
            val parent = normalized.substring(dotIndex + 1)
            if (parent in blockedDomains) return true
            dotIndex = normalized.indexOf('.', dotIndex + 1)
        }
        return false
    }

    fun isBlockedUrl(url: String, pageHost: String? = null): Boolean {
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        val host = uri.host?.lowercase()
        if (isBlockedHost(host)) return true

        val pathAndQuery = ((uri.rawPath ?: "") + "?" + (uri.rawQuery ?: "")).lowercase()
        val isThirdParty = pageHost != null && host != null &&
            host != pageHost.lowercase() && !host.endsWith(".${pageHost.lowercase()}")

        if (TRACKER_PATH_SIGNATURES.any { pathAndQuery.contains(it) }) {
            return true
        }
        if (isThirdParty && THIRD_PARTY_TRACKER_PATTERNS.any { pathAndQuery.contains(it) }) {
            return true
        }
        return false
    }

    companion object {
        private val TRACKER_PATH_SIGNATURES = listOf(
            "/fbevents.js",
            "/gtag/js",
            "/gtm.js",
            "/analytics.js",
            "/pagead/",
            "/pixel.gif",
            "/pixel.png",
            "/prebid",
            "doubleclick.net",
            "googlesyndication.com",
            "google-analytics.com/collect",
            "google-analytics.com/g/collect",
            "/fingerprintjs",
            "/fp.min.js"
        )

        private val THIRD_PARTY_TRACKER_PATTERNS = listOf(
            "/beacon",
            "/telemetry",
            "/track?",
            "/tracking",
            "/adserver",
            "/adview",
            "adsense"
        )

        fun fromStream(stream: InputStream): BlocklistEngine {
            val set = HashSet<String>(1024)
            stream.bufferedReader().useLines { lines ->
                lines.forEach { raw ->
                    val line = raw.trim().lowercase()
                    if (line.isNotEmpty() && !line.startsWith("#")) {
                        set.add(line)
                    }
                }
            }
            return BlocklistEngine(set)
        }

        fun fromContext(context: Context): BlocklistEngine {
            return runCatching {
                context.assets.open("blocklist.txt").use { fromStream(it) }
            }.getOrElse {
                BlocklistEngine(FALLBACK_DOMAINS)
            }
        }

        private val FALLBACK_DOMAINS = setOf(
            "doubleclick.net",
            "googlesyndication.com",
            "google-analytics.com",
            "googletagmanager.com",
            "facebook.net",
            "connect.facebook.net",
            "analytics.tiktok.com",
            "hotjar.com",
            "mixpanel.com",
            "amplitude.com",
            "scorecardresearch.com",
            "taboola.com",
            "outbrain.com",
            "criteo.com"
        )
    }
}
