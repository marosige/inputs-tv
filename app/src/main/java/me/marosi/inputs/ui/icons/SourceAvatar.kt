package me.marosi.inputs.ui.icons

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import me.marosi.inputs.model.Appearance
import me.marosi.inputs.model.Glyph
import me.marosi.inputs.model.Palette

/** When true, every avatar is drawn as glass whatever its colour (the "Glass icons" setting). */
val LocalGlassAvatars = staticCompositionLocalOf { false }

/** True inside a highlighted (white) settings row, where white glass would disappear. */
val LocalOnLightSurface = staticCompositionLocalOf { false }

val Palette.topColor: Color get() = Color(top)
val Palette.bottomColor: Color get() = Color(bottom)

/** A round, Apple-TV-profile-style avatar: a gradient disc with a white glyph or initials. */
@Composable
fun SourceAvatar(
    appearance: Appearance,
    name: String,
    size: Dp,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    val palette = if (LocalGlassAvatars.current) Palette.GLASS else appearance.palette
    // On a light surface (a focused row) white glass would vanish, so it turns to smoked glass there.
    val onLight = LocalOnLightSurface.current
    val smoked = palette == Palette.GLASS && onLight
    val top = if (smoked) Color.Black.copy(alpha = 0.55f) else palette.topColor
    val bottom = if (smoked) Color.Black.copy(alpha = 0.8f) else palette.bottomColor
    Box(
        modifier = modifier
            .size(size)
            .alpha(if (dimmed) 0.38f else 1f)
            .drawBehind {
                val radius = this.size.minDimension / 2f
                drawCircle(Brush.verticalGradient(listOf(top, bottom)), radius)
                if (palette == Palette.GLASS && !smoked) drawGlassRim(radius)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(this.size.width * 0.32f, this.size.height * 0.12f),
                        radius = radius * 1.25f,
                    ),
                    radius = radius,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val vector = SourceGlyphs.vector(appearance.glyph)
        if (appearance.glyph == Glyph.MONOGRAM || vector == null) {
            Text(
                text = remember(name) { initialsOf(name) },
                color = Color.White,
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.SemiBold,
            )
        } else {
            Image(
                painter = rememberVectorPainter(vector),
                contentDescription = null,
                modifier = Modifier.size(size * 0.6f),
            )
        }
    }
}

/**
 * The edge of the glass avatar: a thin rim, bright where the light comes from (top left) and fading
 * towards the bottom right, plus a soft glow along the bottom edge, like light passing through.
 */
private fun DrawScope.drawGlassRim(radius: Float) {
    val width = radius * 0.035f
    drawCircle(
        brush = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.35f)),
            start = Offset.Zero,
            end = Offset(size.width, size.height),
        ),
        radius = radius - width / 2f,
        style = Stroke(width),
    )
    drawCircle(
        brush = Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 1.05f),
            radius = radius,
        ),
        radius = radius,
    )
}

fun initialsOf(name: String): String {
    val words = name.split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(2).replaceFirstChar { it.uppercase() }
        else -> "${words[0].first()}${words[1].first()}".uppercase()
    }
}
