package ai.ocbrain.companion.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CompanionColors = darkColorScheme(
    primary = Color(0xFF9CCBFF),
    onPrimary = Color(0xFF003258),
    primaryContainer = Color(0xFF174A73),
    onPrimaryContainer = Color(0xFFD2E4FF),
    secondary = Color(0xFFB9C8DA),
    onSecondary = Color(0xFF243241),
    secondaryContainer = Color(0xFF3A4858),
    onSecondaryContainer = Color(0xFFD5E4F7),
    background = Color(0xFF0B1118),
    onBackground = Color(0xFFE1E8F0),
    surface = Color(0xFF111A24),
    onSurface = Color(0xFFE1E8F0),
    surfaceVariant = Color(0xFF202C39),
    onSurfaceVariant = Color(0xFFC0CAD6),
    outline = Color(0xFF526171)
)

@Composable
fun CompanionTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CompanionColors,
        content = content
    )
}
