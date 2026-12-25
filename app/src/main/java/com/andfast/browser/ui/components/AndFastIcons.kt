package com.andfast.browser.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.andfast.browser.R
import com.andfast.browser.ui.theme.NeoTheme

/**
 * Custom 2D Neobrutalist vector/canvas icons replacing all Unicode emojis.
 */
@Composable
fun RabbitMascotBadge(
    size: Dp = 84.dp,
    borderColor: Color = NeoTheme.colors.border,
    cornerRadius: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF0B0F17))
            .border(2.5.dp, borderColor, RoundedCornerShape(cornerRadius))
            .padding(3.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.rabbit_mascot),
            contentDescription = "AndFast Maskot",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(cornerRadius - 3.dp))
        )
    }
}

@Composable
fun NeoShieldIcon(
    fillColor: Color,
    strokeColor: Color,
    boltColor: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val shield = Path().apply {
            moveTo(w * 0.16f, h * 0.10f)
            lineTo(w * 0.84f, h * 0.10f)
            lineTo(w * 0.84f, h * 0.50f)
            cubicTo(w * 0.84f, h * 0.74f, w * 0.66f, h * 0.86f, w * 0.50f, h * 0.93f)
            cubicTo(w * 0.34f, h * 0.86f, w * 0.16f, h * 0.74f, w * 0.16f, h * 0.50f)
            close()
        }
        drawPath(shield, color = fillColor)
        drawPath(shield, color = strokeColor, style = Stroke(width = w * 0.10f, join = StrokeJoin.Round))

        val bolt = Path().apply {
            moveTo(w * 0.55f, h * 0.25f)
            lineTo(w * 0.36f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.54f)
            lineTo(w * 0.45f, h * 0.76f)
            lineTo(w * 0.65f, h * 0.46f)
            lineTo(w * 0.51f, h * 0.46f)
            close()
        }
        drawPath(bolt, color = boltColor)
    }
}

@Composable
fun NeoPanicIcon(
    tint: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Square, join = StrokeJoin.Miter)
        // Lid
        drawLine(tint, Offset(w * 0.18f, h * 0.26f), Offset(w * 0.82f, h * 0.26f), strokeWidth = w * 0.12f)
        drawRect(tint, topLeft = Offset(w * 0.38f, h * 0.12f), size = Size(w * 0.24f, h * 0.12f))
        // Body
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.24f, h * 0.32f),
            size = Size(w * 0.52f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
            style = stroke
        )
        // X shred mark inside
        drawLine(tint, Offset(w * 0.38f, h * 0.46f), Offset(w * 0.62f, h * 0.74f), strokeWidth = w * 0.10f)
        drawLine(tint, Offset(w * 0.62f, h * 0.46f), Offset(w * 0.38f, h * 0.74f), strokeWidth = w * 0.10f)
    }
}

@Composable
fun NeoKillSwitchIcon(
    tint: Color,
    accent: Color,
    modifier: Modifier = Modifier.size(26.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Bold broken circuit lightning / cut plug
        drawCircle(
            color = accent,
            radius = w * 0.44f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = w * 0.11f)
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.50f, h * 0.18f),
            end = Offset(w * 0.50f, h * 0.52f),
            strokeWidth = w * 0.14f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = accent,
            start = Offset(w * 0.22f, h * 0.78f),
            end = Offset(w * 0.78f, h * 0.22f),
            strokeWidth = w * 0.11f,
            cap = StrokeCap.Square
        )
    }
}

@Composable
fun NeoOnionNodesIcon(
    activeCount: Int,
    activeColor: Color,
    inactiveColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier.size(width = 68.dp, height = 22.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val y = h * 0.5f
        val xs = listOf(w * 0.14f, w * 0.50f, w * 0.86f)

        // Connectors
        drawLine(
            color = if (activeCount >= 2) activeColor else inactiveColor,
            start = Offset(xs[0], y),
            end = Offset(xs[1], y),
            strokeWidth = h * 0.18f
        )
        drawLine(
            color = if (activeCount >= 3) activeColor else inactiveColor,
            start = Offset(xs[1], y),
            end = Offset(xs[2], y),
            strokeWidth = h * 0.18f
        )

        xs.forEachIndexed { idx, cx ->
            val nodeColor = if (idx < activeCount) activeColor else inactiveColor
            drawCircle(color = nodeColor, radius = h * 0.34f, center = Offset(cx, y))
            drawCircle(
                color = borderColor,
                radius = h * 0.34f,
                center = Offset(cx, y),
                style = Stroke(width = h * 0.11f)
            )
        }
    }
}
