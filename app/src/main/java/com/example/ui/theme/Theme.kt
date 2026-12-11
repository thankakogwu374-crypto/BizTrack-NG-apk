package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = ForestGreen,
    onPrimary = PureWhite,
    primaryContainer = ForestGreenContainer,
    onPrimaryContainer = ForestGreenDark,
    secondary = MintGreen,
    onSecondary = PureWhite,
    secondaryContainer = MintContainer,
    onSecondaryContainer = ForestGreenDark,
    tertiary = MintDark,
    onTertiary = PureWhite,
    tertiaryContainer = ForestGreenSoft,
    onTertiaryContainer = ForestGreen,
    background = LightGreyBackground,
    onBackground = InkPrimary,
    surface = PureWhite,
    onSurface = InkPrimary,
    surfaceVariant = SoftSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = PureWhite,
    surfaceContainerLow = ForestGreenSoft,
    surfaceContainer = SoftSurfaceVariant,
    surfaceContainerHigh = ColorTokens.SurfaceHighLight,
    outline = HairlineOutline,
    outlineVariant = HairlineOutline,
    error = ExpenseCrimson,
    onError = PureWhite,
    errorContainer = ExpenseCrimsonBg,
    onErrorContainer = ExpenseCrimson
)

private val DarkColorScheme = darkColorScheme(
    primary = MintBright,
    onPrimary = ForestGreenDark,
    primaryContainer = ForestGreen,
    onPrimaryContainer = MintContainer,
    secondary = MintGreen,
    onSecondary = ForestGreenDark,
    secondaryContainer = DarkSurfaceVariant,
    onSecondaryContainer = MintBright,
    tertiary = MintBright,
    onTertiary = ForestGreenDark,
    background = DarkBackground,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurface,
    surfaceContainer = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = ColorTokens.DarkError,
    onError = ForestGreenDark,
    errorContainer = ColorTokens.DarkErrorContainer,
    onErrorContainer = ColorTokens.DarkOnErrorContainer
)

private object ColorTokens {
    val SurfaceHighLight = androidx.compose.ui.graphics.Color(0xFFE1E8E4)
    val DarkError = androidx.compose.ui.graphics.Color(0xFFFCA5A5)
    val DarkErrorContainer = androidx.compose.ui.graphics.Color(0xFF5C1515)
    val DarkOnErrorContainer = androidx.compose.ui.graphics.Color(0xFFFEE2E2)
}

val BizTrackShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BizTrackTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BizTrackTypography,
        shapes = BizTrackShapes,
        content = content
    )
}
