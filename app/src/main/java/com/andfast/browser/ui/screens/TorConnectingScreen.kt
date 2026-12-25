package com.andfast.browser.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.andfast.browser.core.network.TorState
import com.andfast.browser.ui.components.NeoBadge
import com.andfast.browser.ui.components.NeoCard
import com.andfast.browser.ui.components.NeoOnionNodesIcon
import com.andfast.browser.ui.components.RabbitMascotBadge
import com.andfast.browser.ui.theme.NeoTheme

/**
 * Animated Neobrutalist startup gate shown until Tor reaches 100% Connected.
 * Guarantees zero clearnet leaks at launch.
 */
@Composable
fun TorConnectingScreen(
    connecting: TorState.Connecting
) {
    val colors = NeoTheme.colors
    val infinite = rememberInfiniteTransition(label = "tor_boot_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 0.97f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mascot_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Animated 2D Mullvad-style Rabbit Mascot
        Box(
            modifier = Modifier
                .scale(pulseScale)
                .background(colors.secondary, RoundedCornerShape(20.dp))
                .border(3.dp, colors.border, RoundedCornerShape(20.dp))
                .padding(8.dp)
        ) {
            RabbitMascotBadge(
                size = 136.dp,
                borderColor = colors.primary,
                cornerRadius = 14.dp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        NeoCard(
            backgroundColor = colors.surface,
            contentPadding = PaddingValues(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    NeoBadge(
                        text = "TOR AĞI ZORUNLU",
                        backgroundColor = colors.primary,
                        contentColor = colors.onPrimary
                    )
                    NeoBadge(
                        text = "SIFIR SIZINTI",
                        backgroundColor = colors.secondary,
                        contentColor = colors.onSecondary
                    )
                }

                Text(
                    text = "Tor Ağına Bağlanılıyor, Bekleyin...",
                    style = NeoTheme.type.h3,
                    color = colors.text,
                    textAlign = TextAlign.Center
                )

                // 3-Hop Animated Onion Circuit Diagram
                NeoOnionNodesIcon(
                    activeCount = connecting.phaseIndex,
                    activeColor = colors.primary,
                    inactiveColor = colors.elevated,
                    borderColor = colors.border,
                    modifier = Modifier.size(width = 160.dp, height = 34.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CircuitStepTag("1. GİRİŞ", connecting.phaseIndex >= 1)
                    CircuitStepTag("2. ORTA RÖLE", connecting.phaseIndex >= 2)
                    CircuitStepTag("3. ÇIKIŞ", connecting.phaseIndex >= 3)
                }

                LinearProgressIndicator(
                    progress = { (connecting.progress.coerceIn(2, 100)) / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .border(2.dp, colors.border, RoundedCornerShape(3.dp)),
                    color = colors.primary,
                    trackColor = colors.elevated
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = connecting.summary,
                        style = NeoTheme.type.mono,
                        color = colors.textMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    NeoBadge(
                        text = "%${connecting.progress}",
                        backgroundColor = colors.success,
                        contentColor = colors.onSecondary
                    )
                }

                Text(
                    text = "3 katmanlı şifreli devre kurulana kadar hiçbir veri çıkışı yapılmaz.",
                    style = NeoTheme.type.label,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun CircuitStepTag(label: String, active: Boolean) {
    val colors = NeoTheme.colors
    Text(
        text = label,
        style = NeoTheme.type.monoBold,
        color = if (active) colors.primary else colors.textMuted
    )
}
