package com.andfast.browser.ui.browser

import android.app.Application
import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.WebView
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.andfast.browser.core.model.PrivacySettings
import com.andfast.browser.core.model.SettingsRepository
import com.andfast.browser.core.network.TorManager
import com.andfast.browser.core.network.TorState
import com.andfast.browser.core.network.WebViewProxyBridge
import com.andfast.browser.core.privacy.AndFastWebViewFactory
import com.andfast.browser.core.privacy.BlocklistEngine
import com.andfast.browser.core.privacy.FingerprintShield
import com.andfast.browser.core.privacy.UrlSanitizer
import com.andfast.browser.core.privacy.WebViewCallbacks
import com.andfast.browser.core.security.SecurityManager
import com.andfast.browser.core.security.ZeroTraceWiper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.net.InetSocketAddress
import java.net.Proxy
import java.util.UUID
import java.util.concurrent.TimeUnit

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String = UrlSanitizer.HOME_URL,
    val title: String = "Yeni Gizli Sekme",
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val blockedCount: Int = 0,
    val blockedHosts: List<String> = emptyList(),
    val cleanedParamsCount: Int = 0,
    val isDesktopMode: Boolean = false,
    val isJavascriptEnabled: Boolean = true,
    val errorMessage: String? = null,
    val queuedUrl: String? = null,
    val webView: WebView? = null
)

data class PendingDownload(
    val url: String,
    val filename: String
)

data class BrowserUiState(
    val settings: PrivacySettings = PrivacySettings(),
    val torState: TorState = TorState.Connecting(0, 1, "Tor çekirdeği hazırlanıyor..."),
    val isTorHealthy: Boolean = false,
    val tabs: List<BrowserTab> = listOf(BrowserTab()),
    val activeTabId: String = "",
    val isLocked: Boolean = false,
    val isPinSet: Boolean = false,
    val showShieldSheet: Boolean = false,
    val showTorController: Boolean = false,
    val showTabsSheet: Boolean = false,
    val showSettings: Boolean = false,
    val showMenuSheet: Boolean = false,
    val showFindInPage: Boolean = false,
    val findQuery: String = "",
    val pendingDownload: PendingDownload? = null,
    val isDownloading: Boolean = false,
    val toastMessage: String? = null,
    val totalBlockedSession: Int = 0,
    val totalUrlsCleanedSession: Int = 0
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext: Context = application.applicationContext
    private val mainExecutor = ContextCompat.getMainExecutor(appContext)
    private val settingsRepo = SettingsRepository(appContext)
    private val blocklistEngine = BlocklistEngine.fromContext(appContext)
    private val torManager = TorManager(appContext)

    private val initialSettings = settingsRepo.loadSettings()
    private val initialTab = BrowserTab()
    private val pinExists = SecurityManager.isPinSet(settingsRepo)

    private val _uiState = MutableStateFlow(
        BrowserUiState(
            settings = initialSettings,
            tabs = listOf(initialTab),
            activeTabId = initialTab.id,
            isLocked = pinExists,
            isPinSet = pinExists
        )
    )
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private var webViewContext: Context = appContext
    @Volatile
    private var activeDownloadCall: Call? = null

    init {
        WebViewProxyBridge.applyFailClosedLock(mainExecutor)
        observeTor()
        torManager.startTor()
    }

    fun attachUiContext(context: Context) {
        webViewContext = context
    }

    private fun observeTor() {
        viewModelScope.launch {
            torManager.state.collect { torState ->
                _uiState.update { it.copy(torState = torState) }
                when (torState) {
                    is TorState.Connected -> {
                        WebViewProxyBridge.applyHttpProxy(torState.httpTunnelPort, mainExecutor) {
                            _uiState.update { it.copy(isTorHealthy = true) }
                            flushQueuedNavigations()
                        }
                    }
                    is TorState.Connecting -> {
                        _uiState.update { it.copy(isTorHealthy = false) }
                        WebViewProxyBridge.applyFailClosedLock(mainExecutor)
                    }
                    is TorState.KillSwitchLocked -> {
                        engageKillSwitchEverywhere()
                    }
                }
            }
        }
        viewModelScope.launch {
            torManager.controllerBanner.collect { msg ->
                if (msg != null) {
                    showToast(msg)
                    torManager.clearBanner()
                }
            }
        }
    }

    private fun engageKillSwitchEverywhere() {
        _uiState.update {
            it.copy(
                isTorHealthy = false,
                pendingDownload = null,
                isDownloading = false
            )
        }
        WebViewProxyBridge.applyFailClosedLock(mainExecutor)
        activeDownloadCall?.cancel()
        activeDownloadCall = null
        _uiState.value.tabs.forEach { tab ->
            tab.webView?.stopLoading()
        }
    }

    private fun flushQueuedNavigations() {
        val current = _uiState.value
        if (!current.isTorHealthy) return
        current.tabs.forEach { tab ->
            val queued = tab.queuedUrl
            if (!queued.isNullOrBlank()) {
                updateTab(tab.id) { it.copy(queuedUrl = null) }
                loadResolvedUrlInTab(tab.id, queued)
            }
        }
    }

    fun navigate(rawInput: String) {
        val state = _uiState.value
        val tab = state.activeTab
        val resolved = UrlSanitizer.resolveOmniboxInput(rawInput)

        if (resolved == UrlSanitizer.HOME_URL) {
            goHome()
            return
        }

        if (!state.isTorHealthy || state.torState !is TorState.Connected) {
            updateTab(tab.id) {
                it.copy(
                    queuedUrl = resolved,
                    url = resolved,
                    title = "Tor Devresi Bekleniyor...",
                    errorMessage = null
                )
            }
            return
        }

        loadResolvedUrlInTab(tab.id, resolved)
    }

    private fun loadResolvedUrlInTab(tabId: String, resolvedUrl: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        val wv = tab.webView ?: createAndAttachWebView(tabId)
        updateTab(tabId) {
            it.copy(
                url = resolvedUrl,
                errorMessage = null,
                queuedUrl = null,
                isLoading = true,
                progress = 10
            )
        }
        wv.loadUrl(resolvedUrl)
    }

    private fun createAndAttachWebView(tabId: String): WebView {
        val wv = AndFastWebViewFactory.createWebView(
            context = webViewContext,
            isJavascriptEnabledProvider = {
                _uiState.value.tabs.firstOrNull { it.id == tabId }?.isJavascriptEnabled ?: true
            },
            isTorHealthyProvider = {
                _uiState.value.isTorHealthy && _uiState.value.torState is TorState.Connected
            },
            blocklistEngine = blocklistEngine,
            callbacks = WebViewCallbacks(
                onPageStarted = { startedUrl ->
                    updateTab(tabId) {
                        it.copy(url = startedUrl, isLoading = true, errorMessage = null)
                    }
                },
                onPageFinished = { finishedUrl, title ->
                    updateTab(tabId) {
                        it.copy(
                            url = if (finishedUrl == UrlSanitizer.HOME_URL) UrlSanitizer.HOME_URL else finishedUrl,
                            title = when {
                                finishedUrl == UrlSanitizer.HOME_URL -> "Yeni Gizli Sekme"
                                !title.isNullOrBlank() -> title
                                else -> UrlSanitizer.extractHost(finishedUrl) ?: "AndFast"
                            },
                            isLoading = false,
                            progress = 100
                        )
                    }
                },
                onProgressChanged = { p ->
                    updateTab(tabId) {
                        it.copy(progress = p, isLoading = p in 1..99)
                    }
                },
                onNavigationStateChanged = { back, forward ->
                    updateTab(tabId) {
                        it.copy(canGoBack = back, canGoForward = forward)
                    }
                },
                onTrackerBlocked = { host ->
                    _uiState.update { s ->
                        s.copy(
                            totalBlockedSession = s.totalBlockedSession + 1,
                            tabs = s.tabs.map { tab ->
                                if (tab.id == tabId) {
                                    val updatedHosts = if (host in tab.blockedHosts || tab.blockedHosts.size >= 40) {
                                        tab.blockedHosts
                                    } else {
                                        tab.blockedHosts + host
                                    }
                                    tab.copy(
                                        blockedCount = tab.blockedCount + 1,
                                        blockedHosts = updatedHosts
                                    )
                                } else tab
                            }
                        )
                    }
                },
                onUrlCleaned = { removed ->
                    _uiState.update { s ->
                        s.copy(
                            totalUrlsCleanedSession = s.totalUrlsCleanedSession + removed.size,
                            tabs = s.tabs.map { tab ->
                                if (tab.id == tabId) {
                                    tab.copy(cleanedParamsCount = tab.cleanedParamsCount + removed.size)
                                } else tab
                            }
                        )
                    }
                },
                onDownloadRequested = { url, filename ->
                    if (_uiState.value.isTorHealthy) {
                        _uiState.update { it.copy(pendingDownload = PendingDownload(url, filename)) }
                    }
                },
                onErrorPage = { desc, failingUrl ->
                    updateTab(tabId) {
                        it.copy(
                            isLoading = false,
                            progress = 0,
                            errorMessage = "$desc\n($failingUrl)"
                        )
                    }
                },
                onKillSwitchBlocked = {
                    // Ensure WebView stops immediately without leaking clearnet traffic
                    viewModelScope.launch(Dispatchers.Main.immediate) {
                        _uiState.value.tabs.firstOrNull { it.id == tabId }?.webView?.stopLoading()
                    }
                }
            )
        )
        updateTab(tabId) { it.copy(webView = wv) }
        return wv
    }

    fun goBack() {
        val tab = _uiState.value.activeTab
        val wv = tab.webView
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else if (tab.url != UrlSanitizer.HOME_URL) {
            goHome()
        }
    }

    fun goForward() {
        val wv = _uiState.value.activeTab.webView
        if (wv != null && wv.canGoForward()) {
            wv.goForward()
        }
    }

    fun reload() {
        val tab = _uiState.value.activeTab
        if (tab.url == UrlSanitizer.HOME_URL) return
        if (!_uiState.value.isTorHealthy) {
            showToast("Kill-Switch aktif: Tor devresi kuruluyor...")
            return
        }
        updateTab(tab.id) { it.copy(errorMessage = null) }
        tab.webView?.reload() ?: loadResolvedUrlInTab(tab.id, tab.url)
    }

    fun goHome() {
        val tab = _uiState.value.activeTab
        tab.webView?.let { ZeroTraceWiper.wipeWebView(it) }
        updateTab(tab.id) {
            it.copy(
                url = UrlSanitizer.HOME_URL,
                title = "Yeni Gizli Sekme",
                isLoading = false,
                progress = 0,
                canGoBack = false,
                canGoForward = false,
                errorMessage = null,
                queuedUrl = null
            )
        }
    }

    fun newTab(initialUrl: String = UrlSanitizer.HOME_URL) {
        val newTab = BrowserTab()
        _uiState.update { s ->
            s.copy(
                tabs = s.tabs + newTab,
                activeTabId = newTab.id,
                showTabsSheet = false
            )
        }
        if (initialUrl != UrlSanitizer.HOME_URL) {
            navigate(initialUrl)
        }
    }

    fun selectTab(tabId: String) {
        _uiState.update { it.copy(activeTabId = tabId, showTabsSheet = false) }
    }

    fun closeTab(tabId: String) {
        val currentTabs = _uiState.value.tabs
        val closing = currentTabs.firstOrNull { it.id == tabId }
        closing?.webView?.let {
            ZeroTraceWiper.wipeWebView(it)
            it.destroy()
        }

        val remaining = currentTabs.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab()
            _uiState.update {
                it.copy(tabs = listOf(fresh), activeTabId = fresh.id, showTabsSheet = false)
            }
        } else {
            val nextActive = if (_uiState.value.activeTabId == tabId) remaining.last().id else _uiState.value.activeTabId
            _uiState.update { it.copy(tabs = remaining, activeTabId = nextActive) }
        }
    }

    fun panicWipe(rotateTorCircuit: Boolean = true) {
        activeDownloadCall?.cancel()
        activeDownloadCall = null

        val oldWebViews = _uiState.value.tabs.mapNotNull { it.webView }
        ZeroTraceWiper.wipeAllTraces(appContext, oldWebViews)
        oldWebViews.forEach { runCatching { it.destroy() } }

        val freshTab = BrowserTab()
        _uiState.update {
            it.copy(
                tabs = listOf(freshTab),
                activeTabId = freshTab.id,
                showTabsSheet = false,
                showShieldSheet = false,
                showTorController = false,
                showMenuSheet = false,
                showFindInPage = false,
                findQuery = "",
                pendingDownload = null,
                isDownloading = false,
                totalBlockedSession = 0,
                totalUrlsCleanedSession = 0
            )
        }

        if (rotateTorCircuit) {
            torManager.requestNewIdentity()
        }
        showToast("PANİK İMHA: Tüm izler ve sekmeler yok edildi")
    }

    fun requestNewTorIdentity() {
        torManager.requestNewIdentity()
    }

    fun reconnectTor() {
        torManager.triggerReconnectNow("Tor devresi yeniden kuruluyor...")
    }

    fun toggleTabJavascript() {
        val tab = _uiState.value.activeTab
        val nextJs = !tab.isJavascriptEnabled
        updateTab(tab.id) { it.copy(isJavascriptEnabled = nextJs) }
        tab.webView?.let { wv ->
            AndFastWebViewFactory.applyHardenedSettings(wv, nextJs, tab.isDesktopMode)
            if (tab.url != UrlSanitizer.HOME_URL) {
                wv.reload()
            }
        }
        showToast(if (nextJs) "Bu sekme için JavaScript açıldı" else "Bu sekme için JavaScript kapatıldı")
    }

    fun toggleDesktopMode() {
        val tab = _uiState.value.activeTab
        val nextDesktop = !tab.isDesktopMode
        updateTab(tab.id) { it.copy(isDesktopMode = nextDesktop) }
        tab.webView?.let { wv ->
            AndFastWebViewFactory.applyHardenedSettings(wv, tab.isJavascriptEnabled, nextDesktop)
            if (tab.url != UrlSanitizer.HOME_URL) {
                wv.reload()
            }
        }
        showToast(if (nextDesktop) "Masaüstü görünümü açık" else "Mobil görünüm açık")
    }

    fun updateSettings(newSettings: PrivacySettings) {
        val old = _uiState.value.settings
        settingsRepo.saveSettings(newSettings)
        _uiState.update { it.copy(settings = newSettings) }

        if (old.appIconAlias != newSettings.appIconAlias) {
            SecurityManager.switchAppIcon(appContext, newSettings.appIconAlias)
            showToast("Başlatıcı simgesi güncellendi: ${newSettings.appIconAlias.labelTr}")
        }
    }

    fun getCleanShareUrl(): String {
        val raw = _uiState.value.activeTab.url
        if (raw == UrlSanitizer.HOME_URL) return ""
        return UrlSanitizer.sanitizeUrl(raw).cleanUrl
    }

    fun updateFindQuery(query: String) {
        _uiState.update { it.copy(findQuery = query) }
        val wv = _uiState.value.activeTab.webView ?: return
        if (query.isEmpty()) wv.clearMatches() else wv.findAllAsync(query)
    }

    fun findNext(forward: Boolean) {
        _uiState.value.activeTab.webView?.findNext(forward)
    }

    fun toggleFindInPage(show: Boolean) {
        if (!show) _uiState.value.activeTab.webView?.clearMatches()
        _uiState.update {
            it.copy(
                showFindInPage = show,
                findQuery = if (show) it.findQuery else "",
                showMenuSheet = false
            )
        }
    }

    fun setShieldSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showShieldSheet = visible) }
    }

    fun setTorControllerVisible(visible: Boolean) {
        _uiState.update { it.copy(showTorController = visible) }
    }

    fun setTabsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showTabsSheet = visible) }
    }

    fun setSettingsVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettings = visible, showMenuSheet = false) }
    }

    fun setMenuSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showMenuSheet = visible) }
    }

    fun dismissPendingDownload() {
        _uiState.update { it.copy(pendingDownload = null) }
    }

    fun downloadPendingSafelyViaTor() {
        val dl = _uiState.value.pendingDownload ?: return
        _uiState.update { it.copy(pendingDownload = null, isDownloading = true) }

        val tState = _uiState.value.torState
        if (tState !is TorState.Connected || !_uiState.value.isTorHealthy) {
            _uiState.update { it.copy(isDownloading = false) }
            showToast("Kill-Switch aktif: Tor bağlantısı olmadan indirme yapılamaz")
            return
        }

        viewModelScope.launch(Dispatchers.IO) {
            val proxy = Proxy(Proxy.Type.HTTP, InetSocketAddress("127.0.0.1", tState.httpTunnelPort))
            val result = runCatching {
                val client = OkHttpClient.Builder()
                    .proxy(proxy)
                    .connectTimeout(30, TimeUnit.SECONDS)
                    .readTimeout(60, TimeUnit.SECONDS)
                    .build()
                val req = Request.Builder()
                    .url(dl.url)
                    .header("User-Agent", FingerprintShield.GENERIC_MOBILE_USER_AGENT)
                    .build()
                val call = client.newCall(req)
                activeDownloadCall = call
                call.execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = resp.body ?: error("Boş yanıt")
                    saveBytesToDownloads(
                        dl.filename,
                        resp.header("Content-Type") ?: "application/octet-stream",
                        body.byteStream()
                    )
                }
            }
            activeDownloadCall = null
            _uiState.update { it.copy(isDownloading = false) }
            result.onSuccess {
                showToast("Tor tünelinden güvenle indirildi: ${dl.filename}")
            }.onFailure { err ->
                showToast("İndirme durduruldu: ${err.message}")
            }
        }
    }

    private fun saveBytesToDownloads(filename: String, mime: String, input: java.io.InputStream) {
        val safeName = filename.replace(Regex("""[^a-zA-Z0-9._-]"""), "_").ifBlank { "andfast_file" }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, mime)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = appContext.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("Downloads klasörüne yazılamadı")
            resolver.openOutputStream(uri)?.use { out -> input.copyTo(out) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        } else {
            @Suppress("DEPRECATION")
            val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            dir.mkdirs()
            File(dir, safeName).outputStream().use { out -> input.copyTo(out) }
        }
    }

    fun setPinCode(pin: String) {
        SecurityManager.setPin(settingsRepo, pin)
        _uiState.update { it.copy(isPinSet = true) }
        showToast("PIN kilidi etkinleştirildi")
    }

    fun removePinCode() {
        settingsRepo.clearPin()
        val updated = _uiState.value.settings.copy(biometricEnabled = false)
        settingsRepo.saveSettings(updated)
        _uiState.update { it.copy(isPinSet = false, isLocked = false, settings = updated) }
        showToast("PIN kilidi kaldırıldı")
    }

    fun verifyAndUnlockPin(pin: String): Boolean {
        val ok = SecurityManager.verifyPin(settingsRepo, pin)
        if (ok) _uiState.update { it.copy(isLocked = false) }
        return ok
    }

    fun unlockBiometric() {
        _uiState.update { it.copy(isLocked = false) }
    }

    fun lockNow() {
        if (_uiState.value.isPinSet) {
            _uiState.update { it.copy(isLocked = true, showMenuSheet = false, showSettings = false) }
        } else {
            showToast("Önce Ayarlar'dan bir PIN belirleyin")
        }
    }

    fun onAppWentBackground() {
        if (_uiState.value.settings.autoWipeOnBackground) {
            panicWipe(rotateTorCircuit = false)
        }
    }

    fun onAppExit() {
        val wvs = _uiState.value.tabs.mapNotNull { it.webView }
        ZeroTraceWiper.wipeAllTraces(appContext, wvs)
        activeDownloadCall?.cancel()
        torManager.stopTor()
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { s ->
            s.copy(tabs = s.tabs.map { if (it.id == tabId) transform(it) else it })
        }
    }

    override fun onCleared() {
        super.onCleared()
        onAppExit()
    }
}
