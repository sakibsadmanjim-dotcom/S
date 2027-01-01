package com.example.ui.theme

import android.app.Activity
import android.provider.Settings
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class TradifyExtendedColors(
    val profit: Color,
    val profitContainer: Color,
    val loss: Color,
    val lossContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val cardTop: Color,
    val cardBottom: Color,
    val cardElevated: Color,
    val cardBorder: Color,
    val divider: Color,
    val mutedText: Color,
    val dimText: Color,
    val isDark: Boolean
)

private val DarkExtendedColors = TradifyExtendedColors(
    profit = EmeraldAccent,
    profitContainer = EmeraldMutedBg,
    loss = LossMutedRed,
    lossContainer = LossMutedBg,
    info = SteelNeutral,
    infoContainer = SteelMutedBg,
    warning = BrassWarning,
    warningContainer = BrassMutedBg,
    cardTop = CharcoalSurface,
    cardBottom = CharcoalSurface,
    cardElevated = CharcoalElevated,
    cardBorder = CharcoalHairline,
    divider = CharcoalHairlineSoft,
    mutedText = SoftGray,
    dimText = MutedGray,
    isDark = true
)

private val LightExtendedColors = TradifyExtendedColors(
    profit = EmeraldLight,
    profitContainer = EmeraldLightBg,
    loss = LossLight,
    lossContainer = LossLightBg,
    info = SteelLight,
    infoContainer = SteelLightBg,
    warning = BrassLight,
    warningContainer = BrassLightBg,
    cardTop = StoneSurface,
    cardBottom = StoneSurface,
    cardElevated = StoneElevated,
    cardBorder = StoneHairline,
    divider = StoneHairline,
    mutedText = InkSecondary,
    dimText = Color(0xFF8B909A),
    isDark = false
)

val LocalTradifyColors = staticCompositionLocalOf { DarkExtendedColors }
val LocalReducedMotion = staticCompositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldAccent,
    onPrimary = Color(0xFF071A12),
    primaryContainer = EmeraldMutedBg,
    onPrimaryContainer = EmeraldAccent,
    secondary = SteelNeutral,
    onSecondary = CharcoalBg,
    secondaryContainer = SteelMutedBg,
    onSecondaryContainer = WarmWhite,
    tertiary = BrassWarning,
    onTertiary = CharcoalBg,
    tertiaryContainer = BrassMutedBg,
    onTertiaryContainer = BrassWarning,
    background = CharcoalBg,
    onBackground = WarmWhite,
    surface = CharcoalSurface,
    onSurface = WarmWhite,
    surfaceVariant = CharcoalElevated,
    onSurfaceVariant = SoftGray,
    outline = CharcoalHairline,
    outlineVariant = CharcoalHairlineSoft,
    error = LossMutedRed,
    onError = Color.White,
    errorContainer = LossMutedBg,
    onErrorContainer = LossMutedRed
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldLight,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightBg,
    onPrimaryContainer = Color(0xFF0D4D33),
    secondary = SteelLight,
    onSecondary = Color.White,
    secondaryContainer = SteelLightBg,
    onSecondaryContainer = InkPrimary,
    tertiary = BrassLight,
    onTertiary = Color.White,
    tertiaryContainer = BrassLightBg,
    onTertiaryContainer = Color(0xFF5D4011),
    background = StoneBg,
    onBackground = InkPrimary,
    surface = StoneSurface,
    onSurface = InkPrimary,
    surfaceVariant = StoneElevated,
    onSurfaceVariant = InkSecondary,
    outline = StoneHairline,
    outlineVariant = Color(0xFFECE9E3),
    error = LossLight,
    onError = Color.White,
    errorContainer = LossLightBg,
    onErrorContainer = Color(0xFF7B212A)
)

/** Restrained architectural corner radii */
private val TradifyShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp)
)

object TradifyTheme {
    val colors: TradifyExtendedColors
        @Composable get() = LocalTradifyColors.current

    val reducedMotion: Boolean
        @Composable get() = LocalReducedMotion.current
}

@Composable
private fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }
}

@Composable
fun TRADIFYTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors
    val reducedMotion = rememberReducedMotion()
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalTradifyColors provides extendedColors,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TradifyTypography,
            shapes = TradifyShapes,
            content = content
        )
    }
}
