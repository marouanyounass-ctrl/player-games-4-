package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.sin

private enum class MenuMotif {
    SNAKE,
    CAR,
    SUMO,
    FARMER,
    HOCKEY
}

private data class DriftingSprite(
    val motif: MenuMotif,
    val startX: Float,       // 0f..1f
    val startY: Float,       // 0f..1f
    val speedFactor: Float,  // multiplier for gentle variance
    val sizeDp: Float,
    val rotationDeg: Float,
    val color: Color,
    val alphaFactor: Float
)

/**
 * Lightweight, smooth animated background for the Main Menu.
 * Simple vector silhouettes of snakes, cars, sumo wrestlers, farmers, and hockey gear
 * drift gently diagonally from top-left down toward bottom-right at low opacity so text stays sharp.
 * Zero allocations inside Canvas draw loop to stay silky smooth on low-end phones.
 */
@Composable
fun DriftingGameIconsBackdrop(modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    val baseAlpha = if (isDark) 0.14f else 0.11f

    val sprites = remember {
        listOf(
            DriftingSprite(MenuMotif.SNAKE, 0.06f, 0.04f, 1.0f, 38f, 22f, Color(0xFF00E676), 1.0f),
            DriftingSprite(MenuMotif.CAR, 0.34f, 0.09f, 1.0f, 34f, 30f, Color(0xFF4FC3F7), 0.95f),
            DriftingSprite(MenuMotif.SUMO, 0.68f, 0.02f, 1.0f, 36f, -12f, Color(0xFFFF6E7F), 0.9f),
            DriftingSprite(MenuMotif.FARMER, 0.90f, 0.16f, 1.0f, 36f, 14f, Color(0xFFFFCA28), 0.95f),
            DriftingSprite(MenuMotif.HOCKEY, 0.18f, 0.24f, 1.0f, 36f, -18f, Color(0xFF80DEEA), 1.0f),
            DriftingSprite(MenuMotif.CAR, 0.52f, 0.30f, 1.0f, 32f, 28f, Color(0xFFFF8A65), 0.85f),
            DriftingSprite(MenuMotif.SNAKE, 0.82f, 0.36f, 1.0f, 40f, 26f, Color(0xFF69F0AE), 0.9f),
            DriftingSprite(MenuMotif.HOCKEY, 0.05f, 0.48f, 1.0f, 35f, 20f, Color(0xFFB388FF), 0.9f),
            DriftingSprite(MenuMotif.FARMER, 0.40f, 0.52f, 1.0f, 34f, -10f, Color(0xFFFFD54F), 0.9f),
            DriftingSprite(MenuMotif.SUMO, 0.72f, 0.56f, 1.0f, 38f, 10f, Color(0xFFFF5252), 0.88f),
            DriftingSprite(MenuMotif.CAR, 0.22f, 0.70f, 1.0f, 35f, 32f, Color(0xFF40C4FF), 0.92f),
            DriftingSprite(MenuMotif.SNAKE, 0.58f, 0.74f, 1.0f, 36f, 18f, Color(0xFF00E5D1), 0.9f),
            DriftingSprite(MenuMotif.FARMER, 0.88f, 0.78f, 1.0f, 34f, 12f, Color(0xFFFFB74D), 0.85f),
            DriftingSprite(MenuMotif.HOCKEY, 0.36f, 0.88f, 1.0f, 37f, -24f, Color(0xFF81D4FA), 0.95f),
            DriftingSprite(MenuMotif.SUMO, 0.10f, 0.85f, 1.0f, 34f, 8f, Color(0xFFFF80AB), 0.85f),
            DriftingSprite(MenuMotif.CAR, 0.76f, 0.92f, 1.0f, 32f, 26f, Color(0xFFA5F7CC), 0.82f)
        )
    }

    val transition = rememberInfiniteTransition(label = "menu_diagonal_drift")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift_progress"
    )

    // Reusable path allocated once outside draw loop
    val reusablePath = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val margin = 72.dp.toPx()
        val spanX = w + margin * 2f
        val spanY = h + margin * 2f
        val twoPi = (2.0 * PI).toFloat()

        for (sprite in sprites) {
            // Seamless diagonal wrap moving gently top-left -> bottom-right (down & right)
            val normX = (sprite.startX + progress * sprite.speedFactor * 1.0f) % 1f
            val normY = (sprite.startY + progress * sprite.speedFactor * 1.0f) % 1f
            val cx = -margin + normX * spanX
            val cy = -margin + normY * spanY
            val s = sprite.sizeDp.dp.toPx()
            val wobble = sin(progress * twoPi + sprite.startX * 12f) * 6f
            val drawColor = sprite.color.copy(alpha = (baseAlpha * sprite.alphaFactor).coerceIn(0.05f, 0.24f))

            translate(left = cx, top = cy) {
                rotate(degrees = sprite.rotationDeg + wobble, pivot = Offset.Zero) {
                    when (sprite.motif) {
                        MenuMotif.SNAKE -> drawSnakeMotif(s, drawColor, reusablePath)
                        MenuMotif.CAR -> drawCarMotif(s, drawColor)
                        MenuMotif.SUMO -> drawSumoMotif(s, drawColor)
                        MenuMotif.FARMER -> drawFarmerMotif(s, drawColor)
                        MenuMotif.HOCKEY -> drawHockeyMotif(s, drawColor)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawSnakeMotif(s: Float, color: Color, path: Path) {
    path.reset()
    path.moveTo(-s * 0.55f, s * 0.22f)
    path.cubicTo(
        -s * 0.30f, -s * 0.38f,
        0f, s * 0.42f,
        s * 0.34f, -s * 0.14f
    )
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = s * 0.18f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Head
    drawCircle(color = color, radius = s * 0.16f, center = Offset(s * 0.38f, -s * 0.18f))
    // Tongue tip
    drawLine(
        color = color.copy(alpha = (color.alpha * 1.2f).coerceAtMost(0.32f)),
        start = Offset(s * 0.50f, -s * 0.25f),
        end = Offset(s * 0.65f, -s * 0.34f),
        strokeWidth = s * 0.05f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawCarMotif(s: Float, color: Color) {
    val bodyW = s * 0.88f
    val bodyH = s * 0.48f
    // Wheels
    val wheelW = s * 0.20f
    val wheelH = s * 0.11f
    drawRoundRect(
        color = color,
        topLeft = Offset(-bodyW * 0.36f, -bodyH * 0.62f),
        size = Size(wheelW, wheelH),
        cornerRadius = CornerRadius(wheelH * 0.4f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(bodyW * 0.16f, -bodyH * 0.62f),
        size = Size(wheelW, wheelH),
        cornerRadius = CornerRadius(wheelH * 0.4f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(-bodyW * 0.36f, bodyH * 0.51f),
        size = Size(wheelW, wheelH),
        cornerRadius = CornerRadius(wheelH * 0.4f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(bodyW * 0.16f, bodyH * 0.51f),
        size = Size(wheelW, wheelH),
        cornerRadius = CornerRadius(wheelH * 0.4f)
    )
    // Car chassis
    drawRoundRect(
        color = color,
        topLeft = Offset(-bodyW / 2f, -bodyH / 2f),
        size = Size(bodyW, bodyH),
        cornerRadius = CornerRadius(s * 0.16f)
    )
    // Roof / cockpit outline
    drawRoundRect(
        color = color.copy(alpha = (color.alpha * 1.45f).coerceAtMost(0.32f)),
        topLeft = Offset(-bodyW * 0.20f, -bodyH * 0.34f),
        size = Size(bodyW * 0.42f, bodyH * 0.68f),
        cornerRadius = CornerRadius(s * 0.08f),
        style = Stroke(width = s * 0.06f)
    )
}

private fun DrawScope.drawSumoMotif(s: Float, color: Color) {
    // Wide circular sumo body
    drawCircle(
        color = color,
        radius = s * 0.44f,
        center = Offset.Zero
    )
    // Topknot hair bun
    drawCircle(
        color = color.copy(alpha = (color.alpha * 1.35f).coerceAtMost(0.32f)),
        radius = s * 0.12f,
        center = Offset(0f, -s * 0.46f)
    )
    // Mawashi belt ring
    drawCircle(
        color = color.copy(alpha = (color.alpha * 1.4f).coerceAtMost(0.32f)),
        radius = s * 0.28f,
        center = Offset.Zero,
        style = Stroke(width = s * 0.10f)
    )
    // Side hands
    drawCircle(color = color, radius = s * 0.13f, center = Offset(-s * 0.44f, s * 0.06f))
    drawCircle(color = color, radius = s * 0.13f, center = Offset(s * 0.44f, s * 0.06f))
}

private fun DrawScope.drawFarmerMotif(s: Float, color: Color) {
    // Straw sun hat brim
    drawOval(
        color = color,
        topLeft = Offset(-s * 0.52f, -s * 0.32f),
        size = Size(s * 1.04f, s * 0.64f)
    )
    // Hat crown
    drawCircle(
        color = color.copy(alpha = (color.alpha * 1.4f).coerceAtMost(0.32f)),
        radius = s * 0.26f,
        center = Offset(0f, -s * 0.02f),
        style = Stroke(width = s * 0.08f)
    )
    // Cute overalls shoulder dots
    drawCircle(color = color, radius = s * 0.10f, center = Offset(-s * 0.20f, s * 0.42f))
    drawCircle(color = color, radius = s * 0.10f, center = Offset(s * 0.20f, s * 0.42f))
}

private fun DrawScope.drawHockeyMotif(s: Float, color: Color) {
    // Hockey stick shaft + curved blade
    drawLine(
        color = color,
        start = Offset(-s * 0.42f, -s * 0.46f),
        end = Offset(s * 0.12f, s * 0.34f),
        strokeWidth = s * 0.12f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(s * 0.12f, s * 0.34f),
        end = Offset(s * 0.50f, s * 0.24f),
        strokeWidth = s * 0.14f,
        cap = StrokeCap.Round
    )
    // Air hockey puck
    drawCircle(
        color = color.copy(alpha = (color.alpha * 1.35f).coerceAtMost(0.32f)),
        radius = s * 0.17f,
        center = Offset(-s * 0.24f, s * 0.28f)
    )
}
