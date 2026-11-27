package com.kacoffee.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Vintage Walnut Café × Antique Brass × Warm Cream Parchment Palette
val BgRoast = Color(0xFF140D09)
val CardRoast = Color(0xDF261912)       // Translucent lacquered walnut over wood grain
val CardRoastSolid = Color(0xFF261912)
val CardSoft = Color(0xFF38261B)
val BorderWarm = Color(0xFF634834)
val BrassGold = Color(0xFFD8A158)       // Antique café brass hairline & trim
val HoneyGold = Color(0xFFFFBC57)       // Warm Edison lamp amber gold
val HoneyDeep = Color(0xFFDF8B2E)
val CreamText = Color(0xFFFFF8EE)
val LatteMuted = Color(0xFFD2BFA9)
val SageGreen = Color(0xFF83DC9F)
val CoralRed = Color(0xFFFF6D5E)
val PixelHeartRed = Color(0xFFFF4D5A)
val PixelHeartDark = Color(0xFFC82838)
val PixelHeartHighlight = Color(0xFFFFD6DA)

private val KaCoffeeDarkScheme = darkColorScheme(
    primary = HoneyGold,
    onPrimary = Color(0xFF21130A),
    secondary = BrassGold,
    onSecondary = Color(0xFF21130A),
    background = BgRoast,
    onBackground = CreamText,
    surface = CardRoastSolid,
    onSurface = CreamText,
    surfaceVariant = CardSoft,
    onSurfaceVariant = LatteMuted,
    outline = BorderWarm
)

@Composable
fun KaCoffeeTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KaCoffeeDarkScheme,
        content = content
    )
}
