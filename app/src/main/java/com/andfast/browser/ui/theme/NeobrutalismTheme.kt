package com.andfast.browser.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.andfast.browser.R
import com.andfast.browser.core.model.ThemeMode

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
    Font(R.font.inter_black, FontWeight.Black)
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold)
)

/**
 * Tokens strictly aligned with bergside/awesome-design-skills -> skills/neobrutalism
 * Primary=#FDC800, Secondary=#432DD7, Success=#16A34A, Warning=#D97706, Danger=#DC2626
 * Surface=#FBFBF9 (light) / Stealth Dark #0B0F17, Text=#1C293C / #FBFBF9
 */
@Immutable
data class NeoColors(
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
    val background: Color,
    val surface: Color,
    val elevated: Color,
    val text: Color,
    val textMuted: Color,
    val border: Color,
    val shadow: Color,
    val isDark: Boolean
)

val OfficialLightNeoColors = NeoColors(
    primary = Color(0xFFFDC800),
    onPrimary = Color(0xFF1C293C),
    secondary = Color(0xFF432DD7),
    onSecondary = Color(0xFFFBFBF9),
    success = Color(0xFF16A34A),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626),
    background = Color(0xFFFBFBF9),
    surface = Color(0xFFFFFFFF),
    elevated = Color(0xFFF1EFE8),
    text = Color(0xFF1C293C),
    textMuted = Color(0xFF475569),
    border = Color(0xFF1C293C),
    shadow = Color(0xFF1C293C),
    isDark = false
)

val StealthDarkNeoColors = NeoColors(
    primary = Color(0xFFFDC800),
    onPrimary = Color(0xFF1C293C),
    secondary = Color(0xFF432DD7),
    onSecondary = Color(0xFFFBFBF9),
    success = Color(0xFF16A34A),
    warning = Color(0xFFD97706),
    danger = Color(0xFFDC2626),
    background = Color(0xFF0B0F17),
    surface = Color(0xFF141B29),
    elevated = Color(0xFF1D273B),
    text = Color(0xFFFBFBF9),
    textMuted = Color(0xFF94A3B8),
    border = Color(0xFFE2E8F0),
    shadow = Color(0xFF000000),
    isDark = true
)

@Immutable
data class NeoSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val radiusSm: Dp = 4.dp,
    val radiusMd: Dp = 8.dp,
    val borderWidth: Dp = 2.dp,
    val shadowOffset: Dp = 4.dp
)

@Immutable
data class NeoTypography(
    val h1: TextStyle = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Black,
        fontSize = 35.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    val h2: TextStyle = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 27.sp,
        lineHeight = 32.sp
    ),
    val h3: TextStyle = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 26.sp
    ),
    val title: TextStyle = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 17.sp,
        lineHeight = 22.sp
    ),
    val body: TextStyle = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    val label: TextStyle = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp
    ),
    val mono: TextStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    val monoBold: TextStyle = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp
    )
)

val LocalNeoColors = staticCompositionLocalOf { StealthDarkNeoColors }
val LocalNeoSpacing = staticCompositionLocalOf { NeoSpacing() }
val LocalNeoTypography = staticCompositionLocalOf { NeoTypography() }

object NeoTheme {
    val colors: NeoColors @Composable get() = LocalNeoColors.current
    val spacing: NeoSpacing @Composable get() = LocalNeoSpacing.current
    val type: NeoTypography @Composable get() = LocalNeoTypography.current
}

@Composable
fun AndFastTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val colors = when (themeMode) {
        ThemeMode.STEALTH_DARK -> StealthDarkNeoColors
        ThemeMode.NEOBRUTAL_LIGHT -> OfficialLightNeoColors
    }
    CompositionLocalProvider(
        LocalNeoColors provides colors,
        LocalNeoSpacing provides NeoSpacing(),
        LocalNeoTypography provides NeoTypography(),
        content = content
    )
}
