package com.shibma.remote.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shibma.remote.core.model.AppearanceMode
import com.shibma.remote.core.model.AppSettings
import com.shibma.remote.core.model.ButtonShapeStyle
import com.shibma.remote.core.model.ThemeStyle

@Immutable
data class RemoteVisualTokens(
    val style: ThemeStyle,
    val isDark: Boolean,
    val accent: Color,
    val onAccent: Color,
    val backgroundBase: Color,
    val ambientBlob1: Color,
    val ambientBlob2: Color,
    val ambientBlob3: Color,
    val glassFill: Color,
    val glassElevatedFill: Color,
    val rimLight: Color,
    val rimDark: Color,
    val borderWidth: Dp,
    val cardCornerRadius: Dp,
    val buttonCornerRadius: Dp,
    val dpadSize: Dp,
    val buttonHeight: Dp,
    val sectionSpacing: Dp,
    val fontFamily: FontFamily,
    val isGlass: Boolean,
    val isNothing: Boolean,
    val isCompact: Boolean,
    val buttonShape: Shape = RoundedCornerShape(18.dp),
    val dpadShape: Shape = CircleShape,
    val glassSheenTop: Color = Color.Transparent,
    val glassSheenBottom: Color = Color.Transparent,
    val reduceAnimation: Boolean = false,
    val reduceDynamicBlur: Boolean = false,
    val realTimeLiquidGlass: Boolean = true,
    val glassBetterPerformance: Boolean = false,
    val progressiveBlur: Boolean = true,
    val glassBlurRadiusDp: Float = 8.0f,
    val glassRefractionStrength: Float = 1.15f
)

val LocalRemoteVisualTokens = staticCompositionLocalOf {
    RemoteVisualTokens(
        style = ThemeStyle.LIQUID_GLASS,
        isDark = true,
        accent = Color(0xFF38BDF8),
        onAccent = Color(0xFF001E2B),
        backgroundBase = Color(0xFF070B14),
        ambientBlob1 = Color(0x5538BDF8),
        ambientBlob2 = Color(0x446366F1),
        ambientBlob3 = Color(0x33EC4899),
        glassFill = Color(0x22FFFFFF),
        glassElevatedFill = Color(0x34FFFFFF),
        rimLight = Color(0xAAFFFFFF),
        rimDark = Color(0x28FFFFFF),
        borderWidth = 1.dp,
        cardCornerRadius = 26.dp,
        buttonCornerRadius = 20.dp,
        dpadSize = 232.dp,
        buttonHeight = 52.dp,
        sectionSpacing = 14.dp,
        fontFamily = FontFamily.SansSerif,
        isGlass = true,
        isNothing = false,
        isCompact = false,
        glassSheenTop = Color(0x3DFFFFFF),
        glassSheenBottom = Color(0x0AFFFFFF)
    )
}

@Composable
fun ShibmaRemoteTheme(
    settings: AppSettings,
    content: @Composable () -> Unit
) {
    val isDark = when (settings.appearanceMode) {
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
        AppearanceMode.DARK -> true
        AppearanceMode.LIGHT -> false
    }
    val accent = Color(settings.accentColorArgb)
    val onAccent = if (accent.luminance() > 0.45f) Color(0xFF0B0F17) else Color.White

    val baseTokens = rememberTokens(settings.themeStyle, isDark, settings.amoledBlack, accent, onAccent)
    val resolvedButtonShape: Shape = when (settings.buttonShapeStyle) {
        ButtonShapeStyle.SHARP -> RoundedCornerShape(10.dp)
        ButtonShapeStyle.ROUNDED -> RoundedCornerShape(18.dp)
        ButtonShapeStyle.PILL -> CircleShape
    }
    val resolvedDpadShape: Shape = when (settings.buttonShapeStyle) {
        ButtonShapeStyle.SHARP -> RoundedCornerShape(22.dp)
        ButtonShapeStyle.ROUNDED -> RoundedCornerShape(36.dp)
        ButtonShapeStyle.PILL -> CircleShape
    }
    val resolvedCornerRadius = when (settings.buttonShapeStyle) {
        ButtonShapeStyle.SHARP -> 10.dp
        ButtonShapeStyle.ROUNDED -> 18.dp
        ButtonShapeStyle.PILL -> 28.dp
    }
    val glassAlphaScale = settings.glassIntensity.coerceIn(0.4f, 1.6f)
    val tokens = baseTokens.copy(
        buttonCornerRadius = resolvedCornerRadius,
        buttonShape = resolvedButtonShape,
        dpadShape = resolvedDpadShape,
        reduceAnimation = settings.reduceAnimation,
        reduceDynamicBlur = settings.reduceDynamicBlur,
        realTimeLiquidGlass = settings.realTimeLiquidGlass,
        glassBetterPerformance = settings.glassBetterPerformance,
        progressiveBlur = settings.progressiveBlur,
        glassBlurRadiusDp = settings.glassBlurRadiusDp.coerceIn(0f, 24f),
        glassRefractionStrength = settings.glassRefractionStrength.coerceIn(0.3f, 2.0f),
        glassFill = if (baseTokens.isGlass) {
            if (settings.reduceDynamicBlur) {
                if (isDark) Color(0xFF16181E) else Color(0xFFFFFFFF)
            } else {
                baseTokens.glassFill.copy(alpha = (baseTokens.glassFill.alpha * glassAlphaScale).coerceIn(0.06f, 0.85f))
            }
        } else {
            baseTokens.glassFill
        },
        glassElevatedFill = if (baseTokens.isGlass) {
            if (settings.reduceDynamicBlur) {
                if (isDark) Color(0xFF1F222A) else Color(0xFFF1F5F9)
            } else {
                baseTokens.glassElevatedFill.copy(
                    alpha = (baseTokens.glassElevatedFill.alpha * glassAlphaScale).coerceIn(0.10f, 0.90f)
                )
            }
        } else {
            baseTokens.glassElevatedFill
        }
    )
    val colorScheme = buildColorScheme(tokens)

    CompositionLocalProvider(
        LocalRemoteVisualTokens provides tokens,
        LocalContentColor provides colorScheme.onBackground
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}

private fun rememberTokens(
    style: ThemeStyle,
    isDark: Boolean,
    amoledBlack: Boolean,
    accent: Color,
    onAccent: Color
): RemoteVisualTokens {
    return when (style) {
        ThemeStyle.LIQUID_GLASS -> {
            if (isDark) {
                RemoteVisualTokens(
                    style = style,
                    isDark = true,
                    accent = accent,
                    onAccent = onAccent,
                    backgroundBase = if (amoledBlack) Color(0xFF000000) else Color(0xFF04060B),
                    ambientBlob1 = accent.copy(alpha = 0.42f),
                    ambientBlob2 = Color(0xFF6366F1).copy(alpha = 0.34f),
                    ambientBlob3 = Color(0xFF0EA5E9).copy(alpha = 0.28f),
                    glassFill = Color(0x360C1018),
                    glassElevatedFill = Color(0x4A101522),
                    glassSheenTop = Color(0x52FFFFFF),
                    glassSheenBottom = Color(0x18FFFFFF),
                    rimLight = Color(0xD8FFFFFF),
                    rimDark = Color(0x30FFFFFF),
                    borderWidth = 0.9.dp,
                    cardCornerRadius = 26.dp,
                    buttonCornerRadius = 22.dp,
                    dpadSize = 234.dp,
                    buttonHeight = 54.dp,
                    sectionSpacing = 14.dp,
                    fontFamily = FontFamily.SansSerif,
                    isGlass = true,
                    isNothing = false,
                    isCompact = false
                )
            } else {
                RemoteVisualTokens(
                    style = style,
                    isDark = false,
                    accent = accent,
                    onAccent = onAccent,
                    backgroundBase = Color(0xFFE7EFFD),
                    ambientBlob1 = accent.copy(alpha = 0.38f),
                    ambientBlob2 = Color(0xFF818CF8).copy(alpha = 0.38f),
                    ambientBlob3 = Color(0xFF38BDF8).copy(alpha = 0.28f),
                    glassFill = Color(0x78FFFFFF),
                    glassElevatedFill = Color(0xA4FFFFFF),
                    glassSheenTop = Color(0xD8FFFFFF),
                    glassSheenBottom = Color(0x32FFFFFF),
                    rimLight = Color(0xF5FFFFFF),
                    rimDark = Color(0x4564748B),
                    borderWidth = 1.1.dp,
                    cardCornerRadius = 28.dp,
                    buttonCornerRadius = 22.dp,
                    dpadSize = 234.dp,
                    buttonHeight = 54.dp,
                    sectionSpacing = 14.dp,
                    fontFamily = FontFamily.SansSerif,
                    isGlass = true,
                    isNothing = false,
                    isCompact = false
                )
            }
        }

        ThemeStyle.NOTHING -> {
            if (isDark) {
                RemoteVisualTokens(
                    style = style,
                    isDark = true,
                    accent = accent,
                    onAccent = onAccent,
                    backgroundBase = Color(0xFF000000),
                    ambientBlob1 = Color.Transparent,
                    ambientBlob2 = Color.Transparent,
                    ambientBlob3 = Color.Transparent,
                    glassFill = Color(0xFF0E0E10),
                    glassElevatedFill = Color(0xFF18181B),
                    rimLight = Color(0xFF323236),
                    rimDark = Color(0xFF222226),
                    borderWidth = 1.dp,
                    cardCornerRadius = 18.dp,
                    buttonCornerRadius = 14.dp,
                    dpadSize = 224.dp,
                    buttonHeight = 52.dp,
                    sectionSpacing = 12.dp,
                    fontFamily = FontFamily.Monospace,
                    isGlass = false,
                    isNothing = true,
                    isCompact = false
                )
            } else {
                RemoteVisualTokens(
                    style = style,
                    isDark = false,
                    accent = accent,
                    onAccent = onAccent,
                    backgroundBase = Color(0xFFF4F4F0),
                    ambientBlob1 = Color.Transparent,
                    ambientBlob2 = Color.Transparent,
                    ambientBlob3 = Color.Transparent,
                    glassFill = Color(0xFFFFFFFF),
                    glassElevatedFill = Color(0xFFE9E9E3),
                    rimLight = Color(0xFFCECEC7),
                    rimDark = Color(0xFFB5B5AE),
                    borderWidth = 1.dp,
                    cardCornerRadius = 18.dp,
                    buttonCornerRadius = 14.dp,
                    dpadSize = 224.dp,
                    buttonHeight = 52.dp,
                    sectionSpacing = 12.dp,
                    fontFamily = FontFamily.Monospace,
                    isGlass = false,
                    isNothing = true,
                    isCompact = false
                )
            }
        }

        ThemeStyle.COMPACT -> {
            if (isDark) {
                RemoteVisualTokens(
                    style = style,
                    isDark = true,
                    accent = accent,
                    onAccent = onAccent,
                    backgroundBase = if (amoledBlack) Color(0xFF000000) else Color(0xFF0F131A),
                    ambientBlob1 = Color.Transparent,
                    ambientBlob2 = Color.Transparent,
                    ambientBlob3 = Color.Transparent,
                    glassFill = Color(0xFF1B212C),
                    glassElevatedFill = Color(0xFF252D3B),
                    rimLight = Color(0x33FFFFFF),
                    rimDark = Color(0x1AFFFFFF),
                    borderWidth = 0.75.dp,
                    cardCornerRadius = 16.dp,
                    buttonCornerRadius = 12.dp,
                    dpadSize = 182.dp,
                    buttonHeight = 42.dp,
                    sectionSpacing = 8.dp,
                    fontFamily = FontFamily.SansSerif,
                    isGlass = false,
                    isNothing = false,
                    isCompact = true
                )
            } else {
                RemoteVisualTokens(
                    style = style,
                    isDark = false,
                    accent = accent,
                    onAccent = onAccent,
                    backgroundBase = Color(0xFFF3F6FA),
                    ambientBlob1 = Color.Transparent,
                    ambientBlob2 = Color.Transparent,
                    ambientBlob3 = Color.Transparent,
                    glassFill = Color(0xFFFFFFFF),
                    glassElevatedFill = Color(0xFFE5EAF2),
                    rimLight = Color(0xFFCBD5E1),
                    rimDark = Color(0xFFCBD5E1),
                    borderWidth = 0.75.dp,
                    cardCornerRadius = 16.dp,
                    buttonCornerRadius = 12.dp,
                    dpadSize = 182.dp,
                    buttonHeight = 42.dp,
                    sectionSpacing = 8.dp,
                    fontFamily = FontFamily.SansSerif,
                    isGlass = false,
                    isNothing = false,
                    isCompact = true
                )
            }
        }

        ThemeStyle.CLASSIC -> {
            if (isDark) {
                RemoteVisualTokens(
                    style = style,
                    isDark = true,
                    accent = accent,
                    onAccent = onAccent,
                    backgroundBase = if (amoledBlack) Color(0xFF000000) else Color(0xFF11141B),
                    ambientBlob1 = Color.Transparent,
                    ambientBlob2 = Color.Transparent,
                    ambientBlob3 = Color.Transparent,
                    glassFill = Color(0xFF1D222D),
                    glassElevatedFill = Color(0xFF272E3D),
                    rimLight = Color(0x28FFFFFF),
                    rimDark = Color(0x14FFFFFF),
                    borderWidth = 0.75.dp,
                    cardCornerRadius = 22.dp,
                    buttonCornerRadius = 16.dp,
                    dpadSize = 226.dp,
                    buttonHeight = 52.dp,
                    sectionSpacing = 14.dp,
                    fontFamily = FontFamily.SansSerif,
                    isGlass = false,
                    isNothing = false,
                    isCompact = false
                )
            } else {
                RemoteVisualTokens(
                    style = style,
                    isDark = false,
                    accent = accent,
                    onAccent = onAccent,
                    backgroundBase = Color(0xFFF7F8FC),
                    ambientBlob1 = Color.Transparent,
                    ambientBlob2 = Color.Transparent,
                    ambientBlob3 = Color.Transparent,
                    glassFill = Color(0xFFFFFFFF),
                    glassElevatedFill = Color(0xFFEBEEF5),
                    rimLight = Color(0xFFD5DCE8),
                    rimDark = Color(0xFFD5DCE8),
                    borderWidth = 0.75.dp,
                    cardCornerRadius = 22.dp,
                    buttonCornerRadius = 16.dp,
                    dpadSize = 226.dp,
                    buttonHeight = 52.dp,
                    sectionSpacing = 14.dp,
                    fontFamily = FontFamily.SansSerif,
                    isGlass = false,
                    isNothing = false,
                    isCompact = false
                )
            }
        }
    }
}

private fun buildColorScheme(tokens: RemoteVisualTokens): ColorScheme {
    return if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accent.copy(alpha = 0.24f),
            onPrimaryContainer = Color.White,
            secondaryContainer = tokens.glassElevatedFill,
            onSecondaryContainer = Color.White,
            background = tokens.backgroundBase,
            onBackground = Color(0xFFF8FAFC),
            surface = tokens.backgroundBase,
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = tokens.glassFill,
            onSurfaceVariant = Color(0xFFD0DAE8),
            outline = tokens.rimLight
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            primaryContainer = tokens.accent.copy(alpha = 0.18f),
            onPrimaryContainer = Color(0xFF0F172A),
            secondaryContainer = tokens.glassElevatedFill,
            onSecondaryContainer = Color(0xFF0F172A),
            background = tokens.backgroundBase,
            onBackground = Color(0xFF0F172A),
            surface = tokens.backgroundBase,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = tokens.glassFill,
            onSurfaceVariant = Color(0xFF475569),
            outline = tokens.rimDark
        )
    }
}
