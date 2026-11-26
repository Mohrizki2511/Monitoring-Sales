package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class SalesSemanticColors(
    val bgMidnight: Color = BgMidnight,
    val bgAtmospheric: Color = BgAtmospheric,
    val surfaceCard: Color = SurfaceCard,
    val surfaceCardElevated: Color = SurfaceCardElevated,
    val surfaceInput: Color = SurfaceInput,
    val borderGlass: Color = BorderGlass,
    val borderAccent: Color = BorderAccent,
    val hijau: Color = MintEmerald,
    val hijauBg: Color = MintEmeraldDim,
    val kuning: Color = AmberGold,
    val kuningBg: Color = AmberGoldDim,
    val merah: Color = CoralRed,
    val merahBg: Color = CoralRedDim,
    val kosong: Color = MutedSlate,
    val kosongBg: Color = MutedSlateDim,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary,
    val textMuted: Color = TextMuted,
)

val LocalSalesColors = staticCompositionLocalOf { SalesSemanticColors() }

private val SalesDarkColorScheme = darkColorScheme(
    primary = MintEmerald,
    onPrimary = OnMintEmerald,
    primaryContainer = MintEmeraldDim,
    onPrimaryContainer = MintEmerald,
    secondary = AmberGold,
    onSecondary = BgMidnight,
    secondaryContainer = AmberGoldDim,
    onSecondaryContainer = AmberGold,
    tertiary = CoralRed,
    onTertiary = TextPrimary,
    background = BgMidnight,
    onBackground = TextPrimary,
    surface = SurfaceCard,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceCardElevated,
    onSurfaceVariant = TextSecondary,
    outline = BorderGlass,
    outlineVariant = BorderAccent,
    error = CoralRed,
    onError = TextPrimary,
    errorContainer = CoralRedDim,
    onErrorContainer = CoralRed,
)

private val SalesShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun SalesHarianTheme(
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalSalesColors provides SalesSemanticColors()
    ) {
        MaterialTheme(
            colorScheme = SalesDarkColorScheme,
            typography = Typography,
            shapes = SalesShapes,
            content = content,
        )
    }
}
