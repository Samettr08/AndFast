package com.andfast.browser.core.model

enum class NetworkMode(val labelTr: String, val shortBadge: String) {
    TOR("Dahili Tor Ağı", "TOR"),
    FAST_DOH("Hızlı Şifreli DoH", "DoH"),
    CUSTOM_PROXY("Özel SOCKS5 / Orbot", "PROXY")
}

enum class DohProvider(
    val label: String,
    val url: String,
    val bootstrapIps: List<String>
) {
    QUAD9(
        label = "Quad9 (Güvenlik & Gizlilik)",
        url = "https://dns.quad9.net/dns-query",
        bootstrapIps = listOf("9.9.9.9", "149.112.112.112")
    ),
    MULLVAD(
        label = "Mullvad DoH (Sıfır Kayıt)",
        url = "https://dns.mullvad.net/dns-query",
        bootstrapIps = listOf("194.242.2.2")
    ),
    CLOUDFLARE(
        label = "Cloudflare 1.1.1.1 (Ultra Hızlı)",
        url = "https://cloudflare-dns.com/dns-query",
        bootstrapIps = listOf("1.1.1.1", "1.0.0.1")
    )
}

enum class SearchEngine(val label: String) {
    DUCKDUCKGO("DuckDuckGo (.onion / HTTPS)"),
    STARTPAGE("Startpage"),
    BRAVE("Brave Search"),
    CUSTOM_SEARXNG("Özel SearXNG")
}

enum class CookiePolicy(val labelTr: String) {
    BLOCK_ALL("Tamamen Engelle (Sıfır Çerez)"),
    SESSION_RAM_ONLY("Yalnızca Oturum (Çıkışta Yok Et)")
}

enum class AppIconAlias(val labelTr: String, val aliasClassName: String) {
    ANDFAST("AndFast (Varsayılan)", "com.andfast.browser.alias.AndFastAlias"),
    NOTES("Notlar (Gizli Simge)", "com.andfast.browser.alias.NotesAlias"),
    CALCULATOR("Hesaplayıcı (Gizli Simge)", "com.andfast.browser.alias.CalcAlias")
}

enum class ThemeMode(val labelTr: String) {
    STEALTH_DARK("Koyu Stealth Neobrutalism"),
    NEOBRUTAL_LIGHT("Resmi Açık Neobrutalism (#FBFBF9)")
}

data class PrivacySettings(
    val networkMode: NetworkMode = NetworkMode.TOR,
    val dohProvider: DohProvider = DohProvider.QUAD9,
    val customProxyHost: String = "127.0.0.1",
    val customProxyPort: Int = 9050,
    val httpsOnly: Boolean = true,
    val adTrackerBlocker: Boolean = true,
    val urlSanitizer: Boolean = true,
    val fingerprintShield: Boolean = true,
    val webrtcBlock: Boolean = true,
    val javascriptEnabled: Boolean = true,
    val cookiePolicy: CookiePolicy = CookiePolicy.BLOCK_ALL,
    val autoWipeOnExit: Boolean = true,
    val autoWipeOnBackground: Boolean = false,
    val flagSecure: Boolean = true,
    val biometricEnabled: Boolean = false,
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val preferOnionDuckDuckGo: Boolean = true,
    val customSearxUrl: String = "https://priv.au",
    val themeMode: ThemeMode = ThemeMode.STEALTH_DARK,
    val appIconAlias: AppIconAlias = AppIconAlias.ANDFAST
)
