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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.andfast.browser.core.model.NetworkMode
import com.andfast.browser.core.model.PrivacySettings
import com.andfast.browser.core.privacy.UrlSanitizer
import com.andfast.browser.ui.browser.BrowserUiState
import com.andfast.browser.ui.components.NeoBadge
import com.andfast.browser.ui.components.NeoButton
import com.andfast.browser.ui.components.NeoCard
import com.andfast.browser.ui.components.NeoSwitchRow
import com.andfast.browser.ui.theme.NeoTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShieldSheet(
    state: BrowserUiState,
    onDismiss: () -> Unit,
    onUpdateSettings: (PrivacySettings) -> Unit,
    onSwitchNetworkMode: (NetworkMode) -> Unit,
    onNewTorIdentity: () -> Unit,
    onReload: () -> Unit
) {
    val colors = NeoTheme.colors
    val tab = state.activeTab
    val host = UrlSanitizer.extractHost(tab.url) ?: "Ana Ekran"

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        contentColor = colors.text
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("ANDFAST GİZLİLİK KALKANI", style = NeoTheme.type.h3, color = colors.text)
                    Text(host, style = NeoTheme.type.mono, color = colors.primary)
                }
                NeoBadge(
                    text = "${tab.blockedCount} ENGEL",
                    backgroundColor = colors.primary,
                    contentColor = colors.onPrimary
                )
            }

            // Network quick mode switch
            NeoCard(
                backgroundColor = colors.elevated,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AKTİF ŞİFRELİ TÜNEL", style = NeoTheme.type.label, color = colors.text)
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
                                    .background(if (selected) colors.primary else colors.surface)
                                    .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                                    .clickable { onSwitchNetworkMode(mode) }
                                    .padding(vertical = 8.dp),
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
                            Text("Yeni Tor Devresi (IP Değiştir)", style = NeoTheme.type.label)
                        }
                    }
                }
            }

            // Quick Shield Toggles
            NeoSwitchRow(
                title = "Reklam & İzleyici Engelleyici",
                subtitle = "Bu sekmede ${tab.blockedCount} istek engellendi",
                checked = state.settings.adTrackerBlocker,
                onCheckedChange = {
                    onUpdateSettings(state.settings.copy(adTrackerBlocker = it))
                    onReload()
                }
            )
            NeoSwitchRow(
                title = "Parmak İzi (Fingerprint) Koruması",
                subtitle = "Canvas, WebGL, Audio ve saat dilimi (UTC) maskeleme",
                checked = state.settings.fingerprintShield,
                onCheckedChange = {
                    onUpdateSettings(state.settings.copy(fingerprintShield = it))
                    onReload()
                }
            )
            NeoSwitchRow(
                title = "WebRTC IP Sızıntısı Engelleyici",
                subtitle = "Yerel ve gerçek IP sızıntılarını JS katmanında keser",
                checked = state.settings.webrtcBlock,
                onCheckedChange = {
                    onUpdateSettings(state.settings.copy(webrtcBlock = it))
                    onReload()
                }
            )
            NeoSwitchRow(
                title = "URL Takip Parametresi Temizleyici",
                subtitle = "utm_*, fbclid, gclid vb. temizlenir (${tab.cleanedParamsCount} temizlendi)",
                checked = state.settings.urlSanitizer,
                onCheckedChange = { onUpdateSettings(state.settings.copy(urlSanitizer = it)) }
            )
            NeoSwitchRow(
                title = "JavaScript Çalıştır",
                subtitle = "Maksimum gizlilik için güvensiz sitelerde kapatabilirsiniz",
                checked = state.settings.javascriptEnabled,
                onCheckedChange = {
                    onUpdateSettings(state.settings.copy(javascriptEnabled = it))
                    onReload()
                }
            )

            if (tab.blockedHosts.isNotEmpty()) {
                NeoCard(
                    backgroundColor = colors.elevated,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "ENGELLENEN İZLEYİCİ ALAN ADLARI",
                            style = NeoTheme.type.label,
                            color = colors.text
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        tab.blockedHosts.take(15).forEach { blocked ->
                            Text(
                                text = "• $blocked",
                                style = NeoTheme.type.mono,
                                color = colors.danger
                            )
                        }
                    }
                }
            }
        }
    }
}
