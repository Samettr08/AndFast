package com.andfast.browser

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.andfast.browser.core.network.TorState
import com.andfast.browser.core.privacy.UrlSanitizer
import com.andfast.browser.core.security.SecurityManager
import com.andfast.browser.ui.browser.BrowserViewModel
import com.andfast.browser.ui.screens.BrowserScreen
import com.andfast.browser.ui.screens.KillSwitchOverlay
import com.andfast.browser.ui.screens.LockScreen
import com.andfast.browser.ui.screens.SettingsScreen
import com.andfast.browser.ui.screens.ShieldSheet
import com.andfast.browser.ui.screens.TabsSheet
import com.andfast.browser.ui.screens.TorConnectingScreen
import com.andfast.browser.ui.screens.TorControllerSheet
import com.andfast.browser.ui.theme.AndFastTheme

class MainActivity : FragmentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    private val processObserver = object : DefaultLifecycleObserver {
        override fun onStop(owner: LifecycleOwner) {
            viewModel.onAppWentBackground()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.attachUiContext(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(processObserver)

        handleExternalIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsState()

            LaunchedEffect(state.settings.flagSecure) {
                SecurityManager.applyScreenSecurity(this@MainActivity, state.settings.flagSecure)
            }

            AndFastTheme(themeMode = state.settings.themeMode) {
                when {
                    // 1. Optional PIN / Biometric Gate
                    state.isLocked -> {
                        LockScreen(
                            biometricEnabled = state.settings.biometricEnabled,
                            onVerifyPin = { viewModel.verifyAndUnlockPin(it) },
                            onRequestBiometric = {
                                SecurityManager.promptBiometric(
                                    activity = this@MainActivity,
                                    onSuccess = { viewModel.unlockBiometric() },
                                    onError = { viewModel.showToast("Biyometrik iptal edildi") }
                                )
                            },
                            onEmergencyWipe = {
                                viewModel.panicWipe()
                                finishAndRemoveTask()
                            }
                        )
                    }

                    // 2. Device Security & Theme Settings
                    state.showSettings -> {
                        BackHandler { viewModel.setSettingsVisible(false) }
                        SettingsScreen(
                            settings = state.settings,
                            isPinSet = state.isPinSet,
                            onUpdateSettings = { viewModel.updateSettings(it) },
                            onSetPin = { viewModel.setPinCode(it) },
                            onRemovePin = { viewModel.removePinCode() },
                            onPanicWipe = { viewModel.panicWipe() },
                            onClose = { viewModel.setSettingsVisible(false) }
                        )
                    }

                    // 3. Kill-Switch Curtain (whenever Tor drops or network disconnects)
                    state.torState is TorState.KillSwitchLocked -> {
                        KillSwitchOverlay(
                            lockedState = state.torState as TorState.KillSwitchLocked,
                            onReconnectTor = { viewModel.reconnectTor() },
                            onPanicWipe = { viewModel.panicWipe() }
                        )
                    }

                    // 4. Animated Tor Launch Gate (until 100% Connected)
                    state.torState is TorState.Connecting || !state.isTorHealthy -> {
                        val connecting = (state.torState as? TorState.Connecting)
                            ?: TorState.Connecting(99, 3, "Tor tüneli doğrulanıyor...")
                        TorConnectingScreen(connecting = connecting)
                    }

                    // 5. Connected Tor-Only Browser
                    else -> {
                        BackHandler {
                            when {
                                state.showMenuSheet -> viewModel.setMenuSheetVisible(false)
                                state.showTorController -> viewModel.setTorControllerVisible(false)
                                state.showShieldSheet -> viewModel.setShieldSheetVisible(false)
                                state.showTabsSheet -> viewModel.setTabsSheetVisible(false)
                                state.showFindInPage -> viewModel.toggleFindInPage(false)
                                state.activeTab.canGoBack -> viewModel.goBack()
                                state.activeTab.url != UrlSanitizer.HOME_URL -> viewModel.goHome()
                                else -> finish()
                            }
                        }

                        BrowserScreen(
                            state = state,
                            onNavigate = { viewModel.navigate(it) },
                            onGoBack = { viewModel.goBack() },
                            onGoForward = { viewModel.goForward() },
                            onReload = { viewModel.reload() },
                            onGoHome = { viewModel.goHome() },
                            onOpenShield = { viewModel.setShieldSheetVisible(true) },
                            onOpenTorController = { viewModel.setTorControllerVisible(true) },
                            onOpenTabs = { viewModel.setTabsSheetVisible(true) },
                            onOpenSettings = { viewModel.setSettingsVisible(true) },
                            onOpenMenu = { viewModel.setMenuSheetVisible(true) },
                            onDismissMenu = { viewModel.setMenuSheetVisible(false) },
                            onPanicWipe = { viewModel.panicWipe() },
                            onNewTorIdentity = { viewModel.requestNewTorIdentity() },
                            onToggleDesktopMode = { viewModel.toggleDesktopMode() },
                            onToggleFindInPage = { viewModel.toggleFindInPage(it) },
                            onFindQueryChange = { viewModel.updateFindQuery(it) },
                            onFindNext = { viewModel.findNext(it) },
                            onCopyCleanUrl = { copyCleanUrl() },
                            onShareCleanUrl = { shareCleanUrl() },
                            onLockNow = { viewModel.lockNow() },
                            onConfirmSafeDownload = { viewModel.downloadPendingSafelyViaTor() },
                            onDismissDownload = { viewModel.dismissPendingDownload() },
                            onDismissToast = { viewModel.clearToast() }
                        )

                        if (state.showShieldSheet) {
                            ShieldSheet(
                                state = state,
                                onDismiss = { viewModel.setShieldSheetVisible(false) },
                                onToggleJavascript = { viewModel.toggleTabJavascript() },
                                onOpenTorController = { viewModel.setTorControllerVisible(true) },
                                onNewTorIdentity = { viewModel.requestNewTorIdentity() }
                            )
                        }

                        if (state.showTorController) {
                            TorControllerSheet(
                                torState = state.torState,
                                onDismiss = { viewModel.setTorControllerVisible(false) },
                                onNewCircuit = { viewModel.requestNewTorIdentity() },
                                onForceReconnect = {
                                    viewModel.setTorControllerVisible(false)
                                    viewModel.reconnectTor()
                                }
                            )
                        }

                        if (state.showTabsSheet) {
                            TabsSheet(
                                state = state,
                                onDismiss = { viewModel.setTabsSheetVisible(false) },
                                onSelectTab = { viewModel.selectTab(it) },
                                onCloseTab = { viewModel.closeTab(it) },
                                onNewTab = { viewModel.newTab() },
                                onPanicWipe = { viewModel.panicWipe() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleExternalIntent(intent)
    }

    private fun handleExternalIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val url = intent.dataString
            if (!url.isNullOrBlank()) {
                viewModel.newTab(url)
            }
        }
    }

    private fun copyCleanUrl() {
        val clean = viewModel.getCleanShareUrl()
        if (clean.isEmpty()) {
            viewModel.showToast("Kopyalanacak aktif URL yok")
            return
        }
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("AndFast Clean URL", clean))
        viewModel.showToast("Takip kodsuz URL panoya kopyalandı")
    }

    private fun shareCleanUrl() {
        val clean = viewModel.getCleanShareUrl()
        if (clean.isEmpty()) {
            viewModel.showToast("Paylaşılacak aktif URL yok")
            return
        }
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, clean)
        }
        startActivity(Intent.createChooser(sendIntent, "Temiz URL Paylaş"))
    }

    override fun onDestroy() {
        ProcessLifecycleOwner.get().lifecycle.removeObserver(processObserver)
        if (isFinishing) {
            viewModel.onAppExit()
        }
        super.onDestroy()
    }
}
