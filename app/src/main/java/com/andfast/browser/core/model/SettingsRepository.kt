package com.andfast.browser.core.model

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists ONLY device-security preferences, theme, discreet icon, and salted PIN hash.
 * NEVER stores browsing history, URLs, tabs, cookies, or search queries.
 */
class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("andfast_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): PrivacySettings {
        val themeMode = enumValueOrDefault(
            prefs.getString(KEY_THEME_MODE, null),
            ThemeMode.STEALTH_DARK
        )
        val iconAlias = enumValueOrDefault(
            prefs.getString(KEY_ICON_ALIAS, null),
            AppIconAlias.ANDFAST
        )

        return PrivacySettings(
            flagSecure = prefs.getBoolean(KEY_FLAG_SECURE, true),
            biometricEnabled = prefs.getBoolean(KEY_BIOMETRIC, false),
            autoWipeOnBackground = prefs.getBoolean(KEY_AUTO_WIPE_BG, false),
            themeMode = themeMode,
            appIconAlias = iconAlias
        )
    }

    fun saveSettings(settings: PrivacySettings) {
        prefs.edit()
            .putBoolean(KEY_FLAG_SECURE, settings.flagSecure)
            .putBoolean(KEY_BIOMETRIC, settings.biometricEnabled)
            .putBoolean(KEY_AUTO_WIPE_BG, settings.autoWipeOnBackground)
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
        const val KEY_AUTO_WIPE_BG = "auto_wipe_bg"
        const val KEY_FLAG_SECURE = "flag_secure"
        const val KEY_BIOMETRIC = "biometric"
        const val KEY_THEME_MODE = "theme_mode"
        const val KEY_ICON_ALIAS = "icon_alias"
        const val KEY_PIN_HASH = "pin_hash"
        const val KEY_PIN_SALT = "pin_salt"
    }
}
