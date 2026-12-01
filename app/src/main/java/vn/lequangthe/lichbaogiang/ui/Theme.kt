package vn.lequangthe.lichbaogiang.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val XanhTruong = Color(0xFF1B5E20)
val XanhNhat = Color(0xFFE8F5E9)
val NenXam = Color(0xFFF5F6F5)

private val Sang = lightColorScheme(
    primary = XanhTruong,
    onPrimary = Color.White,
    primaryContainer = XanhNhat,
    onPrimaryContainer = Color(0xFF0B3D0F),
    secondary = Color(0xFF3E6B44),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCEBD8),
    onSecondaryContainer = Color(0xFF12260F),
    background = NenXam,
    onBackground = Color(0xFF1A1C19),
    surface = Color.White,
    onSurface = Color(0xFF1A1C19),
    surfaceVariant = Color(0xFFEDEFEA),
    onSurfaceVariant = Color(0xFF44483F),
)

private val Toi = darkColorScheme(
    primary = Color(0xFF8FD694),
    onPrimary = Color(0xFF00390B),
    primaryContainer = Color(0xFF14521B),
    onPrimaryContainer = Color(0xFFAAF3AD),
    background = Color(0xFF12140F),
    surface = Color(0xFF1A1D18),
)

@Composable
fun LbgTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (dark) Toi else Sang,
        content = content,
    )
}
