package com.andfast.browser.ui.screens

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.andfast.browser.core.model.AppIconAlias
import com.andfast.browser.core.model.CookiePolicy
import com.andfast.browser.core.model.DohProvider
import com.andfast.browser.core.model.NetworkMode
import com.andfast.browser.core.model.PrivacySettings
import com.andfast.browser.core.model.SearchEngine
import com.andfast.browser.core.model.ThemeMode
import com.andfast.browser.core.security.SecurityManager
import com.andfast.browser.ui.components.NeoBadge
import com.andfast.browser.ui.components.NeoButton
import com.andfast.browser.ui.components.NeoCard
import com.andfast.browser.ui.components.NeoSwitchRow
import com.andfast.browser.ui.theme.NeoTheme

@Composable
fun SettingsScreen(
    settings: PrivacySettings,
    isPinSet: Boolean,
    onUpdateSettings: (PrivacySettings) -> Unit,
    onSetPin: (String) -> Unit,
    onRemovePin: () -> Unit,
    onPanicWipe: () -> Unit,
    onClose: () -> Unit
) {
    val colors = NeoTheme.colors
    val context = LocalContext.current
    val canBiometrics = remember { SecurityManager.canUseBiometrics(context) }

    var showPinDialog by remember { mutableStateOf(false) }
    var pinInput by remember { mutableStateOf("") }
    var pinError by remember { mutableStateOf<String?>(null) }

    var proxyHostInput by remember(settings.customProxyHost) { mutableStateOf(settings.customProxyHost) }
    var proxyPortInput by remember(settings.customProxyPort) { mutableStateOf(settings.customProxyPort.toString()) }
    var searxInput by remember(settings.customSearxUrl) { mutableStateOf(settings.customSearxUrl) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .border(2.dp, colors.border)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Geri",
                    tint = colors.text
                )
            }
            Text("ANDFAST GİZLİLİK AYARLARI", style = NeoTheme.type.h3, color = colors.text)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. AĞ & ŞİFRELİ TÜNEL
            SectionHeader("AĞ & ŞİFRELİ TÜNEL")
            NeoCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Varsayılan Anonimlik Modu", style = NeoTheme.type.label, color = colors.text)
                    NetworkMode.entries.forEach { mode ->
                        SelectableOptionRow(
                            label = mode.labelTr,
                            badge = mode.shortBadge,
                            selected = settings.networkMode == mode,
                            onClick = { onUpdateSettings(settings.copy(networkMode = mode)) }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("DNS-over-HTTPS (DoH) Sağlayıcı", style = NeoTheme.type.label, color = colors.text)
                    DohProvider.entries.forEach { provider ->
                        SelectableOptionRow(
                            label = provider.label,
                            badge = "DoH",
                            selected = settings.dohProvider == provider,
                            onClick = { onUpdateSettings(settings.copy(dohProvider = provider)) }
                        )
                    }

                    if (settings.networkMode == NetworkMode.CUSTOM_PROXY) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Özel SOCKS5 / Orbot Sunucusu", style = NeoTheme.type.label, color = colors.text)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeoTextInput(
                                value = proxyHostInput,
                                onValueChange = { proxyHostInput = it },
                                placeholder = "127.0.0.1",
                                modifier = Modifier.weight(2f)
                            )
                            NeoTextInput(
                                value = proxyPortInput,
                                onValueChange = { proxyPortInput = it.filter { ch -> ch.isDigit() } },
                                placeholder = "9050",
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        NeoButton(
                            onClick = {
                                val parsedPort = proxyPortInput.toIntOrNull()?.coerceIn(1, 65535) ?: 9050
                                onUpdateSettings(
                                    settings.copy(
                                        customProxyHost = proxyHostInput.trim().ifEmpty { "127.0.0.1" },
                                        customProxyPort = parsedPort
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Özel Proxy'yi Kaydet ve Uygula", style = NeoTheme.type.label)
                        }
                    }

                    NeoSwitchRow(
                        title = "HTTPS-Only Zorlama",
                        subtitle = "Clearnet HTTP isteklerini HTTPS'ye yükseltir (.onion hariç)",
                        checked = settings.httpsOnly,
                        onCheckedChange = { onUpdateSettings(settings.copy(httpsOnly = it)) }
                    )
                }
            }

            // 2. ARAMA MOTORU & .ONION
            SectionHeader("ARAMA MOTORU & .ONION")
            NeoCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SearchEngine.entries.forEach { engine ->
                        SelectableOptionRow(
                            label = engine.label,
                            badge = if (engine == SearchEngine.DUCKDUCKGO) ".ONION" else "HTTPS",
                            selected = settings.searchEngine == engine,
                            onClick = { onUpdateSettings(settings.copy(searchEngine = engine)) }
                        )
                    }

                    if (settings.searchEngine == SearchEngine.DUCKDUCKGO) {
                        NeoSwitchRow(
                            title = "Tor Modunda DuckDuckGo .onion Kullan",
                            subtitle = "Aramalar çıkış düğümüne uğramadan doğrudan .onion v3'e gider",
                            checked = settings.preferOnionDuckDuckGo,
                            onCheckedChange = { onUpdateSettings(settings.copy(preferOnionDuckDuckGo = it)) }
                        )
                    }

                    if (settings.searchEngine == SearchEngine.CUSTOM_SEARXNG) {
                        NeoTextInput(
                            value = searxInput,
                            onValueChange = { searxInput = it },
                            placeholder = "https://priv.au"
                        )
                        NeoButton(
                            onClick = { onUpdateSettings(settings.copy(customSearxUrl = searxInput.trim())) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("SearXNG Adresini Kaydet", style = NeoTheme.type.label)
                        }
                    }
                }
            }

            // 3. GİZLİLİK KALKANI & PARMAK İZİ
            SectionHeader("GİZLİLİK KALKANI & VERİ İZOLASYONU")
            NeoCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeoSwitchRow(
                        title = "Çevrimdışı Reklam & İzleyici Engelleyici",
                        subtitle = "600+ reklam/izleyici alan adını dış istek sızdırmadan engeller",
                        checked = settings.adTrackerBlocker,
                        onCheckedChange = { onUpdateSettings(settings.copy(adTrackerBlocker = it)) }
                    )
                    NeoSwitchRow(
                        title = "Parmak İzi (Fingerprint) Koruması",
                        subtitle = "Canvas, WebGL, AudioContext, çekirdek ve UTC saat maskeleme",
                        checked = settings.fingerprintShield,
                        onCheckedChange = { onUpdateSettings(settings.copy(fingerprintShield = it)) }
                    )
                    NeoSwitchRow(
                        title = "WebRTC IP Sızıntısı Engelleyici",
                        subtitle = "RTCPeerConnection ve medya cihazı sızıntılarını kapatır",
                        checked = settings.webrtcBlock,
                        onCheckedChange = { onUpdateSettings(settings.copy(webrtcBlock = it)) }
                    )
                    NeoSwitchRow(
                        title = "URL Takip Parametresi Temizleyici",
                        subtitle = "utm_*, fbclid, gclid, igshid parametrelerini otomatik siler",
                        checked = settings.urlSanitizer,
                        onCheckedChange = { onUpdateSettings(settings.copy(urlSanitizer = it)) }
                    )
                    NeoSwitchRow(
                        title = "JavaScript Varsayılanı",
                        subtitle = "Ultra sıkı mod için kapatılabilir (bazı siteler bozulabilir)",
                        checked = settings.javascriptEnabled,
                        onCheckedChange = { onUpdateSettings(settings.copy(javascriptEnabled = it)) }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Çerez (Cookie) Politikası", style = NeoTheme.type.label, color = colors.text)
                    CookiePolicy.entries.forEach { policy ->
                        SelectableOptionRow(
                            label = policy.labelTr,
                            badge = if (policy == CookiePolicy.BLOCK_ALL) "0-COOKIE" else "RAM",
                            selected = settings.cookiePolicy == policy,
                            onClick = { onUpdateSettings(settings.copy(cookiePolicy = policy)) }
                        )
                    }
                }
            }

            // 4. SIFIR İZ & CİHAZ GÜVENLİĞİ
            SectionHeader("SIFIR İZ & CİHAZ GÜVENLİĞİ")
            NeoCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeoSwitchRow(
                        title = "Ekran Görüntüsü Engelleme (FLAG_SECURE)",
                        subtitle = "Ekran kaydı, screenshot ve son uygulamalar önizlemesini gizler",
                        checked = settings.flagSecure,
                        onCheckedChange = { onUpdateSettings(settings.copy(flagSecure = it)) }
                    )
                    NeoSwitchRow(
                        title = "Çıkışta Tüm İzleri Otomatik Sil",
                        subtitle = "Uygulama kapatıldığında tüm önbellek ve depolamayı temizler",
                        checked = settings.autoWipeOnExit,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoWipeOnExit = it)) }
                    )
                    NeoSwitchRow(
                        title = "Arka Plana Alınınca Anında Temizle",
                        subtitle = "Başka uygulamaya geçildiği anda tüm sekmeleri sıfırlar",
                        checked = settings.autoWipeOnBackground,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoWipeOnBackground = it)) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoButton(
                            onClick = {
                                pinInput = ""
                                pinError = null
                                showPinDialog = true
                            },
                            backgroundColor = colors.primary,
                            contentColor = colors.onPrimary,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isPinSet) "PIN Değiştir" else "PIN Kilidi Ekle",
                                style = NeoTheme.type.label
                            )
                        }
                        if (isPinSet) {
                            NeoButton(
                                onClick = onRemovePin,
                                backgroundColor = colors.danger,
                                contentColor = colors.onSecondary
                            ) {
                                Text("PIN Kaldır", style = NeoTheme.type.label)
                            }
                        }
                    }

                    if (isPinSet && canBiometrics) {
                        NeoSwitchRow(
                            title = "Parmak İzi / Yüz Tanıma ile Kilit Aç",
                            subtitle = "PIN ekranında biyometrik doğrulamayı etkinleştirir",
                            checked = settings.biometricEnabled,
                            onCheckedChange = { onUpdateSettings(settings.copy(biometricEnabled = it)) }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Gizli Başlatıcı Simgesi (App Icon)", style = NeoTheme.type.label, color = colors.text)
                    AppIconAlias.entries.forEach { alias ->
                        SelectableOptionRow(
                            label = alias.labelTr,
                            badge = "İKON",
                            selected = settings.appIconAlias == alias,
                            onClick = { onUpdateSettings(settings.copy(appIconAlias = alias)) }
                        )
                    }
                }
            }

            // 5. NEOBRUTALISM TEMA
            SectionHeader("NEOBRUTALISM GÖRÜNÜM")
            NeoCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        SelectableOptionRow(
                            label = mode.labelTr,
                            badge = if (mode == ThemeMode.STEALTH_DARK) "DARK" else "LIGHT",
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateSettings(settings.copy(themeMode = mode)) }
                        )
                    }
                }
            }

            NeoButton(
                onClick = {
                    onPanicWipe()
                    onClose()
                },
                backgroundColor = colors.danger,
                contentColor = colors.onSecondary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("TÜM İZLERİ ŞİMDİ İMHA ET (PANİK)", style = NeoTheme.type.label)
            }
        }
    }

    if (showPinDialog) {
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            containerColor = colors.surface,
            titleContentColor = colors.text,
            title = { Text("Gizlilik PIN Kodu Belirle", style = NeoTheme.type.h3) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "4 ile 8 hane arasında sayısal bir PIN girin. Uygulama açılışında sorulacaktır.",
                        style = NeoTheme.type.body,
                        color = colors.textMuted
                    )
                    NeoTextInput(
                        value = pinInput,
                        onValueChange = {
                            if (it.length <= 8) pinInput = it.filter { c -> c.isDigit() }
                            pinError = null
                        },
                        placeholder = "Örn: 4829",
                        keyboardType = KeyboardType.NumberPassword,
                        isPassword = true
                    )
                    if (!pinError.isNullOrBlank()) {
                        Text(pinError!!, style = NeoTheme.type.monoBold, color = colors.danger)
                    }
                }
            },
            confirmButton = {
                NeoButton(
                    onClick = {
                        if (pinInput.length < 4) {
                            pinError = "PIN en az 4 haneli olmalıdır."
                        } else {
                            onSetPin(pinInput)
                            showPinDialog = false
                        }
                    }
                ) {
                    Text("Kaydet", style = NeoTheme.type.label)
                }
            },
            dismissButton = {
                NeoButton(
                    onClick = { showPinDialog = false },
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
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = NeoTheme.type.monoBold,
        color = NeoTheme.colors.primary,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun SelectableOptionRow(
    label: String,
    badge: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = NeoTheme.colors
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) colors.primary else colors.elevated)
            .border(if (selected) 2.dp else 1.5.dp, colors.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = NeoTheme.type.body,
            color = if (selected) colors.onPrimary else colors.text,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        NeoBadge(
            text = if (selected) "SEÇİLİ" else badge,
            backgroundColor = if (selected) colors.secondary else colors.surface,
            contentColor = if (selected) colors.onSecondary else colors.textMuted
        )
    }
}

@Composable
private fun NeoTextInput(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false
) {
    val colors = NeoTheme.colors
    val shape = RoundedCornerShape(4.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.elevated, shape)
            .border(2.dp, colors.border, shape)
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        if (value.isEmpty()) {
            Text(placeholder, style = NeoTheme.type.mono, color = colors.textMuted)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = NeoTheme.type.mono.copy(color = colors.text),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (isPassword) PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
