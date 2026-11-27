package de.wetterapp.mobile.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val RainBlue = Color(0xFF087BAA)
private val RainBlueDark = Color(0xFF79D0F5)
private val Amber = Color(0xFFF59E0B)

@Composable
fun WetterappTheme(darkTheme: Boolean, content: @Composable () -> Unit) {
    val colors = if (darkTheme) {
        darkColorScheme(
            primary = RainBlueDark,
            secondary = Amber,
            background = Color(0xFF07141D),
            surface = Color(0xFF10232F),
            surfaceVariant = Color(0xFF19313E),
            onBackground = Color(0xFFE5F1F7),
            onSurface = Color(0xFFE5F1F7),
            onSurfaceVariant = Color(0xFFB4C8D2),
        )
    } else {
        lightColorScheme(
            primary = RainBlue,
            secondary = Amber,
            background = Color(0xFFF0F8FC),
            surface = Color.White,
            surfaceVariant = Color(0xFFE3F0F6),
            onBackground = Color(0xFF10212B),
            onSurface = Color(0xFF10212B),
            onSurfaceVariant = Color(0xFF526875),
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}
