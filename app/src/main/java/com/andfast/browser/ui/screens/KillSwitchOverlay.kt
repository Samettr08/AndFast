package com.andfast.browser.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.andfast.browser.core.network.TorState
import com.andfast.browser.ui.components.NeoBadge
import com.andfast.browser.ui.components.NeoButton
import com.andfast.browser.ui.components.NeoCard
import com.andfast.browser.ui.components.NeoKillSwitchIcon
import com.andfast.browser.ui.components.NeoPanicIcon
import com.andfast.browser.ui.components.RabbitMascotBadge
import com.andfast.browser.ui.theme.NeoTheme

/**
 * Mullvad-style Kill-Switch lock curtain.
 * Blocks 100% of browser traffic whenever Tor disconnects or device network drops.
 */
@Composable
fun KillSwitchOverlay(
    lockedState: TorState.KillSwitchLocked,
    onReconnectTor: () -> Unit,
    onPanicWipe: () -> Unit
) {
    val colors = NeoTheme.colors
    val infinite = rememberInfiniteTransition(label = "killswitch_blink")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        NeoCard(
            backgroundColor = colors.surface,
            borderColor = colors.danger,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    RabbitMascotBadge(
                        size = 76.dp,
                        borderColor = colors.danger,
                        cornerRadius = 12.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        NeoBadge(
                            text = "KILL-SWITCH DEVREDE",
                            backgroundColor = colors.danger,
                            contentColor = colors.onSecondary
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            NeoKillSwitchIcon(
                                tint = colors.text,
                                accent = colors.danger,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "İNTERNET KESİLDİ",
                                style = NeoTheme.type.h3,
                                color = colors.danger
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.elevated, RoundedCornerShape(4.dp))
                        .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                        .padding(12.dp)
                ) {
                    Text(
                        text = lockedState.reason,
                        style = NeoTheme.type.body,
                        color = colors.text
                    )
                }

                Text(
                    text = "Güvenlik gereği Tor devresi aktif değilken hiçbir siteye bağlanılmaz ve verileriniz normal internete düşmez.",
                    style = NeoTheme.type.mono,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center
                )

                if (lockedState.isAutoReconnecting) {
                    Row(
                        modifier = Modifier
                            .alpha(pulseAlpha)
                            .background(colors.primary, RoundedCornerShape(4.dp))
                            .border(1.5.dp, colors.border, RoundedCornerShape(4.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "OTOMATİK KURTARMA NABZI: TOR ARANIYOR...",
                            style = NeoTheme.type.monoBold,
                            color = colors.onPrimary
                        )
                    }
                }

                NeoButton(
                    onClick = onReconnectTor,
                    backgroundColor = colors.primary,
                    contentColor = colors.onPrimary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("TOR BAĞLANTISINI YENİDEN KUR", style = NeoTheme.type.label)
                }

                NeoButton(
                    onClick = onPanicWipe,
                    backgroundColor = colors.danger,
                    contentColor = colors.onSecondary,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    NeoPanicIcon(tint = colors.onSecondary, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("TÜM İZLERİ İMHA ET", style = NeoTheme.type.label)
                }
            }
        }
    }
}
