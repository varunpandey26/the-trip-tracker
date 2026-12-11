package com.thetriptracker.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp

private val LocalTripColors = staticCompositionLocalOf { LightTripColors }

/** Brand tokens: `Trip.colors.primary`. */
object Trip {
    val colors: TripColors
        @Composable get() = LocalTripColors.current
}

/** 8px spacing grid (brand.md). */
object Space {
    val xs = 4.dp
    val s = 8.dp
    val m = 16.dp
    val l = 24.dp
    val xl = 32.dp
}

object Shapes {
    /** Cards: 16px radius. */
    val card = RoundedCornerShape(16.dp)
    val sheet = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val input = RoundedCornerShape(12.dp)
    /** Buttons and pills are fully rounded. */
    val pill = RoundedCornerShape(percent = 50)
}

@Composable
fun TripTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkTripColors else LightTripColors
    // Material components (dialogs, sheets, text fields) pick up the brand too.
    val base = if (darkTheme) darkColorScheme() else lightColorScheme()
    val material = base.copy(
        primary = colors.primary, onPrimary = colors.onPrimary,
        primaryContainer = colors.primary, onPrimaryContainer = colors.onPrimary,
        secondary = colors.primary, onSecondary = colors.onPrimary,
        background = colors.background, onBackground = colors.ink,
        surface = colors.surface, onSurface = colors.ink, onSurfaceVariant = colors.secondary,
        surfaceContainerLow = colors.raised, surfaceContainer = colors.raised,
        surfaceContainerHigh = colors.raised, surfaceContainerHighest = colors.raised,
        outline = colors.hairline, outlineVariant = colors.hairline,
        error = colors.owe,
    )
    CompositionLocalProvider(LocalTripColors provides colors) {
        MaterialTheme(colorScheme = material, typography = BrandTypography, content = content)
    }
}

/** Material's type scale in the brand fonts, so dialogs and sheets match the screens. */
private val BrandTypography: Typography = Typography().run {
    fun TextStyle.heading() = copy(fontFamily = PlusJakartaSans, fontWeight = TripType.title.fontWeight)
    fun TextStyle.text() = copy(fontFamily = Inter)
    Typography(
        displayLarge = displayLarge.heading(), displayMedium = displayMedium.heading(), displaySmall = displaySmall.heading(),
        headlineLarge = headlineLarge.heading(), headlineMedium = headlineMedium.heading(), headlineSmall = headlineSmall.heading(),
        titleLarge = titleLarge.heading(), titleMedium = titleMedium.heading(), titleSmall = titleSmall.heading(),
        bodyLarge = bodyLarge.text(), bodyMedium = bodyMedium.text(), bodySmall = bodySmall.text(),
        labelLarge = labelLarge.heading(), labelMedium = labelMedium.text(), labelSmall = labelSmall.text(),
    )
}
