package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.example.data.model.ClubDesignConfig
import com.example.data.model.DesignTypographyStyle

val LocalClubDesignConfig = staticCompositionLocalOf { ClubDesignConfig() }

private fun parseHexColor(hex: String, fallback: Color): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (_: Exception) {
        fallback
    }
}

private fun contrastingOnColor(background: Color): Color {
    return if (ColorUtils.calculateLuminance(background.toArgb()) > 0.45) {
        PitchBlack
    } else {
        PureWhite
    }
}

private fun shiftSurface(base: Color, towardWhite: Boolean, amount: Float): Color {
    val target = if (towardWhite) PureWhite else PitchBlack
    return Color(
        red = base.red + (target.red - base.red) * amount,
        green = base.green + (target.green - base.green) * amount,
        blue = base.blue + (target.blue - base.blue) * amount,
        alpha = 1f
    )
}

private fun buildDynamicDarkColorScheme(config: ClubDesignConfig) = run {
    val primary = parseHexColor(config.primaryColorHex, VibrantPitch)
    val secondary = parseHexColor(config.secondaryColorHex, ClubEmerald)
    val accent = parseHexColor(config.accentColorHex, VictoryGold)
    val bg = parseHexColor(config.darkBackgroundHex, PitchBlack)
    val surface = parseHexColor(config.darkSurfaceHex, ObsidianSurface)
    val surfaceVariant = shiftSurface(surface, towardWhite = true, amount = 0.06f)
    val surfaceElevated = shiftSurface(surface, towardWhite = true, amount = 0.12f)
    val primaryContainer = shiftSurface(secondary, towardWhite = false, amount = 0.45f)

    darkColorScheme(
        primary = primary,
        onPrimary = contrastingOnColor(primary),
        primaryContainer = primaryContainer,
        onPrimaryContainer = shiftSurface(primary, towardWhite = true, amount = 0.75f),
        secondary = secondary,
        onSecondary = contrastingOnColor(secondary),
        secondaryContainer = surfaceElevated,
        onSecondaryContainer = CrispIvory,
        tertiary = accent,
        onTertiary = contrastingOnColor(accent),
        background = bg,
        onBackground = contrastingOnColor(bg),
        surface = surface,
        onSurface = contrastingOnColor(surface),
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = MistSilver,
        surfaceContainerLowest = bg,
        surfaceContainerLow = surface,
        surfaceContainer = surfaceVariant,
        surfaceContainerHigh = surfaceElevated,
        outline = shiftSurface(primary, towardWhite = false, amount = 0.55f),
        outlineVariant = primaryContainer,
        error = MatchLiveRed,
        onError = PureWhite
    )
}

private fun buildDynamicLightColorScheme(config: ClubDesignConfig) = run {
    val rawPrimary = parseHexColor(config.primaryColorHex, ClubEmerald)
    val secondary = parseHexColor(config.secondaryColorHex, PitchGreen)
    // In light mode, prefer deeper secondary if primary is super bright for strong contrast
    val primary = if (ColorUtils.calculateLuminance(rawPrimary.toArgb()) > 0.6) secondary else rawPrimary
    val accent = parseHexColor(config.accentColorHex, VictoryGold)
    val bg = parseHexColor(config.lightBackgroundHex, LightPitchBackground)
    val surface = parseHexColor(config.lightSurfaceHex, LightCardSurface)
    val surfaceVariant = shiftSurface(bg, towardWhite = false, amount = 0.04f)
    val primaryContainer = shiftSurface(primary, towardWhite = true, amount = 0.84f)

    lightColorScheme(
        primary = primary,
        onPrimary = contrastingOnColor(primary),
        primaryContainer = primaryContainer,
        onPrimaryContainer = shiftSurface(primary, towardWhite = false, amount = 0.55f),
        secondary = secondary,
        onSecondary = contrastingOnColor(secondary),
        secondaryContainer = surfaceVariant,
        onSecondaryContainer = LightTextPrimary,
        tertiary = accent,
        onTertiary = contrastingOnColor(accent),
        background = bg,
        onBackground = contrastingOnColor(bg),
        surface = surface,
        onSurface = contrastingOnColor(surface),
        surfaceVariant = surfaceVariant,
        onSurfaceVariant = LightTextSecondary,
        surfaceContainerLowest = surface,
        surfaceContainerLow = bg,
        surfaceContainer = surfaceVariant,
        surfaceContainerHigh = shiftSurface(bg, towardWhite = false, amount = 0.1f),
        outline = shiftSurface(bg, towardWhite = false, amount = 0.25f),
        outlineVariant = shiftSurface(bg, towardWhite = false, amount = 0.14f),
        error = MatchLiveRed,
        onError = PureWhite
    )
}

private fun buildTypographyForStyle(style: DesignTypographyStyle): Typography {
    return when (style) {
        DesignTypographyStyle.ATHLETIC -> ClubTypography
        DesignTypographyStyle.MODERN -> ClubTypography.copy(
            displayLarge = ClubTypography.displayLarge.copy(fontFamily = BodyFontFamily),
            displayMedium = ClubTypography.displayMedium.copy(fontFamily = BodyFontFamily),
            headlineLarge = ClubTypography.headlineLarge.copy(fontFamily = BodyFontFamily),
            headlineMedium = ClubTypography.headlineMedium.copy(fontFamily = BodyFontFamily)
        )
        DesignTypographyStyle.TECH_MONO -> ClubTypography.copy(
            displayLarge = ClubTypography.displayLarge.copy(fontFamily = MonoFontFamily),
            displayMedium = ClubTypography.displayMedium.copy(fontFamily = MonoFontFamily),
            headlineLarge = ClubTypography.headlineLarge.copy(fontFamily = MonoFontFamily),
            headlineMedium = ClubTypography.headlineMedium.copy(fontFamily = MonoFontFamily),
            labelLarge = ClubTypography.labelLarge.copy(fontFamily = MonoFontFamily),
            labelMedium = ClubTypography.labelMedium.copy(fontFamily = MonoFontFamily)
        )
    }
}

private fun buildShapesForRadius(radiusDp: Long): Shapes {
    val r = radiusDp.coerceIn(4L, 32L).toFloat()
    return Shapes(
        small = RoundedCornerShape((r * 0.5f).dp),
        medium = RoundedCornerShape((r * 0.8f).dp),
        large = RoundedCornerShape(r.dp),
        extraLarge = RoundedCornerShape((r * 1.35f).coerceAtMost(36f).dp)
    )
}

@Composable
fun SDYCTheme(
    darkTheme: Boolean = true,
    designConfig: ClubDesignConfig = ClubDesignConfig(),
    content: @Composable () -> Unit
) {
    val cleanConfig = remember(designConfig) { designConfig.sanitized() }
    val effectiveDark = cleanConfig.forceDarkMode ?: darkTheme
    val colorScheme = remember(cleanConfig, effectiveDark) {
        if (effectiveDark) buildDynamicDarkColorScheme(cleanConfig) else buildDynamicLightColorScheme(cleanConfig)
    }
    val shapes = remember(cleanConfig.cardCornerRadiusDp) {
        buildShapesForRadius(cleanConfig.cardCornerRadiusDp)
    }
    val typography = remember(cleanConfig.typographyStyle) {
        buildTypographyForStyle(DesignTypographyStyle.fromRaw(cleanConfig.typographyStyle))
    }

    CompositionLocalProvider(LocalClubDesignConfig provides cleanConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}
