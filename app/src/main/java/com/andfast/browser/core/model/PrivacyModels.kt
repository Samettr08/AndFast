package com.andfast.browser.core.model

enum class AppIconAlias(val labelTr: String, val aliasClassName: String) {
    ANDFAST("AndFast (Tavşan)", "com.andfast.browser.alias.AndFastAlias"),
    NOTES("Notlar (Gizli Simge)", "com.andfast.browser.alias.NotesAlias"),
    CALCULATOR("Hesaplayıcı (Gizli Simge)", "com.andfast.browser.alias.CalcAlias")
}

enum class ThemeMode(val labelTr: String) {
    STEALTH_DARK("Koyu Stealth Neobrutalism"),
    NEOBRUTAL_LIGHT("Resmi Açık Neobrutalism (#FBFBF9)")
}

/**
 * Permanently locked privacy policy for AndFast v2.
 * All network routing, search, tracker blocking, fingerprint protection,
 * WebRTC blocking, HTTPS-Only, and zero-cookie rules are non-disableable.
 */
object LockedPrivacyPolicy {
    const val TOR_ONLY = true
    const val DUCKDUCKGO_ONION_ONLY = true
    const val AD_TRACKER_BLOCKER = true
    const val URL_SANITIZER = true
    const val FINGERPRINT_SHIELD = true
    const val WEBRTC_BLOCK = true
    const val HTTPS_ONLY_CLEARNET = true
    const val ZERO_COOKIES = true
    const val ZERO_HISTORY = true
    const val AUTO_WIPE_ON_EXIT = true
}

/**
 * User-configurable device & presentation settings only.
 * Core anonymity and Tor-only policies cannot be turned off.
 */
data class PrivacySettings(
    val flagSecure: Boolean = true,
    val biometricEnabled: Boolean = false,
    val autoWipeOnBackground: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.STEALTH_DARK,
    val appIconAlias: AppIconAlias = AppIconAlias.ANDFAST
)
