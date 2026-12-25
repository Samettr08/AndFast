package com.andfast.browser.core.model

import android.content.Context
import android.content.SharedPreferences

/**
 * Stores ONLY user preferences and hashed PIN metadata.
 * NEVER persists browsing history, URLs, tabs, cookies, or search queries.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("andfast_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): PrivacySettings {
        val networkMode = enumValueOrDefault(
            prefs.getString(KEY_NETWORK_MODE, null),
            NetworkMode.TOR
        )
        val dohProvider = enumValueOrDefault(
            prefs.getString(KEY_DOH_PROVIDER, null),
            DohProvider.QUAD9
        )
        val searchEngine = enumValueOrDefault(
            prefs.getString(KEY_SEARCH_ENGINE, null),
            SearchEngine.DUCKDUCKGO
        )
        val cookiePolicy = enumValueOrDefault(
            prefs.getString(KEY_COOKIE_POLICY, null),
            CookiePolicy.BLOCK_ALL
        )
        val themeMode = enumValueOrDefault(
            prefs.getString(KEY_THEME_MODE, null),
            ThemeMode.STEALTH_DARK
        )
        val iconAlias = enumValueOrDefault(
            prefs.getString(KEY_ICON_ALIAS, null),
            AppIconAlias.ANDFAST
        )

        return PrivacySettings(
            networkMode = networkMode,
            dohProvider = dohProvider,
            customProxyHost = prefs.getString(KEY_CUSTOM_PROXY_HOST, "127.0.0.1") ?: "127.0.0.1",
            customProxyPort = prefs.getInt(KEY_CUSTOM_PROXY_PORT, 9050).coerceIn(1, 65535),
            httpsOnly = prefs.getBoolean(KEY_HTTPS_ONLY, true),
            adTrackerBlocker = prefs.getBoolean(KEY_AD_TRACKER_BLOCKER, true),
            urlSanitizer = prefs.getBoolean(KEY_URL_SANITIZER, true),
            fingerprintShield = prefs.getBoolean(KEY_FINGERPRINT_SHIELD, true),
            webrtcBlock = prefs.getBoolean(KEY_WEBRTC_BLOCK, true),
            javascriptEnabled = prefs.getBoolean(KEY_JS_ENABLED, true),
            cookiePolicy = cookiePolicy,
            autoWipeOnExit = prefs.getBoolean(KEY_AUTO_WIPE_EXIT, true),
            autoWipeOnBackground = prefs.getBoolean(KEY_AUTO_WIPE_BG, false),
            flagSecure = prefs.getBoolean(KEY_FLAG_SECURE, true),
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC, false),
            searchEngine = searchEngine,
            preferOnionDuckDuckGo = prefs.getBoolean(KEY_PREFER_ONION_DDG, true),
            customSearxUrl = prefs.getString(KEY_SEARX_URL, "https://priv.au") ?: "https://priv.au",
            themeMode = themeMode,
            appIconAlias = iconAlias
        )
    }

    fun saveSettings(settings: PrivacySettings) {
        prefs.edit()
            .putString(KEY_NETWORK_MODE, settings.networkMode.name)
            .putString(KEY_DOH_PROVIDER, settings.dohProvider.name)
            .putString(KEY_CUSTOM_PROXY_HOST, settings.customProxyHost)
            .putInt(KEY_CUSTOM_PROXY_PORT, settings.customProxyPort)
            .putBoolean(KEY_HTTPS_ONLY, settings.httpsOnly)
            .putBoolean(KEY_AD_TRACKER_BLOCKER, settings.adTrackerBlocker)
            .putBoolean(KEY_URL_SANITIZER, settings.urlSanitizer)
            .putBoolean(KEY_FINGERPRINT_SHIELD, settings.fingerprintShield)
            .putBoolean(KEY_WEBRTC_BLOCK, settings.webrtcBlock)
            .putBoolean(KEY_JS_ENABLED, settings.javascriptEnabled)
            .putString(KEY_COOKIE_POLICY, settings.cookiePolicy.name)
            .putBoolean(KEY_AUTO_WIPE_EXIT, settings.autoWipeOnExit)
            .putBoolean(KEY_AUTO_WIPE_BG, settings.autoWipeOnBackground)
            .putBoolean(KEY_FLAG_SECURE, settings.flagSecure)
            .putBoolean(KEY_BIOMETRIC, settings.biometricEnabled)
            .putString(KEY_SEARCH_ENGINE, settings.searchEngine.name)
            .putBoolean(KEY_PREFER_ONION_DDG, settings.preferOnionDuckDuckGo)
            .putString(KEY_SEARX_URL, settings.customSearxUrl)
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putString(KEY_ICON_ALIAS, settings.appIconAlias.name)
            .apply()
    }

    fun getPinHash(): String? = prefs.getString(KEY_PIN_HASH, null)

    fun getPinSalt(): String? = prefs.getString(KEY_PIN_SALT, null)

    fun savePin(hashBase64: String, saltBase64: String) {
        prefs.edit()
            .putString(KEY_PIN_HASH, hashBase64)
            .putString(KEY_PIN_SALT, saltBase64)
            .apply()
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_SALT)
            .putBoolean(KEY_BIOMETRIC, false)
            .apply()
    }

    private inline fun <reified T : Enum<T>> enumValueOrDefault(name: String?, default: T): T {
        if (name == null) return default
        return runCatching { enumValueOf<T>(name) }.getOrDefault(default)
    }

    private companion object {
        const val KEY_NETWORK_MODE = "network_mode"
        const val KEY_DOH_PROVIDER = "doh_provider"
        const val KEY_CUSTOM_PROXY_HOST = "custom_proxy_host"
        const val KEY_CUSTOM_PROXY_PORT = "custom_proxy_port"
        const val KEY_HTTPS_ONLY = "https_only"
        const val KEY_AD_TRACKER_BLOCKER = "ad_tracker_blocker"
        const val KEY_URL_SANITIZER = "url_sanitizer"
        const val KEY_FINGERPRINT_SHIELD = "fingerprint_shield"
        const val KEY_WEBRTC_BLOCK = "webrtc_block"
        const val KEY_JS_ENABLED = "js_enabled"
        const val KEY_COOKIE_POLICY = "cookie_policy"
        const val KEY_AUTO_WIPE_EXIT = "auto_wipe_exit"
        const val KEY_AUTO_WIPE_BG = "auto_wipe_bg"
        const val KEY_FLAG_SECURE = "flag_secure"
        const val KEY_BIOMETRIC = "biometric"
        const val KEY_SEARCH_ENGINE = "search_engine"
        const val KEY_PREFER_ONION_DDG = "prefer_onion_ddg"
        const val KEY_SEARX_URL = "searx_url"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_ICON_ALIAS = "icon_alias"
        const val KEY_PIN_HASH = "pin_hash"
        const val KEY_PIN_SALT = "pin_salt"
    }
}
