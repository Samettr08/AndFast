package com.andfast.browser.ui.screens

import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.andfast.browser.core.model.NetworkMode
import com.andfast.browser.core.network.TorState
import com.andfast.browser.core.privacy.UrlSanitizer
import com.andfast.browser.ui.browser.BrowserTab
import com.andfast.browser.ui.browser.BrowserUiState
import com.andfast.browser.ui.components.NeoBadge
import com.andfast.browser.ui.components.NeoButton
import com.andfast.browser.ui.components.NeoCard
import com.andfast.browser.ui.theme.NeoTheme

@Composable
fun BrowserScreen(
    state: BrowserUiState,
    onNavigate: (String) -> Unit,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onReload: () -> Unit,
    onGoHome: () -> Unit,
    onOpenShield: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onPanicWipe: () -> Unit,
    onSwitchNetworkMode: (NetworkMode) -> Unit,
    onNewTorIdentity: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onToggleFindInPage: (Boolean) -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onCopyCleanUrl: () -> Unit,
    onShareCleanUrl: () -> Unit,
    onLockNow: () -> Unit,
    onConfirmSafeDownload: () -> Unit,
    onDismissDownload: () -> Unit,
    onDismissToast: () -> Unit
) {
    val colors = NeoTheme.colors
    val activeTab = state.activeTab
    val focusManager = LocalFocusManager.current

    var omniboxText by remember(activeTab.id, activeTab.url) {
        mutableStateOf(if (activeTab.url == UrlSanitizer.HOME_URL) "" else activeTab.url)
    }
    var omniboxFocused by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // 1. TOP BRAVE-STYLE NEOBRUTALIST TOOLBAR
        TopBrowserBar(
            omniboxText = omniboxText,
            onOmniboxTextChange = { omniboxText = it },
            omniboxFocused = omniboxFocused,
            onFocusChange = { focused ->
                omniboxFocused = focused
                if (!focused && activeTab.url != UrlSanitizer.HOME_URL) {
                    omniboxText = activeTab.url
                }
            },
            onSubmit = {
                focusManager.clearFocus()
                onNavigate(omniboxText)
            },
            activeTab = activeTab,
            state = state,
            onOpenShield = onOpenShield,
            onOpenNetworkSelector = onOpenShield,
            onPanicWipe = onPanicWipe,
            onOpenMenu = onOpenMenu
        )

        // Progress bar
        if (activeTab.isLoading && activeTab.progress in 1..99) {
            LinearProgressIndicator(
                progress = { activeTab.progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = colors.primary,
                trackColor = colors.elevated
            )
        }

        // Find-in-Page Bar
        if (state.showFindInPage) {
            FindInPageBar(
                query = state.findQuery,
                onQueryChange = onFindQueryChange,
                onPrev = { onFindNext(false) },
                onNext = { onFindNext(true) },
                onClose = { onToggleFindInPage(false) }
            )
        }

        // Toast Banner
        if (!state.toastMessage.isNullOrBlank()) {
            LaunchedEffect(state.toastMessage) {
                kotlinx.coroutines.delay(3200)
                onDismissToast()
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.primary)
                    .border(1.5.dp, colors.border)
                    .clickable { onDismissToast() }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = state.toastMessage,
                    style = NeoTheme.type.monoBold,
                    color = colors.onPrimary
                )
            }
        }

        // 2. MAIN CONTENT AREA (Home Dashboard OR Fail-Closed Tor Gate OR WebView)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val waitingForTor = state.settings.networkMode == NetworkMode.TOR &&
                !state.isTunnelReady &&
                activeTab.url != UrlSanitizer.HOME_URL

            when {
                activeTab.url == UrlSanitizer.HOME_URL -> {
                    NewTabDashboard(
                        state = state,
                        onNavigate = onNavigate,
                        onSwitchNetworkMode = onSwitchNetworkMode,
                        onNewTorIdentity = onNewTorIdentity,
                        onOpenSettings = onOpenSettings
                    )
                }

                waitingForTor -> {
                    TorBootstrappingGate(
                        torState = state.torState,
                        queuedUrl = activeTab.queuedUrl ?: activeTab.url,
                        onSwitchToFastDoh = { onSwitchNetworkMode(NetworkMode.FAST_DOH) },
                        onCancelToHome = onGoHome
                    )
                }

                else -> {
                    val wv = activeTab.webView
                    if (wv != null) {
                        key(activeTab.id) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = {
                                    (wv.parent as? ViewGroup)?.removeView(wv)
                                    wv
                                }
                            )
                        }
                    }

                    if (!activeTab.errorMessage.isNullOrBlank()) {
                        ErrorPageOverlay(
                            message = activeTab.errorMessage,
                            onRetry = onReload,
                            onGoHome = onGoHome
                        )
                    }
                }
            }
        }

        // 3. BOTTOM BRAVE-STYLE QUICK NAVIGATION BAR
        BottomBrowserBar(
            canGoBack = activeTab.canGoBack || activeTab.url != UrlSanitizer.HOME_URL,
            canGoForward = activeTab.canGoForward,
            tabCount = state.tabs.size,
            isTorMode = state.settings.networkMode == NetworkMode.TOR,
            onGoBack = onGoBack,
            onGoForward = onGoForward,
            onGoHome = onGoHome,
            onReloadOrNewCircuit = {
                if (activeTab.url == UrlSanitizer.HOME_URL && state.settings.networkMode == NetworkMode.TOR) {
                    onNewTorIdentity()
                } else {
                    onReload()
                }
            },
            onOpenTabs = onOpenTabs,
            onOpenSettings = onOpenSettings
        )
    }

    // Overflow Menu Modal
    if (state.showMenuSheet) {
        BrowserOverflowDialog(
            state = state,
            onDismiss = onDismissMenu,
            onFindInPage = { onToggleFindInPage(true) },
            onToggleDesktop = {
                onDismissMenu()
                onToggleDesktopMode()
            },
            onCopyCleanUrl = {
                onDismissMenu()
                onCopyCleanUrl()
            },
            onShareCleanUrl = {
                onDismissMenu()
                onShareCleanUrl()
            },
            onNewTorIdentity = {
                onDismissMenu()
                onNewTorIdentity()
            },
            onLockNow = onLockNow,
            onOpenSettings = onOpenSettings
        )
    }

    // Download Guard Modal (Never leaks IP via external DownloadManager)
    state.pendingDownload?.let { dl ->
        AlertDialog(
            onDismissRequest = onDismissDownload,
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            title = {
                Text("Güvenli İndirme Koruması", style = NeoTheme.type.h3)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "AndFast, IP adresinizi korumak için sistem indirme yöneticisini kullanmaz. Dosya aktif şifreli tünel (${state.settings.networkMode.labelTr}) üzerinden indirilsin mi?",
                        style = NeoTheme.type.body
                    )
                    Text(
                        text = dl.filename,
                        style = NeoTheme.type.monoBold,
                        color = colors.primary
                    )
                }
            },
            confirmButton = {
                NeoButton(
                    onClick = onConfirmSafeDownload,
                    backgroundColor = colors.success,
                    contentColor = colors.onSecondary
                ) {
                    Text("Tünelden İndir", style = NeoTheme.type.label)
                }
            },
            dismissButton = {
                NeoButton(
                    onClick = onDismissDownload,
                    backgroundColor = colors.elevated,
                    contentColor = colors.text
                ) {
                    Text("İptal", style = NeoTheme.type.label)
                }
            }
        )
    }
}

@Composable
private fun TopBrowserBar(
    omniboxText: String,
    onOmniboxTextChange: (String) -> Unit,
    omniboxFocused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    activeTab: BrowserTab,
    state: BrowserUiState,
    onOpenShield: () -> Unit,
    onOpenNetworkSelector: () -> Unit,
    onPanicWipe: () -> Unit,
    onOpenMenu: () -> Unit
) {
    val colors = NeoTheme.colors
    val isOnion = UrlSanitizer.isOnionUrl(activeTab.url)
    val isHttps = activeTab.url.startsWith("https://", ignoreCase = true)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .border(width = 2.dp, color = colors.border)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // AndFast Shield Button (Brave-style live counter)
        val shieldBg = if (state.settings.adTrackerBlocker) colors.primary else colors.elevated
        val shieldFg = if (state.settings.adTrackerBlocker) colors.onPrimary else colors.textMuted
        Box(
            modifier = Modifier
                .size(height = 42.dp, width = 46.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(shieldBg)
                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                .clickable(onClick = onOpenShield),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = "AndFast Kalkanı",
                    tint = shieldFg,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = activeTab.blockedCount.toString(),
                    style = NeoTheme.type.monoBold.copy(fontSize = 10.sp),
                    color = shieldFg
                )
            }
        }

        // Omnibox (Address + DuckDuckGo Search)
        Row(
            modifier = Modifier
                .weight(1f)
                .height(42.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.elevated)
                .border(
                    width = 2.dp,
                    color = if (omniboxFocused) colors.primary else colors.border,
                    shape = RoundedCornerShape(4.dp)
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = when {
                    isOnion -> Icons.Default.VisibilityOff
                    isHttps -> Icons.Default.Lock
                    else -> Icons.Default.Search
                },
                contentDescription = null,
                tint = when {
                    isOnion -> colors.primary
                    isHttps -> colors.success
                    else -> colors.textMuted
                },
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (omniboxText.isEmpty()) {
                    Text(
                        text = if (state.settings.networkMode == NetworkMode.TOR) {
                            "Ara (DuckDuckGo .onion) veya URL..."
                        } else {
                            "Gizli arama veya URL girin..."
                        },
                        style = NeoTheme.type.mono,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = omniboxText,
                    onValueChange = onOmniboxTextChange,
                    singleLine = true,
                    textStyle = NeoTheme.type.mono.copy(color = colors.text),
                    cursorBrush = SolidColor(colors.primary),
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Go,
                        keyboardType = KeyboardType.Uri
                    ),
                    keyboardActions = KeyboardActions(onGo = { onSubmit() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { onFocusChange(it.isFocused) }
                )
            }
            if (omniboxText.isNotEmpty() && omniboxFocused) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Temizle",
                    tint = colors.textMuted,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { onOmniboxTextChange("") }
                )
            }
        }

        // Network Pill (TOR % / DoH / PROXY)
        val (pillText, pillBg, pillFg) = when (state.settings.networkMode) {
            NetworkMode.TOR -> when (val ts = state.torState) {
                is TorState.Connected -> Triple("TOR", colors.success, colors.onSecondary)
                is TorState.Bootstrapping -> Triple("${ts.progress}%", colors.primary, colors.onPrimary)
                is TorState.Error -> Triple("ERR", colors.danger, colors.onSecondary)
                TorState.Disconnected -> Triple("TOR", colors.elevated, colors.textMuted)
            }
            NetworkMode.FAST_DOH -> Triple("DoH", colors.secondary, colors.onSecondary)
            NetworkMode.CUSTOM_PROXY -> Triple("PRX", colors.warning, colors.onPrimary)
        }
        NeoBadge(
            text = pillText,
            backgroundColor = pillBg,
            contentColor = pillFg,
            onClick = onOpenNetworkSelector,
            modifier = Modifier.height(42.dp)
        )

        // Panic Button (Instant Zero-Trace Nuke)
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.danger)
                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                .clickable(onClick = onPanicWipe),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.DeleteForever,
                contentDescription = "Panik İmha",
                tint = colors.onSecondary,
                modifier = Modifier.size(20.dp)
            )
        }

        // Menu
        Box(
            modifier = Modifier
                .size(width = 34.dp, height = 42.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.elevated)
                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                .clickable(onClick = onOpenMenu),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Menü",
                tint = colors.text,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun NewTabDashboard(
    state: BrowserUiState,
    onNavigate: (String) -> Unit,
    onSwitchNetworkMode: (NetworkMode) -> Unit,
    onNewTorIdentity: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = NeoTheme.colors
    var searchText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Brand Masthead
        NeoCard(
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(colors.primary, RoundedCornerShape(4.dp))
                                .border(2.dp, colors.border, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Shield,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ANDFAST",
                                style = NeoTheme.type.h2,
                                color = colors.text
                            )
                            Text(
                                text = "ULTRA GİZLİ • SIFIR İZ TARAYICI",
                                style = NeoTheme.type.monoBold,
                                color = colors.primary
                            )
                        }
                    }
                    NeoBadge(
                        text = if (state.settings.flagSecure) "FLAG_SECURE" else "ANONİM",
                        backgroundColor = colors.secondary,
                        contentColor = colors.onSecondary
                    )
                }

                // Inline Search Input right on Home Dashboard
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.elevated)
                        .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchText.isEmpty()) {
                            Text(
                                text = if (state.settings.networkMode == NetworkMode.TOR) {
                                    "DuckDuckGo .onion ile gizlice ara..."
                                } else {
                                    "Gizlice ara veya .onion / URL yaz..."
                                },
                                style = NeoTheme.type.body,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchText,
                            onValueChange = { searchText = it },
                            singleLine = true,
                            textStyle = NeoTheme.type.body.copy(color = colors.text),
                            cursorBrush = SolidColor(colors.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    if (searchText.isNotBlank()) onNavigate(searchText)
                                }
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchText.isNotBlank()) {
                        NeoButton(
                            onClick = { onNavigate(searchText) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            shadowOffset = 2.dp
                        ) {
                            Text("GİT", style = NeoTheme.type.monoBold)
                        }
                    }
                }
            }
        }

        // Live Tunnel & Encryption Card
        NeoCard(
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ŞİFRELİ TÜNEL DURUMU", style = NeoTheme.type.label, color = colors.textMuted)
                    val statusLabel = when (state.settings.networkMode) {
                        NetworkMode.TOR -> when (val ts = state.torState) {
                            is TorState.Connected -> "TOR BAĞLI • 3 KATMAN ŞİFRELİ"
                            is TorState.Bootstrapping -> "BAĞLANIYOR %${ts.progress}"
                            is TorState.Error -> "HATA"
                            TorState.Disconnected -> "KAPALI"
                        }
                        NetworkMode.FAST_DOH -> "DoH AKTİF • ${state.settings.dohProvider.name}"
                        NetworkMode.CUSTOM_PROXY -> "ÖZEL SOCKS5 • ${state.settings.customProxyHost}:${state.settings.customProxyPort}"
                    }
                    NeoBadge(
                        text = statusLabel,
                        backgroundColor = if (state.isTunnelReady) colors.success else colors.primary,
                        contentColor = if (state.isTunnelReady) colors.onSecondary else colors.onPrimary
                    )
                }

                if (state.settings.networkMode == NetworkMode.TOR && state.torState is TorState.Bootstrapping) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { state.torState.progress / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .border(1.5.dp, colors.border, RoundedCornerShape(2.dp)),
                            color = colors.primary,
                            trackColor = colors.elevated
                        )
                        Text(
                            text = state.torState.summary,
                            style = NeoTheme.type.mono,
                            color = colors.textMuted
                        )
                    }
                } else {
                    Text(
                        text = when (state.settings.networkMode) {
                            NetworkMode.TOR ->
                                "Trafik 3 farklı Tor rölesinden katmanlı şifrelenerek geçer. Gerçek IP adresiniz, DNS sorgularınız ve .onion adresleriniz 3. taraflardan tamamen gizlidir."
                            NetworkMode.FAST_DOH ->
                                "Tüm DNS çözümlemeleri şifreli ${state.settings.dohProvider.label} üzerinden yapılır; HTTPS-Only ve İzleyici Kalkanı aktiftir."
                            NetworkMode.CUSTOM_PROXY ->
                                "Trafik uzak DNS çözümlemeli SOCKS5 (${state.settings.customProxyHost}:${state.settings.customProxyPort}) üzerinden tünellenir."
                        },
                        style = NeoTheme.type.body,
                        color = colors.textMuted
                    )
                }

                // Mode Switcher Pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NetworkMode.entries.forEach { mode ->
                        val selected = state.settings.networkMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(if (selected) colors.primary else colors.elevated)
                                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                                .clickable { onSwitchNetworkMode(mode) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = mode.shortBadge,
                                style = NeoTheme.type.monoBold,
                                color = if (selected) colors.onPrimary else colors.text
                            )
                        }
                    }
                }

                if (state.settings.networkMode == NetworkMode.TOR) {
                    NeoButton(
                        onClick = onNewTorIdentity,
                        backgroundColor = colors.secondary,
                        contentColor = colors.onSecondary,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("YENİ TOR KİMLİĞİ & ÇIKIŞ IP'Sİ AL", style = NeoTheme.type.label)
                    }
                }
            }
        }

        // Session Privacy Metrics
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NeoCard(
                modifier = Modifier.weight(1f),
                backgroundColor = colors.surface,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column {
                    Text(
                        text = state.totalBlockedSession.toString(),
                        style = NeoTheme.type.h1,
                        color = colors.primary
                    )
                    Text(
                        text = "Engellenen İzleyici",
                        style = NeoTheme.type.label,
                        color = colors.text
                    )
                }
            }
            NeoCard(
                modifier = Modifier.weight(1f),
                backgroundColor = colors.surface,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column {
                    Text(
                        text = state.totalUrlsCleanedSession.toString(),
                        style = NeoTheme.type.h1,
                        color = colors.success
                    )
                    Text(
                        text = "Temizlenen Takip Kodu",
                        style = NeoTheme.type.label,
                        color = colors.text
                    )
                }
            }
        }

        // Active Protection Badges
        NeoCard(
            backgroundColor = colors.elevated,
            contentPadding = PaddingValues(14.dp),
            onClick = onOpenSettings
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("OTOMATİK AKTİF KORUMALAR", style = NeoTheme.type.label, color = colors.text)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NeoBadge(
                        text = if (state.settings.webrtcBlock) "WebRTC KAPALI" else "WebRTC AÇIK",
                        backgroundColor = if (state.settings.webrtcBlock) colors.success else colors.warning,
                        contentColor = colors.onSecondary
                    )
                    NeoBadge(
                        text = if (state.settings.fingerprintShield) "FP MASKE" else "FP KAPALI",
                        backgroundColor = if (state.settings.fingerprintShield) colors.success else colors.warning,
                        contentColor = colors.onSecondary
                    )
                    NeoBadge(
                        text = if (state.settings.httpsOnly) "HTTPS-ONLY" else "HTTP AÇIK",
                        backgroundColor = if (state.settings.httpsOnly) colors.secondary else colors.warning,
                        contentColor = colors.onSecondary
                    )
                }
                Text(
                    text = "Çerez Politikası: ${state.settings.cookiePolicy.labelTr} • Geçmiş Kaydı: KAPALI",
                    style = NeoTheme.type.mono,
                    color = colors.textMuted
                )
            }
        }

        // Quick Privacy & .onion Bookmarks
        Text("HIZLI GİZLİLİK & .ONION TESTLERİ", style = NeoTheme.type.label, color = colors.textMuted)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickShortcutCard(
                    title = "DuckDuckGo .onion",
                    subtitle = "Tor V3 Arama",
                    accentColor = colors.primary,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate(UrlSanitizer.DUCKDUCKGO_ONION_BASE) }
                )
                QuickShortcutCard(
                    title = "Tor IP Kontrolü",
                    subtitle = "check.torproject.org",
                    accentColor = colors.success,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("https://check.torproject.org/") }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickShortcutCard(
                    title = "DNS & IP Testi",
                    subtitle = "mullvad.net/check",
                    accentColor = colors.secondary,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("https://mullvad.net/en/check") }
                )
                QuickShortcutCard(
                    title = "Parmak İzi Testi",
                    subtitle = "Cover Your Tracks",
                    accentColor = colors.warning,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigate("https://coveryourtracks.eff.org/") }
                )
            }
        }
    }
}

@Composable
private fun QuickShortcutCard(
    title: String,
    subtitle: String,
    accentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = NeoTheme.colors
    NeoCard(
        modifier = modifier,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(6.dp)
                    .background(accentColor)
                    .border(1.dp, colors.border)
            )
            Text(text = title, style = NeoTheme.type.label, color = colors.text, maxLines = 1)
            Text(
                text = subtitle,
                style = NeoTheme.type.mono,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TorBootstrappingGate(
    torState: TorState,
    queuedUrl: String,
    onSwitchToFastDoh: () -> Unit,
    onCancelToHome: () -> Unit
) {
    val colors = NeoTheme.colors
    val progress = (torState as? TorState.Bootstrapping)?.progress ?: 0
    val summary = when (torState) {
        is TorState.Bootstrapping -> torState.summary
        is TorState.Error -> torState.message
        else -> "Tor tüneli hazırlanıyor..."
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        NeoCard(
            backgroundColor = colors.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                NeoBadge(
                    text = "SIFIR SIZINTI KALKANI AKTİF",
                    backgroundColor = colors.primary,
                    contentColor = colors.onPrimary
                )
                Text(
                    text = "Tor Şifreli Tüneli Kuruluyor (%$progress)",
                    style = NeoTheme.type.h3,
                    color = colors.text
                )
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(12.dp)
                        .border(2.dp, colors.border, RoundedCornerShape(2.dp)),
                    color = colors.primary,
                    trackColor = colors.elevated
                )
                Text(text = summary, style = NeoTheme.type.mono, color = colors.textMuted)
                Text(
                    text = "Bekleyen hedef: $queuedUrl\nGerçek IP adresinizin sızmaması için bağlantı Tor %100 olunca otomatik açılacaktır.",
                    style = NeoTheme.type.body,
                    color = colors.text
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeoButton(
                        onClick = onSwitchToFastDoh,
                        backgroundColor = colors.secondary,
                        contentColor = colors.onSecondary,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hızlı DoH Modu", style = NeoTheme.type.label)
                    }
                    NeoButton(
                        onClick = onCancelToHome,
                        backgroundColor = colors.elevated,
                        contentColor = colors.text
                    ) {
                        Text("Ana Sayfa", style = NeoTheme.type.label)
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorPageOverlay(
    message: String,
    onRetry: () -> Unit,
    onGoHome: () -> Unit
) {
    val colors = NeoTheme.colors
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        NeoCard(backgroundColor = colors.surface, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                NeoBadge("BAĞLANTI HATASI", colors.danger, colors.onSecondary)
                Text("Sayfa Yüklenemedi", style = NeoTheme.type.h3, color = colors.text)
                Text(message, style = NeoTheme.type.mono, color = colors.textMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeoButton(onClick = onRetry, modifier = Modifier.weight(1f)) {
                        Text("Tekrar Dene", style = NeoTheme.type.label)
                    }
                    NeoButton(
                        onClick = onGoHome,
                        backgroundColor = colors.elevated,
                        contentColor = colors.text
                    ) {
                        Text("Ana Ekran", style = NeoTheme.type.label)
                    }
                }
            }
        }
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    val colors = NeoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.elevated)
            .border(1.5.dp, colors.border)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .background(colors.surface, RoundedCornerShape(4.dp))
                .border(1.5.dp, colors.border, RoundedCornerShape(4.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            if (query.isEmpty()) {
                Text("Sayfada bul...", style = NeoTheme.type.mono, color = colors.textMuted)
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = NeoTheme.type.mono.copy(color = colors.text),
                cursorBrush = SolidColor(colors.primary),
                modifier = Modifier.fillMaxWidth()
            )
        }
        IconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Önceki", tint = colors.text)
        }
        IconButton(onClick = onNext) {
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Sonraki", tint = colors.text)
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Default.Close, contentDescription = "Kapat", tint = colors.danger)
        }
    }
}

@Composable
private fun BottomBrowserBar(
    canGoBack: Boolean,
    canGoForward: Boolean,
    tabCount: Int,
    isTorMode: Boolean,
    onGoBack: () -> Unit,
    onGoForward: () -> Unit,
    onGoHome: () -> Unit,
    onReloadOrNewCircuit: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = NeoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .border(2.dp, colors.border)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onGoBack, enabled = canGoBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Geri",
                tint = if (canGoBack) colors.text else colors.textMuted.copy(alpha = 0.4f)
            )
        }
        IconButton(onClick = onGoForward, enabled = canGoForward) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "İleri",
                tint = if (canGoForward) colors.text else colors.textMuted.copy(alpha = 0.4f)
            )
        }
        IconButton(onClick = onGoHome) {
            Icon(
                imageVector = Icons.Default.Home,
                contentDescription = "Ana Sayfa",
                tint = colors.primary
            )
        }
        IconButton(onClick = onReloadOrNewCircuit) {
            Icon(
                imageVector = Icons.Default.Refresh,
                contentDescription = if (isTorMode) "Yenile / Yeni Tor Devresi" else "Yenile",
                tint = colors.text
            )
        }
        // Brave-style Tab Counter Square
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.elevated)
                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                .clickable(onClick = onOpenTabs),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = tabCount.toString(),
                style = NeoTheme.type.monoBold,
                color = colors.text
            )
        }
        IconButton(onClick = onOpenSettings) {
            Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = "Ayarlar",
                tint = colors.text
            )
        }
    }
}

@Composable
private fun BrowserOverflowDialog(
    state: BrowserUiState,
    onDismiss: () -> Unit,
    onFindInPage: () -> Unit,
    onToggleDesktop: () -> Unit,
    onCopyCleanUrl: () -> Unit,
    onShareCleanUrl: () -> Unit,
    onNewTorIdentity: () -> Unit,
    onLockNow: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = NeoTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.text,
        title = { Text("AndFast Araçları", style = NeoTheme.type.h3) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                MenuActionRow(
                    icon = Icons.Default.DesktopWindows,
                    label = if (state.activeTab.isDesktopMode) "Mobil Görünüme Geç" else "Masaüstü Sitesi İste",
                    onClick = onToggleDesktop
                )
                MenuActionRow(
                    icon = Icons.Default.Search,
                    label = "Sayfada Bul",
                    onClick = onFindInPage
                )
                MenuActionRow(
                    icon = Icons.Default.ContentCopy,
                    label = "Temiz URL Kopyala (Takip Kodsuz)",
                    onClick = onCopyCleanUrl
                )
                MenuActionRow(
                    icon = Icons.Default.Share,
                    label = "Temiz URL Paylaş",
                    onClick = onShareCleanUrl
                )
                if (state.settings.networkMode == NetworkMode.TOR) {
                    MenuActionRow(
                        icon = Icons.Default.Public,
                        label = "Yeni Tor Kimliği (Devre Yenile)",
                        onClick = onNewTorIdentity
                    )
                }
                if (state.isPinSet) {
                    MenuActionRow(
                        icon = Icons.Default.Lock,
                        label = "Uygulamayı Şimdi Kilitle",
                        onClick = onLockNow
                    )
                }
                MenuActionRow(
                    icon = Icons.Default.Security,
                    label = "Tüm Gizlilik & Ağ Ayarları",
                    onClick = onOpenSettings
                )
            }
        },
        confirmButton = {
            NeoButton(
                onClick = onDismiss,
                backgroundColor = colors.elevated,
                contentColor = colors.text
            ) {
                Text("Kapat", style = NeoTheme.type.label)
            }
        }
    )
}

@Composable
private fun MenuActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val colors = NeoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(colors.elevated)
            .border(1.5.dp, colors.border, RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(label, style = NeoTheme.type.body, color = colors.text)
    }
}
