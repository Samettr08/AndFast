package com.andfast.browser.ui.screens

import android.view.ViewGroup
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.andfast.browser.core.network.TorState
import com.andfast.browser.core.privacy.UrlSanitizer
import com.andfast.browser.ui.browser.BrowserTab
import com.andfast.browser.ui.browser.BrowserUiState
import com.andfast.browser.ui.components.NeoBadge
import com.andfast.browser.ui.components.NeoButton
import com.andfast.browser.ui.components.NeoCard
import com.andfast.browser.ui.components.NeoOnionNodesIcon
import com.andfast.browser.ui.components.NeoPanicIcon
import com.andfast.browser.ui.components.NeoShieldIcon
import com.andfast.browser.ui.components.RabbitMascotBadge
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
    onOpenTorController: () -> Unit,
    onOpenTabs: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onPanicWipe: () -> Unit,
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
        // 1. TOP BRAVE-STYLE NEOBRUTALIST TOOLBAR (Zero Unicode Emojis)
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
            torState = state.torState,
            onOpenShield = onOpenShield,
            onOpenTorController = onOpenTorController,
            onPanicWipe = onPanicWipe,
            onOpenMenu = onOpenMenu
        )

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

        if (state.showFindInPage) {
            FindInPageBar(
                query = state.findQuery,
                onQueryChange = onFindQueryChange,
                onPrev = { onFindNext(false) },
                onNext = { onFindNext(true) },
                onClose = { onToggleFindInPage(false) }
            )
        }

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

        // 2. MAIN VIEWPORT (Home Dashboard OR Live Tor WebView)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (activeTab.url == UrlSanitizer.HOME_URL) {
                NewTabDashboard(
                    state = state,
                    onNavigate = onNavigate,
                    onOpenTorController = onOpenTorController,
                    onNewTorIdentity = onNewTorIdentity,
                    onOpenSettings = onOpenSettings
                )
            } else {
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

        // 3. BOTTOM NAVIGATION BAR
        BottomBrowserBar(
            canGoBack = activeTab.canGoBack || activeTab.url != UrlSanitizer.HOME_URL,
            canGoForward = activeTab.canGoForward,
            tabCount = state.tabs.size,
            onGoBack = onGoBack,
            onGoForward = onGoForward,
            onGoHome = onGoHome,
            onReloadOrNewCircuit = {
                if (activeTab.url == UrlSanitizer.HOME_URL) {
                    onNewTorIdentity()
                } else {
                    onReload()
                }
            },
            onOpenTabs = onOpenTabs,
            onOpenSettings = onOpenSettings
        )
    }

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
            onOpenTorController = {
                onDismissMenu()
                onOpenTorController()
            },
            onNewTorIdentity = {
                onDismissMenu()
                onNewTorIdentity()
            },
            onLockNow = onLockNow,
            onOpenSettings = onOpenSettings
        )
    }

    state.pendingDownload?.let { dl ->
        AlertDialog(
            onDismissRequest = onDismissDownload,
            containerColor = colors.surface,
            titleContentColor = colors.text,
            textContentColor = colors.text,
            title = { Text("Tor Tüneli ile İndir", style = NeoTheme.type.h3) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "IP adresinizin sızmaması için sistem indirme yöneticisi kullanılmaz. Dosya Tor tünelinden geçirilsin mi?",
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
                    Text("Tor ile İndir", style = NeoTheme.type.label)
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
    torState: TorState,
    onOpenShield: () -> Unit,
    onOpenTorController: () -> Unit,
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
        // Custom 2D Shield Button
        Box(
            modifier = Modifier
                .size(height = 42.dp, width = 46.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.primary)
                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                .clickable(onClick = onOpenShield),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NeoShieldIcon(
                    fillColor = colors.onPrimary,
                    strokeColor = colors.onPrimary,
                    boltColor = colors.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = activeTab.blockedCount.toString(),
                    style = NeoTheme.type.monoBold.copy(fontSize = 10.sp),
                    color = colors.onPrimary
                )
            }
        }

        // Omnibox (DuckDuckGo .onion Exclusive)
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
                        text = "DuckDuckGo .onion veya URL...",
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

        // Tor Controller Pill
        val (pillText, pillBg, pillFg) = when (torState) {
            is TorState.Connected -> Triple("TOR", colors.success, colors.onSecondary)
            is TorState.Connecting -> Triple("%${torState.progress}", colors.primary, colors.onPrimary)
            is TorState.KillSwitchLocked -> Triple("KİLİT", colors.danger, colors.onSecondary)
        }
        NeoBadge(
            text = pillText,
            backgroundColor = pillBg,
            contentColor = pillFg,
            onClick = onOpenTorController,
            modifier = Modifier.height(42.dp)
        )

        // Custom 2D Panic Button
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(colors.danger)
                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                .clickable(onClick = onPanicWipe),
            contentAlignment = Alignment.Center
        ) {
            NeoPanicIcon(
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
    onOpenTorController: () -> Unit,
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
        // Brand Masthead with 2D Mullvad-Style Rabbit Mascot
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RabbitMascotBadge(size = 54.dp, cornerRadius = 8.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "ANDFAST",
                                style = NeoTheme.type.h2,
                                color = colors.text
                            )
                            Text(
                                text = "KALICI TOR • SIFIR İZ TARAYICI",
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
                                text = "DuckDuckGo .onion ile gizlice ara...",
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

        // Tor Network Controller & Kill-Switch Card
        NeoCard(
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(16.dp),
            onClick = onOpenTorController
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("TOR AĞI KONTROLCÜSÜ", style = NeoTheme.type.label, color = colors.textMuted)
                    NeoBadge(
                        text = "KILL-SWITCH AKTİF",
                        backgroundColor = colors.success,
                        contentColor = colors.onSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    NeoOnionNodesIcon(
                        activeCount = 3,
                        activeColor = colors.success,
                        inactiveColor = colors.elevated,
                        borderColor = colors.border,
                        modifier = Modifier.size(width = 110.dp, height = 24.dp)
                    )
                    val circuits = (state.torState as? TorState.Connected)?.telemetry?.activeCircuits ?: 1
                    Text(
                        text = "$circuits aktif devre • 2.5sn nabız",
                        style = NeoTheme.type.mono,
                        color = colors.textMuted
                    )
                }

                Text(
                    text = "Tüm bağlantılar yalnızca 3 katmanlı şifreli Tor tünelinden geçer. Tor koparsa internet anında kesilir.",
                    style = NeoTheme.type.body,
                    color = colors.textMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NeoButton(
                        onClick = onNewTorIdentity,
                        backgroundColor = colors.secondary,
                        contentColor = colors.onSecondary,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("YENİ TOR KİMLİĞİ", style = NeoTheme.type.label)
                    }
                    NeoButton(
                        onClick = onOpenTorController,
                        backgroundColor = colors.elevated,
                        contentColor = colors.text
                    ) {
                        Text("KONTROLCÜ", style = NeoTheme.type.label)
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

        // Permanently Locked Protections Card
        NeoCard(
            backgroundColor = colors.elevated,
            contentPadding = PaddingValues(14.dp),
            onClick = onOpenSettings
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("KALICI KİLİTLİ KORUMALAR (DEĞİŞTİRİLEMEZ)", style = NeoTheme.type.label, color = colors.text)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NeoBadge("WebRTC KAPALI", colors.success, colors.onSecondary)
                    NeoBadge("FP MASKE", colors.success, colors.onSecondary)
                    NeoBadge("0-COOKIE", colors.secondary, colors.onSecondary)
                }
                Text(
                    text = "HTTPS-Only + URL Temizleyici + Geçmiş Tutma Kapalı • Tamamen Kilitli",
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
                contentDescription = "Yenile / Yeni Tor Devresi",
                tint = colors.text
            )
        }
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
    onOpenTorController: () -> Unit,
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
                    icon = Icons.Default.Public,
                    label = "Tor Ağı Kontrolcüsü & Devre Haritası",
                    onClick = onOpenTorController
                )
                MenuActionRow(
                    icon = Icons.Default.Refresh,
                    label = "Yeni Tor Kimliği (IP Değiştir)",
                    onClick = onNewTorIdentity
                )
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
                if (state.isPinSet) {
                    MenuActionRow(
                        icon = Icons.Default.Lock,
                        label = "Uygulamayı Şimdi Kilitle",
                        onClick = onLockNow
                    )
                }
                MenuActionRow(
                    icon = Icons.Default.Security,
                    label = "Cihaz Güvenliği & Tema Ayarları",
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
