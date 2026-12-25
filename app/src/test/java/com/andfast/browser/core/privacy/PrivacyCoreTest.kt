package com.andfast.browser.core.privacy

import com.andfast.browser.core.model.PrivacySettings
import com.andfast.browser.core.model.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyCoreTest {

    @Test
    fun `sanitizeUrl strips tracking parameters while preserving functional query params`() {
        val raw = "https://example.com/watch?v=dQw4w9WgXcQ&utm_source=twitter&utm_medium=social&fbclid=12345&si=abc&page=2"
        val res = UrlSanitizer.sanitizeUrl(raw)

        assertEquals("https://example.com/watch?v=dQw4w9WgXcQ&page=2", res.cleanUrl)
        assertEquals(listOf("utm_source", "utm_medium", "fbclid", "si"), res.removedParams)
    }

    @Test
    fun `enforceHttps upgrades clearnet http but preserves onion and localhost`() {
        assertEquals(
            "https://example.com/test",
            UrlSanitizer.enforceHttpsIfNeeded("http://example.com/test", httpsOnly = true)
        )
        assertEquals(
            "http://exampletestaddressv3.onion/path",
            UrlSanitizer.enforceHttpsIfNeeded("http://exampletestaddressv3.onion/path", httpsOnly = true)
        )
        assertEquals(
            "http://127.0.0.1:8080/status",
            UrlSanitizer.enforceHttpsIfNeeded("http://127.0.0.1:8080/status", httpsOnly = true)
        )
    }

    @Test
    fun `resolveOmniboxInput routes searches to DuckDuckGo onion when Tor active`() {
        val settings = PrivacySettings(
            searchEngine = SearchEngine.DUCKDUCKGO,
            preferOnionDuckDuckGo = true
        )
        val torSearch = UrlSanitizer.resolveOmniboxInput("gizli arama", settings, isTorMode = true)
        assertTrue(torSearch.startsWith(UrlSanitizer.DUCKDUCKGO_ONION_BASE))
        assertTrue(torSearch.contains("q=gizli+arama"))

        val dohSearch = UrlSanitizer.resolveOmniboxInput("gizli arama", settings, isTorMode = false)
        assertTrue(dohSearch.startsWith(UrlSanitizer.DUCKDUCKGO_CLEARNET_BASE))
    }

    @Test
    fun `resolveOmniboxInput resolves bare onion domains with http`() {
        val settings = PrivacySettings()
        val onionUrl = UrlSanitizer.resolveOmniboxInput("testaddressv3.onion/login", settings, isTorMode = true)
        assertEquals("http://testaddressv3.onion/login", onionUrl)
    }

    @Test
    fun `blocklist matches exact host subdomains and tracker scripts without blocking clean hosts`() {
        val engine = BlocklistEngine(setOf("doubleclick.net", "google-analytics.com", "hotjar.com"))
        assertTrue(engine.isBlockedHost("doubleclick.net"))
        assertTrue(engine.isBlockedHost("stats.g.doubleclick.net"))
        assertTrue(engine.isBlockedUrl("https://example.org/assets/fbevents.js", "example.org"))
        assertTrue(engine.isBlockedUrl("https://cdn.example-tracker.net/beacon?id=1", "news.com"))

        assertFalse(engine.isBlockedHost("duckduckgo.com"))
        assertFalse(engine.isBlockedUrl("https://duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion/?q=test", null))
    }

    @Test
    fun `fingerprint shield generates idempotent webrtc and canvas protections`() {
        val js = FingerprintShield.buildShieldScript(
            fingerprintProtection = true,
            webrtcBlock = true,
            blockBeacon = true
        )
        assertTrue(js.contains("RTCPeerConnection"))
        assertTrue(js.contains("globalPrivacyControl"))
        assertTrue(js.contains("toDataURL"))
        assertTrue(js.contains("sendBeacon"))
        assertTrue(js.contains("__andfastShieldV1"))
    }
}
