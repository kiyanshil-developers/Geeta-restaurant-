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

private val GeetaLightColorScheme = lightColorScheme(
    primary = SaffronPrimary,
    onPrimary = OnSaffronPrimary,
    primaryContainer = SaffronContainer,
    onPrimaryContainer = OnSaffronContainer,
    secondary = DeepSpiceSecondary,
    onSecondary = OnDeepSpice,
    secondaryContainer = DeepSpiceContainer,
    onSecondaryContainer = OnDeepSpiceContainer,
    tertiary = CardamomTertiary,
    onTertiary = OnCardamom,
    tertiaryContainer = CardamomContainer,
    onTertiaryContainer = OnCardamomContainer,
    background = IvoryBackground,
    onBackground = EspressoOnBackground,
    surface = ParchmentSurface,
    onSurface = EspressoOnBackground,
    surfaceVariant = WarmSurfaceHigh,
    onSurfaceVariant = MutedSpiceText,
    surfaceContainerLowest = IvoryBackground,
    surfaceContainerLow = WarmSurfaceLow,
    surfaceContainer = WarmSurfaceCard,
    surfaceContainerHigh = WarmSurfaceHigh,
    outline = SpiceOutline,
    outlineVariant = SpiceOutlineVariant,
    error = ChilliError,
    errorContainer = ChilliErrorContainer
)

private val GeetaDarkColorScheme = darkColorScheme(
    primary = DarkSaffronPrimary,
    onPrimary = OnDarkSaffron,
    primaryContainer = DarkSaffronContainer,
    onPrimaryContainer = Color(0xFFFFE5B8),
    secondary = DarkMaroonSecondary,
    onSecondary = OnDarkMaroon,
    secondaryContainer = Color(0xFF3F2312),
    onSecondaryContainer = Color(0xFFFBE4C0),
    tertiary = DarkCardamomTertiary,
    onTertiary = Color(0xFF062916),
    tertiaryContainer = Color(0xFF15472D),
    onTertiaryContainer = Color(0xFFD9F7E6),
    background = DarkEspressoBackground,
    onBackground = WarmCreamText,
    surface = DarkSpiceSurface,
    onSurface = WarmCreamText,
    surfaceVariant = DarkSpiceSurfaceHigh,
    onSurfaceVariant = WarmMutedText,
    surfaceContainerLowest = Color(0xFF140B05),
    surfaceContainerLow = Color(0xFF21130A),
    surfaceContainer = Color(0xFF2B190E),
    surfaceContainerHigh = DarkSpiceSurfaceHigh,
    outline = DarkSpiceOutline,
    outlineVariant = Color(0xFF5A3820),
    error = Color(0xFFFF8A80),
    errorContainer = Color(0xFF5C1E1B)
)

private val GeetaShapes = Shapes(
    extraSmall = RoundedCornerShape(18.dp),
    small = RoundedCornerShape(24.dp),
    medium = RoundedCornerShape(28.dp),
    large = RoundedCornerShape(34.dp),
    extraLarge = RoundedCornerShape(40.dp)
)

@Composable
fun GeetaRestaurantTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    // Premium dark roasted-walnut & antique-gold 7-star dining theme
    val colorScheme = if (darkTheme) GeetaDarkColorScheme else GeetaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = GeetaShapes,
        content = content
    )
}
