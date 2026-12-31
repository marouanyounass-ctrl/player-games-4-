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
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.PaintAccessory
import com.example.model.PaintStyle
import com.example.ui.theme.ArcadeGold
import kotlin.math.PI
import kotlin.math.sin

private val PainterSkin = Color(0xFFFFD8B8)
private val PainterSkinDark = Color(0xFFC88B61)

/**
 * Draws an expressive top-down painter character holding a paint roller dipped
 * in the player's customized color, plus hat/glasses accessories.
 */
fun DrawScope.drawPainterAvatar(
    center: Offset,
    radius: Float,
    facingAngleRad: Float,
    speedRatio: Float,
    style: PaintStyle,
    timeSec: Float = 0f
) {
    val r = radius.coerceAtLeast(10f)
    val deg = (facingAngleRad * 180.0 / PI).toFloat()
    val bob = sin(timeSec * (8f + speedRatio * 10f)) * r * 0.08f * speedRatio.coerceIn(0f, 1f)

    // Ground shadow
    drawCircle(
        color = Color(0x55000000),
        radius = r * 1.12f,
        center = Offset(center.x + r * 0.08f, center.y + r * 0.16f)
    )

    withTransform({
        translate(center.x, center.y)
        rotate(degrees = deg, pivot = Offset.Zero)
    }) {
        // Paint roller held in front of character!
        val rollerX = r * 0.92f + bob
        drawLine(
            color = Color(0xFFCCCCCC),
            start = Offset(r * 0.42f, r * 0.48f),
            end = Offset(rollerX, r * 0.22f),
            strokeWidth = (r * 0.14f).coerceAtLeast(2f),
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = Color(0xFF222530),
            topLeft = Offset(rollerX - r * 0.16f, -r * 0.66f),
            size = Size(r * 0.34f, r * 1.32f),
            cornerRadius = CornerRadius(r * 0.16f)
        )
        drawRoundRect(
            color = style.color.glowColor,
            topLeft = Offset(rollerX - r * 0.12f, -r * 0.60f),
            size = Size(r * 0.26f, r * 1.20f),
            cornerRadius = CornerRadius(r * 0.13f)
        )

        // Shoulders & overalls jacket
        drawOval(
            color = style.color.darkColor,
            topLeft = Offset(-r * 0.66f, -r * 0.88f),
            size = Size(r * 1.32f, r * 1.76f)
        )
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(style.color.glowColor, style.color.color, style.color.darkColor),
                center = Offset(0f, -r * 0.2f),
                radius = (r * 1.2f).coerceAtLeast(1f)
            ),
            topLeft = Offset(-r * 0.58f, -r * 0.80f),
            size = Size(r * 1.16f, r * 1.60f)
        )

        // Hands
        drawCircle(PainterSkin, radius = r * 0.24f, center = Offset(r * 0.48f, r * 0.54f))
        drawCircle(PainterSkin, radius = r * 0.24f, center = Offset(r * 0.36f, -r * 0.56f))

        // Crisp white ring so character pops over their own painted tiles!
        drawCircle(
            color = Color.White,
            radius = r * 0.62f,
            center = Offset(r * 0.04f, 0f),
            style = Stroke(width = (r * 0.11f).coerceAtLeast(1.8f))
        )

        // Head
        val headC = Offset(r * 0.06f, 0f)
        val hr = r * 0.56f
        drawCircle(PainterSkinDark, radius = hr * 1.04f, center = headC)
        drawCircle(PainterSkin, radius = hr, center = headC)

        // Expressive eyes facing forward
        val eyeX = headC.x + hr * 0.44f
        drawCircle(Color(0xFF1A1D28), radius = (hr * 0.15f).coerceAtLeast(1.6f), center = Offset(eyeX, -hr * 0.30f))
        drawCircle(Color(0xFF1A1D28), radius = (hr * 0.15f).coerceAtLeast(1.6f), center = Offset(eyeX, hr * 0.30f))

        // Accessories
        when (style.accessory) {
            PaintAccessory.BERET -> {
                drawOval(
                    color = style.color.darkColor,
                    topLeft = Offset(headC.x - hr * 1.08f, headC.y - hr * 0.92f),
                    size = Size(hr * 1.68f, hr * 1.84f)
                )
                drawOval(
                    color = style.color.color,
                    topLeft = Offset(headC.x - hr * 0.96f, headC.y - hr * 0.80f),
                    size = Size(hr * 1.46f, hr * 1.60f)
                )
                // Beret stem nub
                drawCircle(Color.White.copy(alpha = 0.8f), radius = (hr * 0.15f).coerceAtLeast(1.6f), center = Offset(headC.x - hr * 0.32f, 0f))
            }
            PaintAccessory.CAP -> {
                drawArc(
                    color = style.color.darkColor,
                    startAngle = -85f,
                    sweepAngle = 170f,
                    useCenter = true,
                    topLeft = Offset(headC.x + hr * 0.08f, headC.y - hr * 0.68f),
                    size = Size(hr * 1.25f, hr * 1.36f)
                )
                drawCircle(style.color.color, radius = hr * 0.82f, center = Offset(headC.x - hr * 0.16f, 0f))
                drawCircle(Color.White, radius = (hr * 0.14f).coerceAtLeast(1.5f), center = Offset(headC.x - hr * 0.24f, 0f))
            }
            PaintAccessory.CROWN -> {
                val crown = Path().apply {
                    moveTo(headC.x - hr * 0.25f, -hr * 0.56f)
                    lineTo(headC.x + hr * 0.30f, -hr * 0.68f)
                    lineTo(headC.x + hr * 0.12f, -hr * 0.22f)
                    lineTo(headC.x + hr * 0.45f, 0f)
                    lineTo(headC.x + hr * 0.12f, hr * 0.22f)
                    lineTo(headC.x + hr * 0.30f, hr * 0.68f)
                    lineTo(headC.x - hr * 0.25f, hr * 0.56f)
                    close()
                }
                drawPath(crown, color = ArcadeGold)
                drawPath(crown, color = Color(0xFFB28704), style = Stroke(1.5f))
            }
            PaintAccessory.HEADBAND -> {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(headC.x - hr * 0.12f, headC.y - hr * 0.94f),
                    size = Size(hr * 0.26f, hr * 1.88f),
                    cornerRadius = CornerRadius(hr * 0.12f)
                )
            }
            PaintAccessory.GLASSES -> {
                drawRoundRect(
                    color = Color(0xFF141826),
                    topLeft = Offset(eyeX - hr * 0.16f, headC.y - hr * 0.62f),
                    size = Size(hr * 0.40f, hr * 1.24f),
                    cornerRadius = CornerRadius(hr * 0.14f)
                )
                drawLine(Color.White.copy(alpha = 0.7f), Offset(eyeX - hr * 0.04f, -hr * 0.40f), Offset(eyeX + hr * 0.12f, -hr * 0.20f), 1.6f)
            }
            PaintAccessory.NONE -> Unit
        }
    }
}

/**
 * Live painter character preview badge used inside AccessoriesDialog Paint tab.
 */
@Composable
fun PaintAvatarPreview(
    style: PaintStyle,
    modifier: Modifier = Modifier,
    size: Dp = 58.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFF141932))
            .border(2.dp, style.color.color.copy(alpha = 0.9f), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawPainterAvatar(
                center = Offset(this.size.width * 0.46f, this.size.height * 0.52f),
                radius = (this.size.minDimension * 0.28f).coerceAtLeast(10f),
                facingAngleRad = -0.18f,
                speedRatio = 0.2f,
                style = style,
                timeSec = 0.4f
            )
        }
    }
}
