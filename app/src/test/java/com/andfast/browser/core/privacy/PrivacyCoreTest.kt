package com.andfast.browser.core.privacy

import com.andfast.browser.core.model.LockedPrivacyPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyCoreTest {

    @Test
    fun `locked privacy policy permanently enforces tor-only and zero-trace defaults`() {
        assertTrue(LockedPrivacyPolicy.TOR_ONLY)
        assertTrue(LockedPrivacyPolicy.DUCKDUCKGO_ONION_ONLY)
        assertTrue(LockedPrivacyPolicy.AD_TRACKER_BLOCKER)
        assertTrue(LockedPrivacyPolicy.FINGERPRINT_SHIELD)
        assertTrue(LockedPrivacyPolicy.WEBRTC_BLOCK)
        assertTrue(LockedPrivacyPolicy.HTTPS_ONLY_CLEARNET)
        assertTrue(LockedPrivacyPolicy.ZERO_COOKIES)
        assertTrue(LockedPrivacyPolicy.ZERO_HISTORY)
    }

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
            UrlSanitizer.enforceHttps("http://example.com/test")
        )
        assertEquals(
            "http://exampletestaddressv3.onion/path",
            UrlSanitizer.enforceHttps("http://exampletestaddressv3.onion/path")
        )
        assertEquals(
            "http://127.0.0.1:8080/status",
            UrlSanitizer.enforceHttps("http://127.0.0.1:8080/status")
        )
    }

    @Test
    fun `resolveOmniboxInput always routes search queries to DuckDuckGo onion`() {
        val onionSearch = UrlSanitizer.resolveOmniboxInput("gizli arama")
        assertTrue(onionSearch.startsWith(UrlSanitizer.DUCKDUCKGO_ONION_BASE))
        assertTrue(onionSearch.contains("q=gizli+arama"))
    }

    @Test
    fun `resolveOmniboxInput resolves bare onion domains with http`() {
        val onionUrl = UrlSanitizer.resolveOmniboxInput("testaddressv3.onion/login")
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
