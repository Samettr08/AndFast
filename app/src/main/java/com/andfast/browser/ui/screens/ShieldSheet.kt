package com.andfast.browser.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.andfast.browser.core.privacy.UrlSanitizer
import com.andfast.browser.ui.browser.BrowserUiState
import com.andfast.browser.ui.components.NeoBadge
import com.andfast.browser.ui.components.NeoButton
import com.andfast.browser.ui.components.NeoCard
import com.andfast.browser.ui.components.NeoSwitchRow
import com.andfast.browser.ui.theme.NeoTheme

/**
 * Displays permanently locked privacy shields for the current tab,
 * blocked tracker domains, and the single temporary per-tab JavaScript toggle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShieldSheet(
    state: BrowserUiState,
    onDismiss: () -> Unit,
    onToggleJavascript: () -> Unit,
    onOpenTorController: () -> Unit,
    onNewTorIdentity: () -> Unit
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

            // Locked Privacy Policy Status
            NeoCard(
                backgroundColor = colors.elevated,
                contentPadding = PaddingValues(12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("KALICI KİLİTLİ KORUMALAR", style = NeoTheme.type.label, color = colors.text)
                    LockedPolicyLine("Tor Ağı + Kill-Switch", "ZORUNLU AKTİF")
                    LockedPolicyLine("Reklam & İzleyici Engelleyici", "KİLİTLİ (${tab.blockedCount} engel)")
                    LockedPolicyLine("Parmak İzi & WebRTC Koruması", "KİLİTLİ")
                    LockedPolicyLine("HTTPS-Only & URL Temizleyici", "KİLİTLİ (${tab.cleanedParamsCount} temiz)")
                    LockedPolicyLine("Çerez & Geçmiş Kaydı", "TAMAMEN KAPALI")
                }
            }

            // Single permissible temporary control in Shield: per-tab JavaScript toggle
            NeoSwitchRow(
                title = "Bu Sekmede JavaScript (Geçici)",
                subtitle = "Yalnızca bozulan siteler için kapatıp açabilirsiniz; kaydedilmez",
                checked = tab.isJavascriptEnabled,
                onCheckedChange = { onToggleJavascript() }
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
                    Text("Yeni Tor Kimliği", style = NeoTheme.type.label)
                }
                NeoButton(
                    onClick = {
                        onDismiss()
                        onOpenTorController()
                    },
                    backgroundColor = colors.elevated,
                    contentColor = colors.text
                ) {
                    Text("Tor Kontrolcüsü", style = NeoTheme.type.label)
                }
            }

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
                                text = "- $blocked",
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

@Composable
private fun LockedPolicyLine(label: String, status: String) {
    val colors = NeoTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface, RoundedCornerShape(4.dp))
            .border(1.5.dp, colors.border, RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = NeoTheme.type.body, color = colors.text)
        Box(
            modifier = Modifier
                .background(colors.success, RoundedCornerShape(3.dp))
                .border(1.dp, colors.border, RoundedCornerShape(3.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(status, style = NeoTheme.type.monoBold, color = colors.onSecondary)
        }
    }
}
