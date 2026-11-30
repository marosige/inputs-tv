package me.marosi.inputs.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Typography
import androidx.tv.material3.darkColorScheme
import me.marosi.inputs.model.DEFAULT_SOLID_COLOR
import me.marosi.inputs.model.HomeBackground
import me.marosi.inputs.model.LauncherSettings

/**
 * Top and bottom of the gradient for each background. The input-colour and photo backgrounds use
 * graphite wherever the photo isn't shown (settings, or before the first photo has loaded).
 */
fun HomeBackground.gradientColors(): Pair<Color, Color> = when (this) {
    HomeBackground.INPUT_COLOR, HomeBackground.RANDOM_PHOTO, HomeBackground.BING_DAILY, HomeBackground.WIKIMEDIA_DAILY,
    HomeBackground.NASA_DAILY, HomeBackground.EARTH_VIEW_DAILY -> LauncherColors.BackgroundTop to LauncherColors.BackgroundBottom
    HomeBackground.SOLID_COLOR -> solidGradient(Color(DEFAULT_SOLID_COLOR))
    // The scenes are drawn on the home screen; elsewhere their darkest colours make a plain backdrop.
    HomeBackground.WAVES -> Color(0xFF0B1D3F) to Color(0xFF020814)
    HomeBackground.AURORA -> Color(0xFF05161A) to Color(0xFF020607)
    HomeBackground.NEBULA -> Color(0xFF0C0718) to Color(0xFF020105)
    HomeBackground.SUNSET -> Color(0xFF1B0B33) to Color(0xFF14061A)
}

/** A plain colour, drawn from the colour itself at the top to a darker shade at the bottom. */
fun solidGradient(color: Color): Pair<Color, Color> = color to lerp(color, Color.Black, 0.7f)

/** The backdrop for the chosen background, with the user's plain colour when that is chosen. */
fun LauncherSettings.backgroundBrush(): Brush =
    if (background == HomeBackground.SOLID_COLOR) solidGradient(Color(solidColor)).let { (top, bottom) -> Brush.verticalGradient(listOf(top, bottom)) }
    else background.brush()

fun HomeBackground.brush(): Brush = gradientColors().let { (top, bottom) -> Brush.verticalGradient(listOf(top, bottom)) }

object LauncherColors {
    val BackgroundTop = Color(0xFF15161B)
    val BackgroundBottom = Color(0xFF050507)
    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFFF5F5F7).copy(alpha = 0.62f)
    val TextTertiary = Color(0xFFF5F5F7).copy(alpha = 0.4f)
    val RowFocused = Color(0xFFF5F5F7)
    val RowFocusedText = Color(0xFF111114)
    val RowIdle = Color.White.copy(alpha = 0.06f)
    val Accent = Color(0xFF0A84FF)
}

private val typography = Typography(
    displaySmall = TextStyle(fontSize = 34.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.SemiBold),
    titleLarge = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium),
)

@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = LauncherColors.TextPrimary,
            onPrimary = LauncherColors.RowFocusedText,
            background = LauncherColors.BackgroundBottom,
            surface = LauncherColors.BackgroundTop,
            onSurface = LauncherColors.TextPrimary,
            onBackground = LauncherColors.TextPrimary,
        ),
        typography = typography,
        content = content,
    )
}
