package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PawMatesLightScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaLightContainer,
    onPrimaryContainer = Color(0xFF410B00),
    secondary = MeadowSage,
    onSecondary = Color.White,
    secondaryContainer = MeadowSageContainer,
    onSecondaryContainer = Color(0xFF0A321D),
    tertiary = GoldenAmber,
    onTertiary = Color.White,
    tertiaryContainer = GoldenAmberContainer,
    onTertiaryContainer = Color(0xFF3E2400),
    background = WarmLinenBg,
    onBackground = EspressoInk,
    surface = PureIvorySurface,
    onSurface = EspressoInk,
    surfaceVariant = WarmSandSurfaceVariant,
    onSurfaceVariant = MutedBarkInk,
    outline = SoftStoneOutline,
    outlineVariant = Color(0xFFEBE3D7),
    error = ErrorCrimson,
    errorContainer = ErrorContainerLight
)

private val PawMatesDarkScheme = darkColorScheme(
    primary = TerracottaDark,
    onPrimary = Color(0xFF4F1306),
    primaryContainer = TerracottaDarkContainer,
    onPrimaryContainer = TerracottaLightContainer,
    secondary = MeadowSageDark,
    onSecondary = Color(0xFF06371F),
    secondaryContainer = MeadowSageDarkContainer,
    onSecondaryContainer = MeadowSageContainer,
    tertiary = GoldenAmberDark,
    onTertiary = Color(0xFF442B00),
    tertiaryContainer = GoldenAmberDarkContainer,
    onTertiaryContainer = GoldenAmberContainer,
    background = DarkEspressoBg,
    onBackground = WarmCreamInk,
    surface = DarkBarkSurface,
    onSurface = WarmCreamInk,
    surfaceVariant = DarkSandSurfaceVariant,
    onSurfaceVariant = MutedStoneInk,
    outline = DarkStoneOutline,
    outlineVariant = Color(0xFF352F2B)
)

val PawMatesShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun PawMatesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PawMatesDarkScheme else PawMatesLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PawMatesTypography,
        shapes = PawMatesShapes,
        content = content
    )
}
