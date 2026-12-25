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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.andfast.browser.core.privacy.UrlSanitizer
import com.andfast.browser.ui.browser.BrowserUiState
import com.andfast.browser.ui.components.NeoBadge
import com.andfast.browser.ui.components.NeoButton
import com.andfast.browser.ui.components.NeoCard
import com.andfast.browser.ui.theme.NeoTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TabsSheet(
    state: BrowserUiState,
    onDismiss: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onPanicWipe: () -> Unit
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("GİZLİ SEKMELER (${state.tabs.size})", style = NeoTheme.type.h3)
                NeoBadge("YALNIZCA RAM", colors.secondary, colors.onSecondary)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                items(state.tabs, key = { it.id }) { tab ->
                    val isActive = tab.id == state.activeTabId
                    NeoCard(
                        backgroundColor = if (isActive) colors.elevated else colors.surface,
                        borderColor = if (isActive) colors.primary else colors.border,
                        contentPadding = PaddingValues(12.dp),
                        onClick = { onSelectTab(tab.id) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tab.title,
                                    style = NeoTheme.type.title,
                                    color = colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (tab.url == UrlSanitizer.HOME_URL) "about:blank (Temiz)" else tab.url,
                                    style = NeoTheme.type.mono,
                                    color = colors.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            NeoBadge(
                                text = "${tab.blockedCount}",
                                backgroundColor = colors.primary,
                                contentColor = colors.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(colors.danger)
                                    .border(1.5.dp, colors.border, RoundedCornerShape(4.dp))
                                    .clickable { onCloseTab(tab.id) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Sekmeyi Kapat",
                                    tint = colors.onSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NeoButton(
                    onClick = onNewTab,
                    backgroundColor = colors.primary,
                    contentColor = colors.onPrimary,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Yeni Gizli Sekme", style = NeoTheme.type.label)
                }
                NeoButton(
                    onClick = onPanicWipe,
                    backgroundColor = colors.danger,
                    contentColor = colors.onSecondary
                ) {
                    Icon(Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Tümünü İmha Et", style = NeoTheme.type.label)
                }
            }
        }
    }
}
