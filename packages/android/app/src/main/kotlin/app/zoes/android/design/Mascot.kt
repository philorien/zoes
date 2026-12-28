package app.zoes.android.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.pow

enum class Mood { WAITING, STUCK, HAPPY }

/**
 * The desktop's mascot. Waiting, rings rise off its antenna twice a beat and it blinks
 * before the next; stuck, its light goes out and it looks down; happy, its eyes smile.
 */
@Composable
fun Mascot(mood: Mood = Mood.WAITING, size: Dp = 96.dp, modifier: Modifier = Modifier) {
    val still = reduceMotion() || mood != Mood.WAITING
    val now by rememberClock(running = !still)
    val dark = Zoes.colors.dark
    Canvas(modifier.size(size, size * (HEIGHT / 200f))) {
        val look = if (still) Look.of(mood) else Look.waiting(loop(now, BEAT_MS))
        glow(dark)
        scale(this.size.width / 200f, pivot = Offset.Zero) { translate(top = HEIGHT - 200f) { mascot(look) } }
    }
}

private const val HEIGHT = 220f
private const val BEAT_MS = 4400L
private val Body = Color(0xFF1A1A1E)
private val Eyes = Color(0xFFF4F2EE)
private val LightOn = Color(0xFF8EE6CC)
private val LightOff = Color(0xFF24302C)
private val Glow = Color(0xFF7A68BF)
private val Light = Offset(131f, 19f)

private data class Ring(val scale: Float = 0f, val opacity: Float = 0f)

/** One frame of it. `lid` is how open its eyes are, `eyes` where they look. */
private data class Look(
    val lid: Float = 1f,
    val rings: List<Ring> = emptyList(),
    val eyes: Offset = Offset(5f, 1f),
    val happy: Boolean = false,
    val lit: Boolean = true,
) {
    companion object {
        fun of(mood: Mood) = when (mood) {
            Mood.WAITING -> Look()
            Mood.STUCK -> Look(eyes = Offset(4f, 6f), lit = false)
            Mood.HAPPY -> Look(eyes = Offset.Zero, happy = true)
        }

        /** `t` of the way through a beat: each ring moves through the first half of its pulse, the second a tenth behind; then a blink. */
        fun waiting(t: Float): Look {
            fun ring(delay: Float): Ring {
                val pulse = t * 2
                val u = (pulse - floor(pulse) - delay) / 0.5f
                return if (u !in 0f..1f) Ring() else Ring(0.27f + 0.73f * (1 - (1 - u).pow(3)), 0.75f * (1 - u))
            }
            val blink = ((t - 0.955f) / 0.035f).coerceIn(0f, 1f)
            return Look(lid = 1 - 0.9f * (1 - abs(2 * blink - 1)), rings = listOf(ring(0f), ring(0.1f)))
        }
    }
}

private val DARK_GLOW = arrayOf(0f to 0.62f, 0.3f to 0.5f, 0.48f to 0.32f, 0.64f to 0.16f, 0.78f to 0.06f, 0.9f to 0.015f, 1f to 0f)
    .map { (at, alpha) -> at to Glow.copy(alpha = alpha) }.toTypedArray()

private fun DrawScope.glow(dark: Boolean) {
    val k = size.width / 200f
    val centre = Offset(size.width / 2 + if (dark) 2 * k else 0f, size.height / 2 + (if (dark) 38 else 40) * k)
    val radius = (if (dark) 125 else 81) * k
    val brush = if (dark) Brush.radialGradient(*DARK_GLOW, center = centre, radius = radius)
    else Brush.radialGradient(listOf(Glow.copy(alpha = 0.4f), Color.Transparent), centre, radius)
    drawCircle(brush, radius, centre)
}

private fun DrawScope.mascot(look: Look) {
    drawOval(
        Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.22f), Color.Transparent), Offset(100f, 169f), 62f),
        Offset(38f, 160f), Size(124f, 18f),
    )
    look.rings.filter { it.opacity > 0 }.forEach { drawCircle(LightOn.copy(alpha = it.opacity), 36 * it.scale, Light, style = Stroke(5 * it.scale)) }
    if (look.lit) drawCircle(LightOn.copy(alpha = 0.35f), 17f, Light)
    drawPath(antenna, Body, style = Stroke(7f, cap = StrokeCap.Round))
    drawCircle(Body, 11f, Light)
    drawPath(body, Body)
    drawPath(sheen, Color.White.copy(alpha = 0.08f))
    drawCircle(if (look.lit) LightOn else LightOff, 6.5f, Light)
    translate(look.eyes.x, look.eyes.y) {
        scale(1f, look.lid, Offset(100f, 99f)) {
            if (look.happy) {
                smile(75f, 104f)
                smile(111f, 106f)
            } else {
                eye(76f, 76f)
                eye(112f, 78f)
            }
        }
    }
}

private fun DrawScope.eye(x: Float, y: Float) = rotate(8f, Offset(x + 10.5f, y + 22)) {
    drawRoundRect(Eyes, Offset(x, y), Size(21f, 44f), CornerRadius(10.5f))
}

private fun DrawScope.smile(x: Float, y: Float) = rotate(8f, Offset(x + 11, y - 6)) {
    val arc = Path().apply {
        moveTo(x, y)
        quadraticTo(x + 11, y - 17, x + 22, y)
    }
    drawPath(arc, Eyes, style = Stroke(10f, cap = StrokeCap.Round))
}

private val antenna = Path().apply {
    moveTo(110f, 48f)
    cubicTo(112f, 36f, 118f, 28f, 127f, 23f)
}

private val body = Path().apply {
    moveTo(26f, 130f)
    cubicTo(26f, 78f, 60f, 46f, 104f, 46f)
    cubicTo(150f, 46f, 178f, 80f, 178f, 128f)
    cubicTo(178f, 152f, 166f, 166f, 150f, 162f)
    cubicTo(138f, 159f, 134f, 148f, 120f, 150f)
    cubicTo(106f, 152f, 104f, 168f, 88f, 168f)
    cubicTo(72f, 168f, 70f, 152f, 56f, 154f)
    cubicTo(42f, 156f, 26f, 156f, 26f, 130f)
    close()
}

private val sheen = Path().apply {
    moveTo(40f, 112f)
    cubicTo(42f, 80f, 66f, 58f, 98f, 56f)
    cubicTo(78f, 66f, 60f, 86f, 54f, 114f)
    cubicTo(52f, 124f, 40f, 124f, 40f, 112f)
    close()
}
