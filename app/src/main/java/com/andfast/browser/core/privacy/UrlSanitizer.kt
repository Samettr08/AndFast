package com.andfast.browser.core.privacy

import com.andfast.browser.core.model.PrivacySettings
import com.andfast.browser.core.model.SearchEngine
import java.net.URI
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

data class SanitizeResult(
    val cleanUrl: String,
    val removedParams: List<String>
)

object UrlSanitizer {

    const val DUCKDUCKGO_ONION_BASE =
        "https://duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion/"
    const val DUCKDUCKGO_CLEARNET_BASE = "https://duckduckgo.com/"
    const val HOME_URL = "about:blank"

    private val TRACKING_PARAM_PREFIXES = listOf("utm_", "ga_", "hsa_", "oly_", "pk_", "mtm_")

    private val TRACKING_PARAMS = setOf(
        "fbclid", "gclid", "gbraid", "wbraid", "dclid", "msclkid", "yclid",
        "mc_cid", "mc_eid", "igshid", "igsh", "_hsenc", "_hsmi", "hsctatracking",
        "mkt_tok", "vero_id", "vero_conv", "rb_clickid", "s_kwcid", "wickedid",
        "twclid", "ttclid", "li_fat_id", "si", "spm", "scm", "ref_src", "ref_url",
        "feature", "epik", "pp", "guccounter", "guce_referrer", "guce_referrer_sig",
        "_openstat", "yclid", "ymclid", "nr_email_referer", "ncid", "srsltid",
        "ved", "ei", "opi", "sca_esv", "sxsrf", "uact", "oq", "gs_lcrp",
        "cvid", "form", "pc", "sc", "sp", "qs", "ghc", "trk", "trkcampaign"
    )

    private val IP_REGEX = Regex("""^\d{1,3}(\.\d{1,3}){3}(:\d+)?(/.*)?$""")
    private val DOMAIN_LIKE_REGEX = Regex("""^[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}(:\d+)?(/.*)?$""")

    fun isOnionUrl(url: String): Boolean {
        val host = extractHost(url)?.lowercase() ?: return false
        return host == "onion" || host.endsWith(".onion")
    }

    fun isLocalHost(url: String): Boolean {
        val host = extractHost(url)?.lowercase() ?: return false
        return host == "localhost" || host == "127.0.0.1" || host == "::1"
    }

    fun extractHost(url: String): String? {
        return runCatching {
            val normalized = if (url.contains("://")) url else "https://$url"
            URI(normalized).host?.lowercase()
        }.getOrNull()
    }

    fun enforceHttpsIfNeeded(url: String, httpsOnly: Boolean): String {
        if (!httpsOnly) return url
        if (url.startsWith("http://", ignoreCase = true)) {
            if (isOnionUrl(url) || isLocalHost(url)) {
                return url
            }
            return "https://" + url.substring(7)
        }
        return url
    }

    fun sanitizeUrl(rawUrl: String): SanitizeResult {
        if (rawUrl.isBlank() || rawUrl == HOME_URL || rawUrl.startsWith("about:") ||
            rawUrl.startsWith("data:") || rawUrl.startsWith("javascript:")
        ) {
            return SanitizeResult(rawUrl, emptyList())
        }

        return runCatching {
            val uri = URI(rawUrl)
            val query = uri.rawQuery ?: return SanitizeResult(rawUrl, emptyList())
            val pairs = query.split("&").filter { it.isNotEmpty() }
            val kept = mutableListOf<String>()
            val removed = mutableListOf<String>()

            for (pair in pairs) {
                val eqIdx = pair.indexOf('=')
                val rawKey = if (eqIdx >= 0) pair.substring(0, eqIdx) else pair
                val decodedKey = URLDecoder.decode(rawKey, StandardCharsets.UTF_8.name()).lowercase()

                val isTracker = decodedKey in TRACKING_PARAMS ||
                    TRACKING_PARAM_PREFIXES.any { decodedKey.startsWith(it) }

                if (isTracker) {
                    removed.add(decodedKey)
                } else {
                    kept.add(pair)
                }
            }

            if (removed.isEmpty()) {
                return SanitizeResult(rawUrl, emptyList())
            }

            val newQuery = if (kept.isEmpty()) null else kept.joinToString("&")
            val rebuilt = URI(
                uri.scheme,
                uri.rawAuthority,
                uri.rawPath,
                newQuery,
                uri.rawFragment
            ).toASCIIString()
            SanitizeResult(rebuilt, removed)
        }.getOrElse {
            SanitizeResult(rawUrl, emptyList())
        }
    }

    fun resolveOmniboxInput(
        rawInput: String,
        settings: PrivacySettings,
        isTorMode: Boolean
    ): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty() || trimmed.equals(HOME_URL, ignoreCase = true)) {
            return HOME_URL
        }

        val candidateUrl = when {
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) -> trimmed

            !trimmed.contains(" ") && trimmed.contains(".onion", ignoreCase = true) -> {
                // DuckDuckGo official onion supports HTTPS; generic onions default to HTTP inside Tor E2EE
                if (trimmed.contains("duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion", ignoreCase = true)) {
                    "https://$trimmed"
                } else {
                    "http://$trimmed"
                }
            }

            !trimmed.contains(" ") && (IP_REGEX.matches(trimmed) || DOMAIN_LIKE_REGEX.matches(trimmed)) -> {
                val scheme = if (trimmed.startsWith("127.0.0.1") || trimmed.startsWith("localhost")) {
                    "http://"
                } else {
                    "https://"
                }
                scheme + trimmed
            }

            else -> buildSearchUrl(trimmed, settings, isTorMode)
        }

        val upgraded = enforceHttpsIfNeeded(candidateUrl, settings.httpsOnly)
        return if (settings.urlSanitizer) sanitizeUrl(upgraded).cleanUrl else upgraded
    }

    fun buildSearchUrl(
        query: String,
        settings: PrivacySettings,
        isTorMode: Boolean
    ): String {
        val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.name())
        return when (settings.searchEngine) {
            SearchEngine.DUCKDUCKGO -> {
                if (isTorMode && settings.preferOnionDuckDuckGo) {
                    "${DUCKDUCKGO_ONION_BASE}?q=$encoded"
                } else {
                    "${DUCKDUCKGO_CLEARNET_BASE}?q=$encoded"
                }
            }
            SearchEngine.STARTPAGE -> "https://www.startpage.com/sp/search?query=$encoded"
            SearchEngine.BRAVE -> "https://search.brave.com/search?q=$encoded"
            SearchEngine.CUSTOM_SEARXNG -> {
                val base = settings.customSearxUrl.trim().trimEnd('/')
                val safeBase = if (base.startsWith("http://") || base.startsWith("https://")) base else "https://$base"
                "$safeBase/search?q=$encoded"
            }
        }
    }
}
