package dev.gym.companion.ui

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import dev.gym.companion.R

val Ink = Color(0xFF0D0F12)
val Surface = Color(0xFF191C21)
val Raised = Color(0xFF24282E)
val Rule = Color(0xFF2C3036)
val Paper = Color(0xFFF6F7F9)
val Muted = Color(0xFFA0A8B3)
val Danger = Color(0xFFFF8985)
val accent: Color @Composable get() = MaterialTheme.colorScheme.primary

enum class Theme(@StringRes val label: Int, @ColorRes private val color: Int) {
    LIME(R.string.theme_lime, R.color.accent_lime),
    BLUE(R.string.theme_blue, R.color.accent_blue),
    VIOLET(R.string.theme_violet, R.color.accent_violet),
    ORANGE(R.string.theme_orange, R.color.accent_orange),
    PINK(R.string.theme_pink, R.color.accent_pink),
    MINT(R.string.theme_mint, R.color.accent_mint),
    ;

    val tint: Color @Composable get() = colorResource(color)
}

val Sans = FontFamily(
    Font(R.font.dm_regular),
    Font(R.font.dm_medium, FontWeight.Medium),
    Font(R.font.dm_bold, FontWeight.Bold),
    Font(R.font.dm_black, FontWeight.Black),
)

@Composable
fun GymTheme(theme: Theme, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = theme.tint, onPrimary = Ink, background = Ink,
            surface = Surface, surfaceContainerHigh = Raised, onBackground = Paper,
            onSurface = Paper, onSurfaceVariant = Muted, error = Danger,
        ),
        typography = Typography(
            bodyLarge = TextStyle(fontFamily = Sans, fontSize = 16.sp, fontWeight = FontWeight.Medium),
            bodyMedium = TextStyle(fontFamily = Sans, fontSize = 15.sp),
            labelLarge = TextStyle(fontFamily = Sans, fontSize = 16.sp, fontWeight = FontWeight.Bold),
            titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 22.sp),
        ),
        content = { CompositionLocalProvider(LocalContentColor provides Paper, content = content) },
    )
}
