package dev.orbix.launcher.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import dev.orbix.launcher.data.model.DarkModeStrategy
import java.util.Calendar

val OrbixCyan = Color(0xFF00E5FF)
val OrbixViolet = Color(0xFF7C4DFF)
val OrbixObsidian = Color(0xFF0B0F19)

private val DarkPalette = darkColorScheme(
    primary = OrbixCyan,
    secondary = OrbixViolet,
    background = Color.Transparent,
    surface = Color(0xB3121726),
    onSurface = Color.White,
    onBackground = Color.White
)

private val LightPalette = lightColorScheme(
    primary = Color(0xFF0077B6),
    secondary = OrbixViolet,
    background = Color.Transparent,
    surface = Color(0xCCF5F7FA),
    onSurface = Color(0xFF10141D),
    onBackground = Color(0xFF10141D)
)

@Composable
fun shouldUseDarkTheme(strategy: DarkModeStrategy, lightHour: Int, darkHour: Int): Boolean {
    return when (strategy) {
        DarkModeStrategy.FOLLOW_SYSTEM -> isSystemInDarkTheme()
        DarkModeStrategy.ALWAYS_DARK -> true
        DarkModeStrategy.ALWAYS_LIGHT -> false
        DarkModeStrategy.CUSTOM_SCHEDULE -> {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            if (lightHour < darkHour) {
                hour < lightHour || hour >= darkHour
            } else {
                hour in darkHour until lightHour
            }
        }
    }
}

@Composable
fun OrbixTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkPalette else LightPalette,
        content = content
    )
}
