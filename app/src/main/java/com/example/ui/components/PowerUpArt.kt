package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared gameplay Power-Up types available across all 6 Player Games 4 modes.
 */
enum class PowerUpType(
    val color: Color,
    val glowColor: Color,
    val darkColor: Color,
    val badgeEmoji: String
) {
    SPEED(
        color = Color(0xFF00E5FF),
        glowColor = Color(0xFF84FFFF),
        darkColor = Color(0xFF006978),
        badgeEmoji = "⚡"
    ),
    BONUS_POINTS(
        color = Color(0xFFFFD54F),
        glowColor = Color(0xFFFFF59D),
        darkColor = Color(0xFF9E6E00),
        badgeEmoji = "★"
    ),
    SHIELD(
        color = Color(0xFF00E676),
        glowColor = Color(0xFF69F0AE),
        darkColor = Color(0xFF006E3B),
        badgeEmoji = "🛡"
    )
}

/**
 * Draws a pulsing, glowing collectible Power-Up orb with crisp vector iconography
 * (Lightning bolt for Speed, 5-point Star for Bonus Points, Emblem for Shield).
 */
fun DrawScope.drawPowerUpOrb(
    center: Offset,
    radius: Float,
    type: PowerUpType,
    timeSec: Float
) {
    val pulse = 1f + sin(timeSec * 6.5f) * 0.08f
    val r = (radius * pulse).coerceAtLeast(8f)

    // Soft outer ambient halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(type.glowColor.copy(alpha = 0.58f), Color.Transparent),
            center = center,
            radius = (r * 2.1f).coerceAtLeast(1f)
        ),
        radius = r * 2.1f,
        center = center
    )

    // Rotating dashed energy ring
    val startAng = (timeSec * 90f) % 360f
    drawArc(
        color = type.glowColor.copy(alpha = 0.9f),
        startAngle = startAng,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(center.x - r * 1.28f, center.y - r * 1.28f),
        size = Size(r * 2.56f, r * 2.56f),
        style = Stroke(width = (r * 0.14f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
    )
    drawArc(
        color = type.glowColor.copy(alpha = 0.9f),
        startAngle = startAng + 180f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(center.x - r * 1.28f, center.y - r * 1.28f),
        size = Size(r * 2.56f, r * 2.56f),
        style = Stroke(width = (r * 0.14f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
    )

    // Glossy orb sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, type.color, type.darkColor),
            center = Offset(center.x - r * 0.25f, center.y - r * 0.25f),
            radius = (r * 1.25f).coerceAtLeast(1f)
        ),
        radius = r,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = r,
        center = center,
        style = Stroke(width = (r * 0.12f).coerceAtLeast(1.5f))
    )

    // Crisp vector icon inside the orb
    when (type) {
        PowerUpType.SPEED -> {
            val bolt = Path().apply {
                moveTo(center.x + r * 0.14f, center.y - r * 0.56f)
                lineTo(center.x - r * 0.36f, center.y + r * 0.06f)
                lineTo(center.x + r * 0.02f, center.y + r * 0.06f)
                lineTo(center.x - r * 0.14f, center.y + r * 0.58f)
                lineTo(center.x + r * 0.38f, center.y - r * 0.08f)
                lineTo(center.x + r * 0.00f, center.y - r * 0.08f)
                close()
            }
            drawPath(bolt, color = Color(0xFF0A1424))
            drawPath(
                bolt,
                color = Color.White,
                style = Stroke(width = (r * 0.08f).coerceAtLeast(1f), join = StrokeJoin.Round)
            )
        }
        PowerUpType.BONUS_POINTS -> {
            val star = Path().apply {
                val outerR = r * 0.58f
                val innerR = r * 0.25f
                for (i in 0 until 10) {
                    val ang = -PI / 2.0 + i * (PI / 5.0)
                    val rad = if (i % 2 == 0) outerR else innerR
                    val px = center.x + (cos(ang) * rad).toFloat()
                    val py = center.y + (sin(ang) * rad).toFloat()
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            drawPath(star, color = Color(0xFF3E2600))
            drawPath(star, color = Color.White.copy(alpha = 0.95f), style = Stroke(width = (r * 0.08f).coerceAtLeast(1f)))
        }
        PowerUpType.SHIELD -> {
            val shield = Path().apply {
                moveTo(center.x, center.y - r * 0.52f)
                lineTo(center.x + r * 0.44f, center.y - r * 0.32f)
                lineTo(center.x + r * 0.38f, center.y + r * 0.12f)
                quadraticTo(center.x + r * 0.24f, center.y + r * 0.40f, center.x, center.y + r * 0.56f)
                quadraticTo(center.x - r * 0.24f, center.y + r * 0.40f, center.x - r * 0.38f, center.y + r * 0.12f)
                lineTo(center.x - r * 0.44f, center.y - r * 0.32f)
                close()
            }
            drawPath(shield, color = Color(0xFF003D21))
            drawPath(
                shield,
                color = Color.White,
                style = Stroke(width = (r * 0.11f).coerceAtLeast(1.2f), join = StrokeJoin.Round)
            )
            // Small shine bar inside shield
            drawLine(
                color = type.glowColor,
                start = Offset(center.x, center.y - r * 0.28f),
                end = Offset(center.x, center.y + r * 0.26f),
                strokeWidth = (r * 0.14f).coerceAtLeast(1.4f),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Draws a shimmering emerald protective barrier ring around a shielded player.
 */
fun DrawScope.drawShieldRing(center: Offset, radius: Float, timeSec: Float) {
    val r = radius.coerceAtLeast(10f)
    val pulse = 1f + sin(timeSec * 8f) * 0.05f
    drawCircle(
        color = Color(0x3300E676),
        radius = r * pulse,
        center = center
    )
    drawCircle(
        color = Color(0xEE69F0AE),
        radius = r * pulse,
        center = center,
        style = Stroke(width = (r * 0.10f).coerceAtLeast(2.2f))
    )
    val spin = (timeSec * 140f) % 360f
    drawArc(
        color = Color.White.copy(alpha = 0.85f),
        startAngle = spin,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(center.x - r * pulse, center.y - r * pulse),
        size = Size(r * 2f * pulse, r * 2f * pulse),
        style = Stroke(width = (r * 0.09f).coerceAtLeast(2f), cap = StrokeCap.Round)
    )
}

/**
 * Draws an electric cyan pulsing aura ring around a speed-boosted player.
 */
fun DrawScope.drawSpeedAura(center: Offset, radius: Float, timeSec: Float) {
    val r = radius.coerceAtLeast(10f)
    val spin = (timeSec * 220f) % 360f
    drawCircle(
        color = Color(0x2800E5FF),
        radius = r * 1.12f,
        center = center
    )
    drawArc(
        color = Color(0xEE84FFFF),
        startAngle = spin,
        sweepAngle = 95f,
        useCenter = false,
        topLeft = Offset(center.x - r * 1.08f, center.y - r * 1.08f),
        size = Size(r * 2.16f, r * 2.16f),
        style = Stroke(width = (r * 0.11f).coerceAtLeast(2.2f), cap = StrokeCap.Round)
    )
    drawArc(
        color = Color(0xEE00E5FF),
        startAngle = spin + 180f,
        sweepAngle = 95f,
        useCenter = false,
        topLeft = Offset(center.x - r * 1.08f, center.y - r * 1.08f),
        size = Size(r * 2.16f, r * 2.16f),
        style = Stroke(width = (r * 0.11f).coerceAtLeast(2.2f), cap = StrokeCap.Round)
    )
}
