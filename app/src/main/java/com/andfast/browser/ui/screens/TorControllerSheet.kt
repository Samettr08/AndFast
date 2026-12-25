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
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.unit.dp
import com.andfast.browser.core.network.TorState
import com.andfast.browser.ui.components.NeoBadge
import com.andfast.browser.ui.components.NeoButton
import com.andfast.browser.ui.components.NeoCard
import com.andfast.browser.ui.components.NeoOnionNodesIcon
import com.andfast.browser.ui.components.RabbitMascotBadge
import com.andfast.browser.ui.theme.NeoTheme

/**
 * Live Tor Network Controller sheet displaying circuit health, 3-hop topology,
 * encrypted traffic counters, and Kill-Switch enforcement state.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TorControllerSheet(
    torState: TorState,
    onDismiss: () -> Unit,
    onNewCircuit: () -> Unit,
    onForceReconnect: () -> Unit
) {
    val colors = NeoTheme.colors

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RabbitMascotBadge(size = 48.dp, cornerRadius = 8.dp)
                    Column {
                        Text("TOR AĞI KONTROLCÜSÜ", style = NeoTheme.type.h3, color = colors.text)
                        Text("SÜREKLİ SAĞLIK NABZI & KILL-SWITCH", style = NeoTheme.type.mono, color = colors.primary)
                    }
                }
                val (badgeText, badgeBg, badgeFg) = when (torState) {
                    is TorState.Connected -> Triple("BAĞLI", colors.success, colors.onSecondary)
                    is TorState.Connecting -> Triple("%${torState.progress}", colors.primary, colors.onPrimary)
                    is TorState.KillSwitchLocked -> Triple("KİLİTLİ", colors.danger, colors.onSecondary)
                }
                NeoBadge(badgeText, badgeBg, badgeFg)
            }

            // 3-Hop Circuit Card
            NeoCard(
                backgroundColor = colors.elevated,
                contentPadding = PaddingValues(14.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("3 KATMANLI ŞİFRELİ DEVRE HARİTASI", style = NeoTheme.type.label, color = colors.text)
                    val activeNodes = when (torState) {
                        is TorState.Connected -> 3
                        is TorState.Connecting -> torState.phaseIndex
                        is TorState.KillSwitchLocked -> 0
                    }
                    NeoOnionNodesIcon(
                        activeCount = activeNodes,
                        activeColor = if (torState is TorState.Connected) colors.success else colors.primary,
                        inactiveColor = colors.surface,
                        borderColor = colors.border,
                        modifier = Modifier.size(width = 200.dp, height = 36.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Giriş (Guard)", style = NeoTheme.type.mono, color = colors.textMuted)
                        Text("Orta Röle", style = NeoTheme.type.mono, color = colors.textMuted)
                        Text("Çıkış / .onion", style = NeoTheme.type.mono, color = colors.textMuted)
                    }
                }
            }

            if (torState is TorState.Connected) {
                val tel = torState.telemetry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricBox(
                        label = "AKTİF DEVRE",
                        value = tel.activeCircuits.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "BAĞLI SÜRE",
                        value = formatDuration(tel.connectedSeconds),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricBox(
                        label = "İNDİRİLEN (TOR)",
                        value = formatBytes(tel.bytesRead),
                        modifier = Modifier.weight(1f)
                    )
                    MetricBox(
                        label = "GÖNDERİLEN (TOR)",
                        value = formatBytes(tel.bytesWritten),
                        modifier = Modifier.weight(1f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.elevated, RoundedCornerShape(4.dp))
                        .border(1.5.dp, colors.border, RoundedCornerShape(4.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = "Tünel Portları: HTTP 127.0.0.1:${torState.httpTunnelPort} • SOCKS5 :${torState.socksPort} • Kill-Switch: ZORUNLU",
                        style = NeoTheme.type.mono,
                        color = colors.success
                    )
                }
            }

            NeoButton(
                onClick = onNewCircuit,
                backgroundColor = colors.secondary,
                contentColor = colors.onSecondary,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("YENİ TOR KİMLİĞİ & ÇIKIŞ IP'Sİ AL", style = NeoTheme.type.label)
            }

            NeoButton(
                onClick = onForceReconnect,
                backgroundColor = colors.elevated,
                contentColor = colors.text,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("TOR DEVRESİNİ SIFIRDAN KUR", style = NeoTheme.type.label)
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = NeoTheme.colors
    NeoCard(
        modifier = modifier,
        backgroundColor = colors.surface,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column {
            Text(label, style = NeoTheme.type.mono, color = colors.textMuted)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = NeoTheme.type.h3, color = colors.primary)
        }
    }
}

private fun formatDuration(totalSec: Long): String {
    val m = (totalSec / 60).toString().padStart(2, '0')
    val s = (totalSec % 60).toString().padStart(2, '0')
    return "$m:$s"
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return "${kb.toInt()} KB"
    val mb = kb / 1024.0
    return String.format("%.1f MB", mb)
}
