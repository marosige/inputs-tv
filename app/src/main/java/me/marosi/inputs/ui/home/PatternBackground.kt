package me.marosi.inputs.ui.home

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import me.marosi.inputs.model.HomeBackground
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val TWO_PI = (2 * PI).toFloat()

/** True for the backgrounds drawn as a scene rather than a flat gradient. */
val HomeBackground.isPattern: Boolean
    get() = this == HomeBackground.WAVES || this == HomeBackground.AURORA ||
        this == HomeBackground.NEBULA || this == HomeBackground.SUNSET

/**
 * One of the drawn backgrounds. With [animated] it drifts very slowly (a full cycle takes a
 * minute or more), enough to feel alive without pulling attention from the inputs.
 */
@Composable
fun PatternBackground(pattern: HomeBackground, modifier: Modifier = Modifier, animated: Boolean = true) {
    val phase = if (animated) {
        val transition = rememberInfiniteTransition(label = "pattern")
        val value by transition.animateFloat(
            initialValue = 0f,
            targetValue = TWO_PI,
            animationSpec = infiniteRepeatable(tween(durationMillis = 90_000, easing = LinearEasing), RepeatMode.Restart),
            label = "phase",
        )
        value
    } else {
        0.6f
    }
    Canvas(modifier) {
        when (pattern) {
            HomeBackground.WAVES -> drawWaves(phase)
            HomeBackground.AURORA -> drawAurora(phase)
            HomeBackground.NEBULA -> drawNebula(phase)
            HomeBackground.SUNSET -> drawSunset(phase)
            else -> Unit
        }
    }
}

/** A horizontal sine band across the screen, as a path from left to right. */
private fun DrawScope.wavePath(baseY: Float, amplitude: Float, cycles: Float, shift: Float, closeToBottom: Boolean): Path {
    val path = Path()
    val steps = 64
    for (i in 0..steps) {
        val x = size.width * i / steps
        val angle = TWO_PI * cycles * i / steps + shift
        // Two sines of different length make the line less regular.
        val y = baseY + amplitude * (sin(angle) * 0.7f + sin(angle * 0.43f + 1.3f) * 0.3f)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    if (closeToBottom) {
        path.lineTo(size.width, size.height)
        path.lineTo(0f, size.height)
        path.close()
    }
    return path
}

/** Small fixed stars; [twinkle] makes a few of them brighten and fade. */
private fun DrawScope.drawStars(seed: Int, count: Int, maxY: Float, twinkle: Float, color: Color = Color.White) {
    val random = Random(seed)
    repeat(count) { i ->
        val x = random.nextFloat() * size.width
        val y = random.nextFloat() * size.height * maxY
        val radius = (0.6f + random.nextFloat() * 1.4f) * size.minDimension / 1080f
        val base = 0.15f + random.nextFloat() * 0.45f
        val alpha = (base * (0.75f + 0.25f * sin(twinkle * 3 + i))).coerceIn(0f, 1f)
        drawCircle(color.copy(alpha = alpha), radius, Offset(x, y))
    }
}

/** Deep blue water: layered waves rolling slowly, each with a thin bright crest. */
private fun DrawScope.drawWaves(phase: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0E2A5C), Color(0xFF071634), Color(0xFF020814))))
    val layers = listOf(
        Color(0xFF3FA9F5) to 0.50f,
        Color(0xFF2F7CE0) to 0.58f,
        Color(0xFF5B6CFF) to 0.66f,
        Color(0xFF1FC8D8) to 0.74f,
        Color(0xFF2456C8) to 0.83f,
    )
    layers.forEachIndexed { i, (color, at) ->
        val direction = if (i % 2 == 0) 1f else -1f
        val shift = phase * direction * (1f + i * 0.35f) + i * 1.7f
        val amplitude = size.height * (0.035f + i * 0.008f)
        val cycles = 1.1f + i * 0.25f
        val baseY = size.height * at
        val fill = wavePath(baseY, amplitude, cycles, shift, closeToBottom = true)
        drawPath(fill, Brush.verticalGradient(listOf(color.copy(alpha = 0.16f), Color.Transparent), startY = baseY - amplitude, endY = size.height))
        val crest = wavePath(baseY, amplitude, cycles, shift, closeToBottom = false)
        drawPath(crest, color.copy(alpha = 0.10f), style = Stroke(width = size.height * 0.012f, cap = StrokeCap.Round))
        drawPath(crest, color.copy(alpha = 0.45f), style = Stroke(width = size.height * 0.0022f, cap = StrokeCap.Round))
    }
}

/** Northern lights: soft green and teal curtains swaying over a dark sky with stars. */
private fun DrawScope.drawAurora(phase: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF04141A), Color(0xFF061A18), Color(0xFF020607))))
    drawStars(seed = 7, count = 90, maxY = 0.7f, twinkle = phase)
    val curtains = listOf(
        Triple(Color(0xFF3DFFA8), 0.30f, 0.0f),
        Triple(Color(0xFF1ED6C8), 0.38f, 2.1f),
        Triple(Color(0xFF8A7CFF), 0.24f, 4.0f),
    )
    curtains.forEach { (color, at, offset) ->
        val baseY = size.height * at
        val shift = phase + offset
        val path = wavePath(baseY, size.height * 0.07f, 0.9f, shift, closeToBottom = false)
        // Wide, faint strokes stacked on a narrower brighter one give the curtain its glow.
        listOf(0.22f to 0.05f, 0.12f to 0.08f, 0.05f to 0.14f).forEach { (width, alpha) ->
            drawPath(
                path,
                Brush.verticalGradient(
                    listOf(Color.Transparent, color.copy(alpha = alpha), color.copy(alpha = alpha * 0.4f), Color.Transparent),
                    startY = baseY - size.height * 0.2f,
                    endY = baseY + size.height * 0.2f,
                ),
                style = Stroke(width = size.height * width),
            )
        }
    }
    // A dark band of land along the bottom.
    drawPath(
        wavePath(size.height * 0.9f, size.height * 0.015f, 2.3f, 0.8f, closeToBottom = true),
        Color(0xFF010304),
    )
}

/** Deep space: coloured clouds of light drifting slowly, with stars. */
private fun DrawScope.drawNebula(phase: Float) {
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0C0718), Color(0xFF07040F), Color(0xFF020105))))
    val clouds = listOf(
        Color(0xFFB5179E) to 0.0f,
        Color(0xFF7209B7) to 1.6f,
        Color(0xFF4361EE) to 3.1f,
        Color(0xFFF72585) to 4.4f,
    )
    clouds.forEachIndexed { i, (color, offset) ->
        val center = Offset(
            size.width * (0.5f + 0.3f * sin(phase + offset)),
            size.height * (0.45f + 0.22f * cos(phase * 0.8f + offset * 1.3f)),
        )
        val radius = size.width * (0.32f + 0.05f * i)
        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = 0.28f), color.copy(alpha = 0.08f), Color.Transparent), center, radius), radius, center)
    }
    drawStars(seed = 11, count = 160, maxY = 1f, twinkle = phase)
}

/**
 * Dusk: a violet-to-orange sky, a sun setting behind layered hills drifting past. The bright
 * horizon sits below the row of input names so they stay readable.
 */
private fun DrawScope.drawSunset(phase: Float) {
    drawRect(
        Brush.verticalGradient(
            0f to Color(0xFF1B0B33),
            0.40f to Color(0xFF431350),
            0.66f to Color(0xFF9E3550),
            0.78f to Color(0xFFE57F48),
            1f to Color(0xFF2A0F1E),
        ),
    )
    drawStars(seed = 3, count = 40, maxY = 0.3f, twinkle = phase)
    val sun = Offset(size.width * 0.66f, size.height * (0.83f + 0.008f * sin(phase)))
    val glow = size.height * 0.42f
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFC46B).copy(alpha = 0.45f), Color(0xFFFF7A45).copy(alpha = 0.14f), Color.Transparent), sun, glow), glow, sun)
    drawCircle(Color(0xFFFFD99A).copy(alpha = 0.8f), size.height * 0.075f, sun)
    val hills = listOf(
        Color(0xFF5A1E4A) to 0.81f,
        Color(0xFF3C1340) to 0.86f,
        Color(0xFF250B2E) to 0.91f,
        Color(0xFF14061A) to 0.96f,
    )
    hills.forEachIndexed { i, (color, at) ->
        val shift = phase * (0.5f + i * 0.4f) + i * 2.2f
        drawPath(wavePath(size.height * at, size.height * (0.03f + i * 0.01f), 0.8f + i * 0.35f, shift, closeToBottom = true), color)
    }
}
