package com.nsp.linguaroots.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.config.DefaultDarkColors
import com.nsp.linguaroots.config.ThemeColors

/** Colour for correct answers (configurable as theme.light.success / theme.dark.success). */
val LocalSuccessColor = staticCompositionLocalOf { Color(0xFF2E7D32) }

/** Paint for the screen background: one colour, or a top-to-bottom gradient. */
val LocalAppBrush = staticCompositionLocalOf<Brush> { SolidColor(Color.White) }

/** The header bar that holds each section's title and the logo. */
data class HeaderStyle(val brush: Brush, val ink: Color, val isLight: Boolean)
val LocalHeaderStyle = staticCompositionLocalOf { HeaderStyle(SolidColor(Color.White), Color.Black, true) }

/**
 * The learner's own colours (Profile → Colours). Colours are ARGB ints.
 * style is "default", "solid" or "gradient" ("default"/"solid" only for the accent).
 */
data class UserColors(
    val bgStyle: String = "default",
    val bg1: Int = 0xFFFFF8F3.toInt(),
    val bg2: Int = 0xFFF3E6DC.toInt(),
    val headerStyle: String = "default",
    val header1: Int = 0xFFB5532E.toInt(),
    val header2: Int = 0xFF8A4F9E.toInt(),
    val accentStyle: String = "default",
    val accent: Int = 0xFFB5532E.toInt(),
)

fun col(hex: String, fallback: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (e: IllegalArgumentException) {
    Color(android.graphics.Color.parseColor(fallback))
}

/** Soft, rounded shapes for a calm, minimal look. */
val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val Ink = Color(0xFF111111)

/** WCAG contrast ratio between two colours (1 to 21). */
fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

/** Near-black or white: whichever stays most readable on both colours (pass one colour twice for a solid). */
fun inkFor(a: Color, b: Color = a): Color {
    val darkWorst = minOf(contrast(Ink, a), contrast(Ink, b))
    val lightWorst = minOf(contrast(Color.White, a), contrast(Color.White, b))
    return if (darkWorst >= lightWorst) Ink else Color.White
}

/** Keeps a colour if it is readable on [bg] (contrast 3+), otherwise falls back to the text colour. */
private fun readableOn(c: Color, bg: Color, fallback: Color): Color = if (contrast(c, bg) >= 3f) c else fallback

private fun gradientOrSolid(style: String, a: Int, b: Int, vertical: Boolean): Brush =
    if (style == "gradient") {
        if (vertical) Brush.verticalGradient(listOf(Color(a), Color(b))) else Brush.horizontalGradient(listOf(Color(a), Color(b)))
    } else SolidColor(Color(a))

@Composable
fun LinguaTheme(
    config: AppConfig?,
    themeMode: String,
    colors: UserColors = UserColors(),
    content: @Composable () -> Unit,
) {
    val cfg = config ?: AppConfig()
    val dark = when (themeMode) {
        "light" -> false
        "dark" -> true
        else -> isSystemInDarkTheme()
    }
    val c = if (dark) cfg.theme.dark else cfg.theme.light
    val d = if (dark) DefaultDarkColors else ThemeColors()

    val base: ColorScheme = if (dark) {
        darkColorScheme(
            primary = col(c.primary, d.primary), onPrimary = col(c.onPrimary, d.onPrimary),
            secondary = col(c.secondary, d.secondary), onSecondary = col(c.onSecondary, d.onSecondary),
            background = col(c.background, d.background), onBackground = col(c.onBackground, d.onBackground),
            surface = col(c.surface, d.surface), onSurface = col(c.onSurface, d.onSurface),
            surfaceVariant = col(c.surfaceVariant, d.surfaceVariant), onSurfaceVariant = col(c.onSurfaceVariant, d.onSurfaceVariant),
            error = col(c.error, d.error),
        )
    } else {
        lightColorScheme(
            primary = col(c.primary, d.primary), onPrimary = col(c.onPrimary, d.onPrimary),
            secondary = col(c.secondary, d.secondary), onSecondary = col(c.onSecondary, d.onSecondary),
            background = col(c.background, d.background), onBackground = col(c.onBackground, d.onBackground),
            surface = col(c.surface, d.surface), onSurface = col(c.onSurface, d.onSurface),
            surfaceVariant = col(c.surfaceVariant, d.surfaceVariant), onSurfaceVariant = col(c.onSurfaceVariant, d.onSurfaceVariant),
            error = col(c.error, d.error),
        )
    }

    val custom = cfg.features.userColours
    var scheme = base
    var appBrush: Brush = SolidColor(base.background)

    // 1. Background: every text colour is recomputed so it stays readable on the chosen colours.
    if (custom && colors.bgStyle != "default") {
        val a = Color(colors.bg1)
        val b = if (colors.bgStyle == "gradient") Color(colors.bg2) else a
        val ink = inkFor(a, b)
        val mid = lerp(a, b, 0.5f)
        val surface = lerp(mid, ink, 0.06f)
        val variant = lerp(mid, ink, 0.12f)
        val quietInk = lerp(ink, mid, 0.25f)
        scheme = scheme.copy(
            background = mid, onBackground = ink,
            surface = surface, onSurface = inkFor(surface),
            surfaceVariant = variant, onSurfaceVariant = if (contrast(quietInk, variant) >= 4.5f) quietInk else inkFor(variant),
            surfaceContainer = surface, surfaceContainerLow = surface, surfaceContainerLowest = surface,
            surfaceContainerHigh = variant, surfaceContainerHighest = variant,
            outline = lerp(ink, mid, 0.55f), outlineVariant = lerp(ink, mid, 0.8f),
            primary = readableOn(scheme.primary, mid, ink),
            secondary = readableOn(scheme.secondary, mid, ink),
        )
        scheme = scheme.copy(onPrimary = inkFor(scheme.primary), onSecondary = inkFor(scheme.secondary))
        appBrush = gradientOrSolid(colors.bgStyle, colors.bg1, colors.bg2, vertical = true)
    }

    // 2. Buttons and links.
    if (custom && colors.accentStyle == "custom") {
        val acc = Color(colors.accent)
        val p = readableOn(acc, scheme.background, scheme.onBackground)
        scheme = scheme.copy(primary = p, onPrimary = inkFor(p), secondary = p, onSecondary = inkFor(p))
    }

    // 3. Header: its own colours; its text and logo take whichever ink reads best.
    val header = if (custom && colors.headerStyle != "default") {
        val a = Color(colors.header1)
        val b = if (colors.headerStyle == "gradient") Color(colors.header2) else a
        val ink = inkFor(a, b)
        HeaderStyle(gradientOrSolid(colors.headerStyle, colors.header1, colors.header2, vertical = false), ink, ink == Ink)
    } else {
        HeaderStyle(SolidColor(scheme.background), scheme.onBackground, scheme.background.luminance() > 0.5f)
    }

    val family = when (cfg.theme.fontFamily) {
        "serif" -> FontFamily.Serif
        "sans" -> FontFamily.SansSerif
        else -> FontFamily.Default
    }
    val t = Typography()
    fun TextStyle.f() = copy(fontFamily = family)
    val typography = Typography(
        displayLarge = t.displayLarge.f(), displayMedium = t.displayMedium.f(), displaySmall = t.displaySmall.f(),
        headlineLarge = t.headlineLarge.f(), headlineMedium = t.headlineMedium.f(), headlineSmall = t.headlineSmall.f(),
        titleLarge = t.titleLarge.f(), titleMedium = t.titleMedium.f(), titleSmall = t.titleSmall.f(),
        bodyLarge = t.bodyLarge.f(), bodyMedium = t.bodyMedium.f(), bodySmall = t.bodySmall.f(),
        labelLarge = t.labelLarge.f(), labelMedium = t.labelMedium.f(), labelSmall = t.labelSmall.f(),
    )

    CompositionLocalProvider(
        LocalSuccessColor provides col(c.success, d.success),
        LocalAppBrush provides appBrush,
        LocalHeaderStyle provides header,
    ) {
        MaterialTheme(colorScheme = scheme, typography = typography, shapes = AppShapes, content = content)
    }
}
