package com.andfast.browser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.andfast.browser.ui.theme.NeoTheme

/**
 * Core Neobrutalist surface with bold 2dp border and crisp hard offset shadow (zero blur).
 */
@Composable
fun NeoCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = NeoTheme.colors.surface,
    borderColor: Color = NeoTheme.colors.border,
    shadowColor: Color = NeoTheme.colors.shadow,
    shadowOffset: Dp = NeoTheme.spacing.shadowOffset,
    cornerRadius: Dp = NeoTheme.spacing.radiusMd,
    contentPadding: PaddingValues = PaddingValues(NeoTheme.spacing.lg),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shift = if (onClick != null && isPressed) (shadowOffset / 2) else 0.dp

    Box(modifier = modifier.padding(end = shadowOffset, bottom = shadowOffset)) {
        // Hard offset shadow layer
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(shadowColor, shape)
                .border(NeoTheme.spacing.borderWidth, borderColor, shape)
        )
        // Foreground card
        Box(
            modifier = Modifier
                .offset(x = shift, y = shift)
                .clip(shape)
                .background(backgroundColor, shape)
                .border(NeoTheme.spacing.borderWidth, borderColor, shape)
                .then(
                    if (onClick != null) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            role = Role.Button,
                            onClick = onClick
                        )
                    } else {
                        Modifier
                    }
                )
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun NeoButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = NeoTheme.colors.primary,
    contentColor: Color = NeoTheme.colors.onPrimary,
    borderColor: Color = NeoTheme.colors.border,
    shadowOffset: Dp = 3.dp,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val shape = RoundedCornerShape(NeoTheme.spacing.radiusSm)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val shift = if (enabled && isPressed) 2.dp else 0.dp
    val bg = if (enabled) backgroundColor else NeoTheme.colors.elevated
    val fg = if (enabled) contentColor else NeoTheme.colors.textMuted

    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .offset(x = shadowOffset, y = shadowOffset)
                .background(NeoTheme.colors.shadow, shape)
        )
        Row(
            modifier = Modifier
                .offset(x = shift, y = shift)
                .defaultMinSize(minHeight = 44.dp)
                .clip(shape)
                .background(bg, shape)
                .border(NeoTheme.spacing.borderWidth, borderColor, shape)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    role = Role.Button,
                    onClick = onClick
                )
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.material3.LocalContentColor provides fg
            ) {
                content()
            }
        }
    }
}

@Composable
fun NeoBadge(
    text: String,
    backgroundColor: Color = NeoTheme.colors.primary,
    contentColor: Color = NeoTheme.colors.onPrimary,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(NeoTheme.spacing.radiusSm)
    Box(
        modifier = modifier
            .clip(shape)
            .background(backgroundColor, shape)
            .border(1.5.dp, NeoTheme.colors.border, shape)
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier
            )
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = NeoTheme.type.monoBold,
            color = contentColor,
            maxLines = 1
        )
    }
}

@Composable
fun NeoSwitchRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = NeoTheme.colors
    val shape = RoundedCornerShape(NeoTheme.spacing.radiusSm)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.elevated, shape)
            .border(1.5.dp, colors.border, shape)
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp)
        ) {
            Text(text = title, style = NeoTheme.type.body, color = colors.text)
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = NeoTheme.type.mono,
                    color = colors.textMuted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        // Chunky Neobrutalist toggle box
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 28.dp)
                .background(
                    if (checked) colors.success else colors.surface,
                    RoundedCornerShape(4.dp)
                )
                .border(2.dp, colors.border, RoundedCornerShape(4.dp))
                .padding(3.dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(
                        if (checked) colors.primary else colors.textMuted,
                        RoundedCornerShape(2.dp)
                    )
                    .border(1.5.dp, colors.border, RoundedCornerShape(2.dp))
            )
        }
    }
}
