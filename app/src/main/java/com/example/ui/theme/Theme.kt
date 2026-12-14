package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

val HamyarShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun parseWarmPrimaryOrDefault(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.trim().removePrefix("#")
        if (cleaned.length != 6) return fallback
        val parsed = Color(("FF$cleaned").toLong(16))
        // Guard against blue/teal dominance if misconfigured
        if (parsed.blue > parsed.red && parsed.blue > 0.55f) fallback else parsed
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun HamyarRoostaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    largeTextMode: Boolean = false,
    brandPrimaryHex: String? = null,
    content: @Composable () -> Unit
) {
    val primaryLight = parseWarmPrimaryOrDefault(brandPrimaryHex, TerracottaPrimary)

    val lightScheme = lightColorScheme(
        primary = primaryLight,
        onPrimary = Color.White,
        primaryContainer = TerracottaContainer,
        onPrimaryContainer = OnTerracottaContainer,
        secondary = OliveSecondary,
        onSecondary = Color.White,
        secondaryContainer = OliveContainer,
        onSecondaryContainer = OnOliveContainer,
        tertiary = SaffronTertiary,
        onTertiary = Color.White,
        tertiaryContainer = SaffronContainer,
        onTertiaryContainer = OnSaffronContainer,
        background = WarmCreamBackground,
        onBackground = EspressoText,
        surface = WarmSurface,
        onSurface = EspressoText,
        surfaceVariant = WarmSurfaceVariant,
        onSurfaceVariant = EspressoSubtle,
        outline = WarmOutline,
        error = StatusDanger,
        onError = Color.White,
        errorContainer = StatusDangerContainer,
        onErrorContainer = StatusDanger
    )

    val darkScheme = darkColorScheme(
        primary = TerracottaLight,
        onPrimary = OnTerracottaContainer,
        primaryContainer = TerracottaDark,
        onPrimaryContainer = TerracottaContainer,
        secondary = OliveLight,
        onSecondary = OnOliveContainer,
        secondaryContainer = OliveSecondary,
        onSecondaryContainer = OliveContainer,
        tertiary = SaffronLight,
        onTertiary = OnSaffronContainer,
        tertiaryContainer = SaffronTertiary,
        onTertiaryContainer = SaffronContainer,
        background = DeepEspressoBackground,
        onBackground = CreamOnDark,
        surface = DeepEspressoSurface,
        onSurface = CreamOnDark,
        surfaceVariant = DeepEspressoVariant,
        onSurfaceVariant = SandOnDark,
        outline = Color(0xFF6B584B),
        error = Color(0xFFF2B8B5),
        onError = Color(0xFF601410),
        errorContainer = Color(0xFF8C1D18),
        onErrorContainer = Color(0xFFF9DEDC)
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (darkTheme) darkScheme else lightScheme,
            typography = hamyarTypography(largeTextMode = largeTextMode),
            shapes = HamyarShapes,
            content = content
        )
    }
}
