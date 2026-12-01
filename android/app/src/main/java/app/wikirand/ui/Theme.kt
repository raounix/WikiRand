package app.wikirand.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Fluent 2 design tokens: the neutral ramp, a brand ramp built from WikiRand's indigo,
 * the type ramp, corner radii, shadows and motion curves.
 * https://fluent2.microsoft.design/
 */
@Immutable
data class FluentColors(
    val dark: Boolean,
    // Neutral backgrounds
    val canvas: Color,          // the app background behind cards
    val bg1: Color,             // cards, sheets, bars
    val bg1Hover: Color,
    val bg1Pressed: Color,
    val bg2: Color,
    val bg3: Color,
    val subtleHover: Color,
    val subtlePressed: Color,
    // Neutral foregrounds
    val fg1: Color,
    val fg2: Color,
    val fg3: Color,
    val fg4: Color,
    val fgDisabled: Color,
    val bgDisabled: Color,
    // Strokes
    val stroke1: Color,
    val stroke2: Color,
    val strokeAccessible: Color,
    val divider: Color,
    // Brand
    val brandBg: Color,
    val brandBgPressed: Color,
    val brandBg2: Color,        // tinted surface (selected chips, tags)
    val brandFg1: Color,        // brand text / icons on neutral surfaces
    val brandFg2: Color,        // brand text on brandBg2
    val brandStroke: Color,
    val onBrand: Color,
    val brandGradient: List<Color>,
    // Status
    val danger: Color,
    val dangerBg: Color,
    val skeleton: Color,
    val skeletonShine: Color,
    val shadowAmbient: Color,
    val shadowKey: Color,
)

val LightColors = FluentColors(
    dark = false,
    canvas = Color(0xFFF5F5F5), bg1 = Color(0xFFFFFFFF), bg1Hover = Color(0xFFF5F5F5), bg1Pressed = Color(0xFFE0E0E0),
    bg2 = Color(0xFFFAFAFA), bg3 = Color(0xFFF0F0F0),
    subtleHover = Color(0xFFF5F5F5), subtlePressed = Color(0xFFE0E0E0),
    fg1 = Color(0xFF242424), fg2 = Color(0xFF424242), fg3 = Color(0xFF616161), fg4 = Color(0xFF707070),
    fgDisabled = Color(0xFFBDBDBD), bgDisabled = Color(0xFFF0F0F0),
    stroke1 = Color(0xFFD1D1D1), stroke2 = Color(0xFFE0E0E0), strokeAccessible = Color(0xFF616161), divider = Color(0xFFEBEBEB),
    brandBg = Color(0xFF5B4FE6), brandBgPressed = Color(0xFF4436C9), brandBg2 = Color(0xFFEEECFD),
    brandFg1 = Color(0xFF4F43DA), brandFg2 = Color(0xFF3B2FB8), brandStroke = Color(0xFF5B4FE6), onBrand = Color.White,
    brandGradient = listOf(Color(0xFF5B4FE6), Color(0xFF8B5CF6)),
    danger = Color(0xFFC50F1F), dangerBg = Color(0xFFFDF3F4),
    skeleton = Color(0xFFEBEBEB), skeletonShine = Color(0xFFF7F7F7),
    shadowAmbient = Color(0x1F000000), shadowKey = Color(0x24000000),
)

val DarkColors = FluentColors(
    dark = true,
    canvas = Color(0xFF141414), bg1 = Color(0xFF1F1F1F), bg1Hover = Color(0xFF2E2E2E), bg1Pressed = Color(0xFF141414),
    bg2 = Color(0xFF292929), bg3 = Color(0xFF333333),
    subtleHover = Color(0xFF383838), subtlePressed = Color(0xFF2E2E2E),
    fg1 = Color(0xFFFFFFFF), fg2 = Color(0xFFD6D6D6), fg3 = Color(0xFFADADAD), fg4 = Color(0xFF999999),
    fgDisabled = Color(0xFF5C5C5C), bgDisabled = Color(0xFF141414),
    stroke1 = Color(0xFF666666), stroke2 = Color(0xFF3D3D3D), strokeAccessible = Color(0xFFADADAD), divider = Color(0xFF2E2E2E),
    brandBg = Color(0xFF6A5FF0), brandBgPressed = Color(0xFF5346DD), brandBg2 = Color(0xFF26214D),
    brandFg1 = Color(0xFFA9A1FF), brandFg2 = Color(0xFFC9C3FF), brandStroke = Color(0xFF8E85FA), onBrand = Color.White,
    brandGradient = listOf(Color(0xFF6A5FF0), Color(0xFF9B6CFA)),
    danger = Color(0xFFDC626D), dangerBg = Color(0xFF3B1418),
    skeleton = Color(0xFF2B2B2B), skeletonShine = Color(0xFF3A3A3A),
    shadowAmbient = Color(0x3D000000), shadowKey = Color(0x47000000),
)

/** Fluent 2 type ramp (Segoe's metrics; Android's system sans stands in for Segoe UI). */
object FluentType {
    val caption2 = TextStyle(fontSize = 10.sp, lineHeight = 14.sp)
    val caption1 = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
    val caption1Strong = caption1.copy(fontWeight = FontWeight.SemiBold)
    val body1 = TextStyle(fontSize = 14.sp, lineHeight = 20.sp)
    val body1Strong = body1.copy(fontWeight = FontWeight.SemiBold)
    val body2 = TextStyle(fontSize = 16.sp, lineHeight = 22.sp)
    val reading = TextStyle(fontSize = 16.sp, lineHeight = 27.sp) // long-form article text
    val subtitle2 = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
    val subtitle1 = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold)
    val title3 = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold)
    val title2 = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold)
}

object FluentShape {
    val small = RoundedCornerShape(2.dp)
    val medium = RoundedCornerShape(4.dp)
    val large = RoundedCornerShape(8.dp)
    val xLarge = RoundedCornerShape(12.dp)
    val xxLarge = RoundedCornerShape(16.dp)
    val circular = RoundedCornerShape(50)
}

object FluentMotion {
    const val FASTER = 100
    const val FAST = 150
    const val NORMAL = 200
    const val GENTLE = 250
    const val SLOW = 300
    const val SLOWER = 400
    val decelerateMid = CubicBezierEasing(0f, 0f, 0f, 1f)
    val accelerateMid = CubicBezierEasing(1f, 0f, 1f, 1f)
    val easyEase = CubicBezierEasing(0.33f, 0f, 0.67f, 1f)
}

val LocalFluent = staticCompositionLocalOf { LightColors }

object Fluent {
    val colors: FluentColors @Composable get() = LocalFluent.current
}

@Composable
fun FluentTheme(theme: String, content: @Composable () -> Unit) {
    val dark = when (theme) { "light" -> false; "dark" -> true; else -> isSystemInDarkTheme() }
    val c = if (dark) DarkColors else LightColors
    // Material components we still use (text fields, ripples, sheets) take Fluent colours too.
    val scheme = if (dark) {
        darkColorScheme(
            primary = c.brandBg, onPrimary = c.onBrand, primaryContainer = c.brandBg2, onPrimaryContainer = c.brandFg2,
            background = c.canvas, surface = c.bg1, onSurface = c.fg1, onSurfaceVariant = c.fg3,
            surfaceVariant = c.bg2, outline = c.stroke1, outlineVariant = c.stroke2, error = c.danger,
            surfaceContainerLow = c.bg1, surfaceContainer = c.bg1, surfaceContainerHigh = c.bg2,
        )
    } else {
        lightColorScheme(
            primary = c.brandBg, onPrimary = c.onBrand, primaryContainer = c.brandBg2, onPrimaryContainer = c.brandFg2,
            background = c.canvas, surface = c.bg1, onSurface = c.fg1, onSurfaceVariant = c.fg3,
            surfaceVariant = c.bg2, outline = c.stroke1, outlineVariant = c.stroke2, error = c.danger,
            surfaceContainerLow = c.bg1, surfaceContainer = c.bg1, surfaceContainerHigh = c.bg2,
        )
    }
    CompositionLocalProvider(LocalFluent provides c) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}
