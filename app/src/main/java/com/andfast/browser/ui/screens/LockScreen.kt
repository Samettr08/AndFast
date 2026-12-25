package com.andfast.browser.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.andfast.browser.ui.components.NeoBadge
import com.andfast.browser.ui.components.NeoButton
import com.andfast.browser.ui.components.NeoCard
import com.andfast.browser.ui.theme.NeoTheme

@Composable
fun LockScreen(
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onRequestBiometric: () -> Unit,
    onEmergencyWipe: () -> Unit
) {
    val colors = NeoTheme.colors
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(biometricEnabled) {
        if (biometricEnabled) {
            onRequestBiometric()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        NeoCard(
            backgroundColor = colors.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(colors.primary, RoundedCornerShape(4.dp))
                        .border(2.dp, colors.border, RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = colors.onPrimary, modifier = Modifier.size(28.dp))
                }
                Text("ANDFAST KİLİTLİ", style = NeoTheme.type.h2, color = colors.text)
                Text("Devam etmek için PIN girin", style = NeoTheme.type.body, color = colors.textMuted)

                // PIN Dots
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val slots = maxOf(4, entered.length)
                    for (i in 0 until slots) {
                        val filled = i < entered.length
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .background(
                                    if (filled) colors.primary else colors.elevated,
                                    RoundedCornerShape(4.dp)
                                )
                                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                        )
                    }
                }

                if (!errorMsg.isNullOrBlank()) {
                    NeoBadge(errorMsg!!, colors.danger, colors.onSecondary)
                }
            }
        }

        // Tactile Neobrutalist Keypad
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { digit ->
                        NeoButton(
                            onClick = {
                                if (entered.length < 8) {
                                    entered += digit
                                    errorMsg = null
                                }
                            },
                            backgroundColor = colors.surface,
                            contentColor = colors.text,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 16.dp)
                        ) {
                            Text(digit, style = NeoTheme.type.h2)
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeoButton(
                    onClick = {
                        entered = entered.dropLast(1)
                        errorMsg = null
                    },
                    backgroundColor = colors.elevated,
                    contentColor = colors.text,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Sil")
                }
                NeoButton(
                    onClick = {
                        if (entered.length < 8) {
                            entered += "0"
                            errorMsg = null
                        }
                    },
                    backgroundColor = colors.surface,
                    contentColor = colors.text,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Text("0", style = NeoTheme.type.h2)
                }
                NeoButton(
                    onClick = {
                        if (!onVerifyPin(entered)) {
                            errorMsg = "HATALI PIN"
                            entered = ""
                        }
                    },
                    backgroundColor = colors.primary,
                    contentColor = colors.onPrimary,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 16.dp)
                ) {
                    Text("AÇ", style = NeoTheme.type.h3)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (biometricEnabled) {
                NeoButton(
                    onClick = onRequestBiometric,
                    backgroundColor = colors.secondary,
                    contentColor = colors.onSecondary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Fingerprint, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Biyometrik", style = NeoTheme.type.label)
                }
            }
            NeoButton(
                onClick = onEmergencyWipe,
                backgroundColor = colors.danger,
                contentColor = colors.onSecondary,
                modifier = Modifier.weight(1f)
            ) {
                Text("Acil İz Sil", style = NeoTheme.type.label)
            }
        }
    }
}
