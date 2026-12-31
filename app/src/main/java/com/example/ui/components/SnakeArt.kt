package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.SnakeAccessory
import com.example.model.SnakePattern
import com.example.model.SnakeStyle
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.ArcadeGold
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class SnakeFruitType(val points: Int, val growthLen: Float, val isBonus: Boolean) {
    RED_APPLE(10, 0.032f, false),
    GREEN_APPLE(12, 0.034f, false),
    PURPLE_GRAPES(15, 0.038f, false),
    GREEN_GRAPES(15, 0.038f, false),
    LEMON(18, 0.042f, false),
    PINEAPPLE(30, 0.056f, true)
}

/**
 * Draws a crisp, richly detailed fruit sprite directly on a Compose Canvas.
 */
fun DrawScope.drawSnakeFruit(
    type: SnakeFruitType,
    center: Offset,
    radius: Float,
    timeSec: Float
) {
    val r = radius.coerceAtLeast(5f)
    val pulse = 1f + sin(timeSec * 4.5f + center.x * 0.02f) * 0.05f
    val fr = r * pulse

    // Subtle soft ambient glow behind each fruit (golden halo on Pineapple!)
    val glowColor = when (type) {
        SnakeFruitType.PINEAPPLE -> ArcadeGold
        SnakeFruitType.RED_APPLE -> Color(0xFFFF4D6D)
        SnakeFruitType.GREEN_APPLE -> Color(0xFF76FF03)
        SnakeFruitType.PURPLE_GRAPES -> Color(0xFFBA68C8)
        SnakeFruitType.GREEN_GRAPES -> Color(0xFF69F0AE)
        SnakeFruitType.LEMON -> Color(0xFFFFEE58)
    }
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = if (type.isBonus) 0.48f else 0.28f), Color.Transparent),
            center = center,
            radius = (fr * (if (type.isBonus) 2.5f else 2.0f)).coerceAtLeast(1f)
        ),
        radius = fr * (if (type.isBonus) 2.5f else 2.0f),
        center = center
    )

    when (type) {
        SnakeFruitType.RED_APPLE, SnakeFruitType.GREEN_APPLE -> {
            val bodyMain = if (type == SnakeFruitType.RED_APPLE) Color(0xFFE53935) else Color(0xFF55C736)
            val bodyDark = if (type == SnakeFruitType.RED_APPLE) Color(0xFF9B1C1C) else Color(0xFF2E7D1B)
            val bodyLight = if (type == SnakeFruitType.RED_APPLE) Color(0xFFFF7979) else Color(0xFFA9F37B)

            // Twin-lobe plump apple body
            drawOval(
                color = bodyDark,
                topLeft = Offset(center.x - fr * 0.94f, center.y - fr * 0.68f),
                size = Size(fr * 1.15f, fr * 1.56f)
            )
            drawOval(
                color = bodyMain,
                topLeft = Offset(center.x - fr * 0.20f, center.y - fr * 0.68f),
                size = Size(fr * 1.14f, fr * 1.56f)
            )
            drawCircle(
                color = bodyMain,
                radius = fr * 0.72f,
                center = Offset(center.x - fr * 0.28f, center.y + fr * 0.04f)
            )
            // Glossy shine
            drawOval(
                color = bodyLight.copy(alpha = 0.78f),
                topLeft = Offset(center.x - fr * 0.62f, center.y - fr * 0.46f),
                size = Size(fr * 0.34f, fr * 0.56f)
            )
            // Woody stem
            drawLine(
                color = Color(0xFF6D4C41),
                start = Offset(center.x, center.y - fr * 0.58f),
                end = Offset(center.x + fr * 0.14f, center.y - fr * 1.08f),
                strokeWidth = (fr * 0.18f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
            // Crisp green leaf
            val leaf = Path().apply {
                moveTo(center.x + fr * 0.06f, center.y - fr * 0.80f)
                quadraticTo(
                    center.x + fr * 0.62f, center.y - fr * 1.18f,
                    center.x + fr * 0.72f, center.y - fr * 0.68f
                )
                quadraticTo(
                    center.x + fr * 0.36f, center.y - fr * 0.54f,
                    center.x + fr * 0.06f, center.y - fr * 0.80f
                )
            }
            drawPath(leaf, color = Color(0xFF2ECC71))
        }

        SnakeFruitType.PURPLE_GRAPES, SnakeFruitType.GREEN_GRAPES -> {
            val gMain = if (type == SnakeFruitType.PURPLE_GRAPES) Color(0xFF8E24AA) else Color(0xFF7CB342)
            val gLight = if (type == SnakeFruitType.PURPLE_GRAPES) Color(0xFFE1BEE7) else Color(0xFFDCEDC8)
            val gDark = if (type == SnakeFruitType.PURPLE_GRAPES) Color(0xFF4A148C) else Color(0xFF33691E)

            // Stem + curled leaf
            drawLine(
                color = Color(0xFF6D4C41),
                start = Offset(center.x, center.y - fr * 0.55f),
                end = Offset(center.x + fr * 0.08f, center.y - fr * 1.08f),
                strokeWidth = (fr * 0.17f).coerceAtLeast(1.6f),
                cap = StrokeCap.Round
            )
            val leaf = Path().apply {
                moveTo(center.x + fr * 0.04f, center.y - fr * 0.90f)
                quadraticTo(center.x - fr * 0.56f, center.y - fr * 1.16f, center.x - fr * 0.58f, center.y - fr * 0.66f)
                quadraticTo(center.x - fr * 0.24f, center.y - fr * 0.56f, center.x + fr * 0.04f, center.y - fr * 0.90f)
            }
            drawPath(leaf, color = Color(0xFF43A047))

            // 6 stacked grape berries forming a classic bunch
            val br = fr * 0.36f
            val offsets = listOf(
                Offset(-0.38f, -0.34f), Offset(0.0f, -0.38f), Offset(0.38f, -0.34f),
                Offset(-0.22f, 0.08f), Offset(0.22f, 0.08f),
                Offset(0.0f, 0.52f)
            )
            offsets.forEach { o ->
                val p = Offset(center.x + o.x * fr, center.y + o.y * fr)
                drawCircle(color = gDark, radius = br, center = Offset(p.x, p.y + br * 0.14f))
                drawCircle(color = gMain, radius = br * 0.96f, center = p)
                drawCircle(
                    color = gLight.copy(alpha = 0.8f),
                    radius = br * 0.28f,
                    center = Offset(p.x - br * 0.28f, p.y - br * 0.28f)
                )
            }
        }

        SnakeFruitType.PINEAPPLE -> {
            // Spiky green leaf crown on top
            val crownBase = Offset(center.x, center.y - fr * 0.54f)
            val crownPaths = listOf(-0.48f, -0.22f, 0f, 0.22f, 0.48f)
            crownPaths.forEachIndexed { idx, tilt ->
                val hScale = if (idx == 2) 1.32f else if (idx == 1 || idx == 3) 1.15f else 0.92f
                val blade = Path().apply {
                    moveTo(crownBase.x - fr * 0.15f, crownBase.y)
                    lineTo(crownBase.x + tilt * fr * 1.1f, crownBase.y - fr * 0.72f * hScale)
                    lineTo(crownBase.x + fr * 0.15f, crownBase.y)
                    close()
                }
                drawPath(blade, color = if (idx % 2 == 0) Color(0xFF2E7D32) else Color(0xFF66BB6A))
            }

            // Golden oval body
            val bodyTopLeft = Offset(center.x - fr * 0.72f, center.y - fr * 0.60f)
            val bodySize = Size(fr * 1.44f, fr * 1.62f)
            drawOval(color = Color(0xFFF9A825), topLeft = bodyTopLeft, size = bodySize)
            drawOval(
                color = Color(0xFFFFD54F),
                topLeft = Offset(center.x - fr * 0.58f, center.y - fr * 0.50f),
                size = Size(fr * 1.12f, fr * 1.36f)
            )
            // Crisp diagonal diamond cross-hatch pattern
            val lineCol = Color(0xFFBF6D00).copy(alpha = 0.72f)
            val sw = (fr * 0.10f).coerceAtLeast(1.2f)
            listOf(-0.34f, 0f, 0.34f).forEach { off ->
                drawLine(
                    color = lineCol,
                    start = Offset(center.x + (off - 0.38f) * fr, center.y - 0.25f * fr),
                    end = Offset(center.x + (off + 0.32f) * fr, center.y + 0.62f * fr),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = lineCol,
                    start = Offset(center.x + (off + 0.38f) * fr, center.y - 0.25f * fr),
                    end = Offset(center.x + (off - 0.32f) * fr, center.y + 0.62f * fr),
                    strokeWidth = sw,
                    cap = StrokeCap.Round
                )
            }
            // Tiny golden specular spark
            drawCircle(
                color = Color.White.copy(alpha = 0.7f),
                radius = (fr * 0.18f).coerceAtLeast(1.5f),
                center = Offset(center.x - fr * 0.30f, center.y - fr * 0.22f)
            )
        }

        SnakeFruitType.LEMON -> {
            withTransform({
                rotate(degrees = -22f, pivot = center)
            }) {
                // Subtle pointed lemon tips
                drawCircle(Color(0xFFFBC02D), radius = fr * 0.30f, center = Offset(center.x - fr * 0.90f, center.y))
                drawCircle(Color(0xFFFBC02D), radius = fr * 0.30f, center = Offset(center.x + fr * 0.90f, center.y))
                // Bright yellow oval body
                drawOval(
                    color = Color(0xFFFFEA00),
                    topLeft = Offset(center.x - fr * 0.94f, center.y - fr * 0.66f),
                    size = Size(fr * 1.88f, fr * 1.32f)
                )
                // Glossy curved highlight
                drawOval(
                    color = Color.White.copy(alpha = 0.62f),
                    topLeft = Offset(center.x - fr * 0.52f, center.y - fr * 0.44f),
                    size = Size(fr * 0.85f, fr * 0.32f)
                )
                // Subtle citrus pores
                drawCircle(Color(0xFFF9A825), radius = (fr * 0.08f).coerceAtLeast(1f), center = Offset(center.x + fr * 0.34f, center.y + fr * 0.22f))
                drawCircle(Color(0xFFF9A825), radius = (fr * 0.07f).coerceAtLeast(1f), center = Offset(center.x + fr * 0.10f, center.y + fr * 0.32f))
            }
        }
    }
}

/**
 * Draws a rich, expressive snake head (with directional snout, food-tracking pupils,
 * optional flicking forked red tongue, forehead scale, and custom accessory/hat).
 */
fun DrawScope.drawSnakeHead(
    center: Offset,
    headRadius: Float,
    angleRad: Float,
    style: SnakeStyle,
    lookTarget: Offset? = null,
    tongueExtend: Float = 0f
) {
    val hr = headRadius.coerceAtLeast(6f)
    val deg = (angleRad * 180.0 / PI).toFloat()

    // Compute subtle eye pupil look direction in local head space
    var pupilLocalX = 0.26f
    var pupilLocalY = 0f
    if (lookTarget != null) {
        val worldAngle = atan2(lookTarget.y - center.y, lookTarget.x - center.x)
        var rel = worldAngle - angleRad
        while (rel > PI) rel -= (2.0 * PI).toFloat()
        while (rel < -PI) rel += (2.0 * PI).toFloat()
        pupilLocalX = cos(rel) * 0.32f
        pupilLocalY = sin(rel) * 0.32f
    }

    withTransform({
        translate(center.x, center.y)
        rotate(degrees = deg, pivot = Offset.Zero)
    }) {
        // Optional Scarf tucked right behind the neck
        if (style.accessory == SnakeAccessory.SCARF) {
            drawRoundRect(
                color = Color(0xFFFF4D6D),
                topLeft = Offset(-hr * 1.10f, -hr * 0.88f),
                size = Size(hr * 0.56f, hr * 1.76f),
                cornerRadius = CornerRadius(hr * 0.28f)
            )
            // White scarf stripe
            drawRoundRect(
                color = Color.White.copy(alpha = 0.85f),
                topLeft = Offset(-hr * 0.90f, -hr * 0.86f),
                size = Size(hr * 0.14f, hr * 1.72f),
                cornerRadius = CornerRadius(hr * 0.08f)
            )
            // Waving scarf tail fluttering out
            val tail = Path().apply {
                moveTo(-hr * 0.96f, hr * 0.72f)
                lineTo(-hr * 1.72f, hr * 1.05f)
                lineTo(-hr * 1.56f, hr * 0.55f)
                close()
            }
            drawPath(tail, color = Color(0xFFFF4D6D))
        }

        // Flicking forked red tongue coming from the snout!
        if (tongueExtend > 0.05f) {
            val tLen = hr * (0.45f + tongueExtend * 0.95f)
            val baseX = hr * 0.98f
            val tipX = baseX + tLen
            val sw = (hr * 0.15f).coerceAtLeast(1.8f)
            drawLine(
                color = Color(0xFFFF1744),
                start = Offset(baseX, 0f),
                end = Offset(tipX, 0f),
                strokeWidth = sw,
                cap = StrokeCap.Round
            )
            val forkLen = hr * 0.34f * tongueExtend.coerceIn(0.4f, 1f)
            drawLine(
                color = Color(0xFFFF1744),
                start = Offset(tipX, 0f),
                end = Offset(tipX + forkLen, -forkLen * 0.78f),
                strokeWidth = sw * 0.85f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFFF1744),
                start = Offset(tipX, 0f),
                end = Offset(tipX + forkLen, forkLen * 0.78f),
                strokeWidth = sw * 0.85f,
                cap = StrokeCap.Round
            )
        }

        // Soft outer shadow aura around head
        drawOval(
            color = style.color.color.copy(alpha = 0.28f),
            topLeft = Offset(-hr * 1.18f, -hr * 1.06f),
            size = Size(hr * 2.52f, hr * 2.12f)
        )

        // Expressive tapered oval snake head
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(style.color.glowColor, style.color.color, style.color.darkColor),
                start = Offset(hr * 1.1f, -hr * 0.5f),
                end = Offset(-hr * 1.1f, hr * 0.9f)
            ),
            topLeft = Offset(-hr * 1.02f, -hr * 0.92f),
            size = Size(hr * 2.26f, hr * 1.84f)
        )
        drawOval(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = Offset(-hr * 1.02f, -hr * 0.92f),
            size = Size(hr * 2.26f, hr * 1.84f),
            style = Stroke(width = (hr * 0.11f).coerceAtLeast(1.2f))
        )

        // Subtle diamond forehead scale mark
        val mark = Path().apply {
            moveTo(-hr * 0.45f, 0f)
            lineTo(-hr * 0.10f, -hr * 0.28f)
            lineTo(hr * 0.18f, 0f)
            lineTo(-hr * 0.10f, hr * 0.28f)
            close()
        }
        drawPath(mark, color = style.color.patternColor.copy(alpha = 0.65f))

        // Tiny nostrils on snout
        val nr = (hr * 0.08f).coerceAtLeast(1f)
        drawCircle(style.color.darkColor, radius = nr, center = Offset(hr * 0.90f, -hr * 0.24f))
        drawCircle(style.color.darkColor, radius = nr, center = Offset(hr * 0.90f, hr * 0.24f))

        // Glossy Eyes with dynamic pupils tracking food!
        val eyeX = hr * 0.36f
        val eyeOffY = hr * 0.46f
        val eyeR = (hr * 0.32f).coerceAtLeast(2.6f)
        val pupilR = (eyeR * 0.54f).coerceAtLeast(1.5f)
        listOf(-eyeOffY, eyeOffY).forEach { ey ->
            val ec = Offset(eyeX, ey)
            drawCircle(Color.White, radius = eyeR, center = ec)
            drawCircle(ArcadeBgDeep, radius = eyeR, center = ec, style = Stroke((hr * 0.06f).coerceAtLeast(0.8f)))
            val pc = Offset(
                ec.x + pupilLocalX * eyeR,
                ec.y + pupilLocalY * eyeR
            )
            drawCircle(ArcadeBgDeep, radius = pupilR, center = pc)
            drawCircle(
                Color.White,
                radius = (pupilR * 0.38f).coerceAtLeast(0.8f),
                center = Offset(pc.x - pupilR * 0.28f, pc.y - pupilR * 0.28f)
            )
        }

        // Accessory rendered on top of head
        when (style.accessory) {
            SnakeAccessory.GLASSES -> {
                val frame = Color(0xFF141824)
                val lens = Color(0xFF212B45)
                drawLine(frame, Offset(eyeX, -eyeOffY * 0.32f), Offset(eyeX, eyeOffY * 0.32f), (hr * 0.14f).coerceAtLeast(1.5f))
                listOf(-eyeOffY, eyeOffY).forEach { ey ->
                    drawRoundRect(
                        color = lens,
                        topLeft = Offset(eyeX - eyeR * 0.92f, ey - eyeR * 1.15f),
                        size = Size(eyeR * 1.84f, eyeR * 2.3f),
                        cornerRadius = CornerRadius(eyeR * 0.55f)
                    )
                    drawRoundRect(
                        color = frame,
                        topLeft = Offset(eyeX - eyeR * 0.92f, ey - eyeR * 1.15f),
                        size = Size(eyeR * 1.84f, eyeR * 2.3f),
                        cornerRadius = CornerRadius(eyeR * 0.55f),
                        style = Stroke(width = (hr * 0.12f).coerceAtLeast(1.2f))
                    )
                    // Lens diagonal glint
                    drawLine(
                        color = Color.White.copy(alpha = 0.65f),
                        start = Offset(eyeX + eyeR * 0.2f, ey - eyeR * 0.6f),
                        end = Offset(eyeX - eyeR * 0.3f, ey + eyeR * 0.3f),
                        strokeWidth = (hr * 0.08f).coerceAtLeast(1f),
                        cap = StrokeCap.Round
                    )
                }
            }

            SnakeAccessory.CROWN -> {
                val crown = Path().apply {
                    moveTo(-hr * 0.62f, -hr * 0.62f)
                    lineTo(-hr * 0.52f, hr * 0.62f)
                    lineTo(-hr * 0.12f, hr * 0.48f)
                    lineTo(-hr * 0.22f, hr * 0.0f)
                    lineTo(-hr * 0.12f, -hr * 0.48f)
                    lineTo(-hr * 0.52f, -hr * 0.62f)
                    close()
                }
                val royalCrown = Path().apply {
                    moveTo(-hr * 0.35f, -hr * 0.64f)
                    lineTo(-hr * 0.35f, hr * 0.64f)
                    lineTo(-hr * 0.92f, hr * 0.56f)
                    lineTo(-hr * 0.66f, hr * 0.24f)
                    lineTo(-hr * 1.02f, 0f)
                    lineTo(-hr * 0.66f, -hr * 0.24f)
                    lineTo(-hr * 0.92f, -hr * 0.56f)
                    close()
                }
                drawPath(royalCrown, color = ArcadeGold)
                drawPath(royalCrown, color = Color(0xFFB8860B), style = Stroke(width = (hr * 0.09f).coerceAtLeast(1f), join = StrokeJoin.Round))
                drawCircle(Color(0xFFFF3B5C), radius = (hr * 0.14f).coerceAtLeast(1.5f), center = Offset(-hr * 0.56f, 0f))
                drawCircle(Color(0xFF29B6F6), radius = (hr * 0.11f).coerceAtLeast(1.2f), center = Offset(-hr * 0.56f, -hr * 0.34f))
                drawCircle(Color(0xFF29B6F6), radius = (hr * 0.11f).coerceAtLeast(1.2f), center = Offset(-hr * 0.56f, hr * 0.34f))
                // Remove unused temp path warning visually (kept clean)
                crown.reset()
            }

            SnakeAccessory.PARTY_HAT -> {
                val cone = Path().apply {
                    moveTo(-hr * 0.12f, -hr * 0.58f)
                    lineTo(-hr * 0.12f, hr * 0.58f)
                    lineTo(-hr * 1.38f, 0f)
                    close()
                }
                drawPath(cone, color = Color(0xFFFF4081))
                drawLine(Color(0xFFFFEA00), Offset(-hr * 0.48f, -hr * 0.40f), Offset(-hr * 0.48f, hr * 0.40f), (hr * 0.14f).coerceAtLeast(1.4f))
                drawLine(Color(0xFF00E5FF), Offset(-hr * 0.86f, -hr * 0.24f), Offset(-hr * 0.86f, hr * 0.24f), (hr * 0.13f).coerceAtLeast(1.3f))
                drawCircle(Color(0xFFFFEA00), radius = (hr * 0.22f).coerceAtLeast(2f), center = Offset(-hr * 1.40f, 0f))
            }

            SnakeAccessory.CAP -> {
                // Sporty cap dome + forward brim
                drawOval(
                    color = Color(0xFF22283A),
                    topLeft = Offset(-hr * 0.82f, -hr * 0.66f),
                    size = Size(hr * 1.05f, hr * 1.32f)
                )
                drawOval(
                    color = Color(0xFFFF5252),
                    topLeft = Offset(-hr * 0.65f, -hr * 0.58f),
                    size = Size(hr * 0.72f, hr * 1.16f)
                )
                drawRoundRect(
                    color = Color(0xFF22283A),
                    topLeft = Offset(hr * 0.02f, -hr * 0.56f),
                    size = Size(hr * 0.68f, hr * 1.12f),
                    cornerRadius = CornerRadius(hr * 0.45f)
                )
                drawCircle(Color.White, radius = (hr * 0.12f).coerceAtLeast(1.4f), center = Offset(-hr * 0.34f, 0f))
            }

            SnakeAccessory.NONE, SnakeAccessory.SCARF -> Unit
        }
    }
}

/**
 * Draws the selected back-scale pattern mark inside a segment already translated & rotated
 * along the snake body tangent.
 */
fun DrawScope.drawSnakePatternMark(segRadius: Float, style: SnakeStyle) {
    val r = segRadius.coerceAtLeast(2f)
    when (style.pattern) {
        SnakePattern.SPOTS -> {
            drawOval(
                color = style.color.patternColor.copy(alpha = 0.88f),
                topLeft = Offset(-r * 0.42f, -r * 0.56f),
                size = Size(r * 0.84f, r * 1.12f)
            )
            drawCircle(
                color = style.color.glowColor.copy(alpha = 0.36f),
                radius = (r * 0.22f).coerceAtLeast(1f),
                center = Offset(r * 0.08f, -r * 0.20f)
            )
        }
        SnakePattern.STRIPES -> {
            drawRoundRect(
                color = style.color.patternColor.copy(alpha = 0.90f),
                topLeft = Offset(-r * 0.24f, -r * 0.86f),
                size = Size(r * 0.48f, r * 1.72f),
                cornerRadius = CornerRadius(r * 0.18f)
            )
        }
        SnakePattern.DIAMONDS -> {
            val diamond = Path().apply {
                moveTo(r * 0.58f, 0f)
                lineTo(0f, -r * 0.64f)
                lineTo(-r * 0.58f, 0f)
                lineTo(0f, r * 0.64f)
                close()
            }
            drawPath(diamond, color = style.color.patternColor.copy(alpha = 0.90f))
            drawPath(
                diamond,
                color = style.color.darkColor.copy(alpha = 0.45f),
                style = Stroke(width = (r * 0.12f).coerceAtLeast(1f))
            )
        }
        SnakePattern.SOLID -> {
            drawCircle(
                color = style.color.glowColor.copy(alpha = 0.24f),
                radius = (r * 0.34f).coerceAtLeast(1f),
                center = Offset(0f, -r * 0.22f)
            )
        }
    }
}

/**
 * Live interactive snake head + curved patterned body preview badge used inside AccessoriesDialog.
 */
@Composable
fun SnakeHeadPreview(
    style: SnakeStyle,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF0E1328))
            .border(1.8.dp, style.color.color.copy(alpha = 0.88f), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val hr = (this.size.minDimension * 0.23f).coerceAtLeast(6.5f)
            val bodyR = hr * 0.82f
            // Small curved tail segments so players instantly see the selected back pattern!
            val segs = listOf(
                Triple(Offset(w * 0.22f, h * 0.72f), bodyR * 0.62f, -38f),
                Triple(Offset(w * 0.34f, h * 0.64f), bodyR * 0.78f, -24f),
                Triple(Offset(w * 0.46f, h * 0.56f), bodyR * 0.92f, -14f)
            )
            for ((pos, sr, _) in segs) {
                drawCircle(color = style.color.darkColor, radius = sr * 1.12f, center = pos)
            }
            for ((idx, triple) in segs.withIndex()) {
                val (pos, sr, angDeg) = triple
                drawCircle(color = style.color.color, radius = sr, center = pos)
                if (idx == 0 || idx == 2) {
                    withTransform({
                        translate(pos.x, pos.y)
                        rotate(degrees = angDeg, pivot = Offset.Zero)
                    }) {
                        drawSnakePatternMark(sr, style)
                    }
                }
            }
            drawSnakeHead(
                center = Offset(w * 0.61f, h * 0.48f),
                headRadius = hr,
                angleRad = -0.18f,
                style = style,
                lookTarget = Offset(w * 0.98f, h * 0.38f),
                tongueExtend = 0.65f
            )
        }
    }
}

/**
 * Helper to compute distance cleanly in DrawScope callers.
 */
fun distOffsets(a: Offset, b: Offset): Float = hypot(a.x - b.x, a.y - b.y)
