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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.HockeyAccessory
import com.example.model.HockeyStyle
import com.example.ui.theme.ArcadeGold
import kotlin.math.PI

private val IceWhite = Color(0xFFEAF6FF)
private val IceLight = Color(0xFFCDE7FA)
private val IceEdge = Color(0xFF9AC5E8)
private val RinkRed = Color(0xFFD63845)
private val RinkBlue = Color(0xFF1F66C2)
private val PuckBlack = Color(0xFF181B22)
private val SkinLight = Color(0xFFFFD8B8)

/**
 * Draws a realistic glossy ice-hockey rink with skate marks, center red line,
 * blue lines, faceoff circles, goal creases, and colored goal slots.
 */
fun DrawScope.drawHockeyRink(
    twoPlayerMode: Boolean,
    goalHalfSpan: Float,
    hasTop: Boolean,
    hasBottom: Boolean,
    hasLeft: Boolean,
    hasRight: Boolean,
    topColor: Color,
    bottomColor: Color,
    leftColor: Color,
    rightColor: Color
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val sMin = size.minDimension

    // Bright realistic ice surface gradient
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(IceWhite, IceLight, IceEdge),
            center = Offset(cx, cy),
            radius = (size.maxDimension * 0.68f).coerceAtLeast(1f)
        )
    )

    // Subtle skate blade scratch arcs for ice texture
    drawArc(Color(0x28FFFFFF), -30f, 110f, false, Offset(w * 0.14f, h * 0.18f), Size(w * 0.35f, h * 0.22f), style = Stroke(1.5f))
    drawArc(Color(0x24FFFFFF), 120f, 95f, false, Offset(w * 0.48f, h * 0.54f), Size(w * 0.38f, h * 0.26f), style = Stroke(1.5f))
    drawArc(Color(0x2080A8C8), 20f, 140f, false, Offset(w * 0.25f, h * 0.34f), Size(w * 0.45f, h * 0.30f), style = Stroke(1.2f))

    // Blue attacking zone lines (classic rink markings for 2P)
    if (twoPlayerMode) {
        drawLine(RinkBlue.copy(alpha = 0.65f), Offset(0f, h * 0.28f), Offset(w, h * 0.28f), 4.dp.toPx())
        drawLine(RinkBlue.copy(alpha = 0.65f), Offset(0f, h * 0.72f), Offset(w, h * 0.72f), 4.dp.toPx())
        // Center red line
        drawLine(RinkRed.copy(alpha = 0.78f), Offset(0f, cy), Offset(w, cy), 4.5.dp.toPx())
    } else {
        drawLine(RinkRed.copy(alpha = 0.42f), Offset(0f, cy), Offset(w, cy), 2.5.dp.toPx())
        drawLine(RinkRed.copy(alpha = 0.42f), Offset(cx, 0f), Offset(cx, h), 2.5.dp.toPx())
    }

    // Center faceoff circle & dot
    drawCircle(RinkBlue.copy(alpha = 0.65f), radius = (sMin * 0.16f).coerceAtLeast(10f), center = Offset(cx, cy), style = Stroke(3.dp.toPx()))
    drawCircle(RinkRed.copy(alpha = 0.85f), radius = 6.dp.toPx(), center = Offset(cx, cy))

    // Corner faceoff dots
    if (twoPlayerMode) {
        val dots = listOf(
            Offset(w * 0.22f, h * 0.19f), Offset(w * 0.78f, h * 0.19f),
            Offset(w * 0.22f, h * 0.81f), Offset(w * 0.78f, h * 0.81f)
        )
        for (d in dots) {
            drawCircle(RinkRed.copy(alpha = 0.38f), radius = (sMin * 0.08f).coerceAtLeast(8f), center = d, style = Stroke(1.8.dp.toPx()))
            drawCircle(RinkRed.copy(alpha = 0.75f), radius = 3.5.dp.toPx(), center = d)
        }
    }

    // Goal creases & realistic corded goal slots
    val creaseR = (sMin * 0.20f).coerceAtLeast(16f)
    val gW = 11.dp.toPx()
    if (hasBottom) {
        drawCircle(Color(0x5542A5F5), radius = creaseR, center = Offset(cx, h))
        drawCircle(RinkRed.copy(alpha = 0.75f), radius = creaseR, center = Offset(cx, h), style = Stroke(2.dp.toPx()))
        drawLine(bottomColor, Offset(w * (0.5f - goalHalfSpan), h - 3.dp.toPx()), Offset(w * (0.5f + goalHalfSpan), h - 3.dp.toPx()), gW, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.75f), Offset(w * (0.5f - goalHalfSpan), h - 3.dp.toPx()), Offset(w * (0.5f + goalHalfSpan), h - 3.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
    }
    if (hasTop) {
        drawCircle(Color(0x5542A5F5), radius = creaseR, center = Offset(cx, 0f))
        drawCircle(RinkRed.copy(alpha = 0.75f), radius = creaseR, center = Offset(cx, 0f), style = Stroke(2.dp.toPx()))
        drawLine(topColor, Offset(w * (0.5f - goalHalfSpan), 3.dp.toPx()), Offset(w * (0.5f + goalHalfSpan), 3.dp.toPx()), gW, StrokeCap.Round)
        drawLine(Color.White.copy(alpha = 0.75f), Offset(w * (0.5f - goalHalfSpan), 3.dp.toPx()), Offset(w * (0.5f + goalHalfSpan), 3.dp.toPx()), 2.dp.toPx(), StrokeCap.Round)
    }
    if (hasLeft) {
        drawCircle(Color(0x5542A5F5), radius = creaseR * 0.85f, center = Offset(0f, cy))
        drawCircle(RinkRed.copy(alpha = 0.75f), radius = creaseR * 0.85f, center = Offset(0f, cy), style = Stroke(2.dp.toPx()))
        drawLine(leftColor, Offset(3.dp.toPx(), h * (0.5f - goalHalfSpan)), Offset(3.dp.toPx(), h * (0.5f + goalHalfSpan)), gW, StrokeCap.Round)
    }
    if (hasRight) {
        drawCircle(Color(0x5542A5F5), radius = creaseR * 0.85f, center = Offset(w, cy))
        drawCircle(RinkRed.copy(alpha = 0.75f), radius = creaseR * 0.85f, center = Offset(w, cy), style = Stroke(2.dp.toPx()))
        drawLine(rightColor, Offset(w - 3.dp.toPx(), h * (0.5f - goalHalfSpan)), Offset(w - 3.dp.toPx(), h * (0.5f + goalHalfSpan)), gW, StrokeCap.Round)
    }
}

/**
 * Draws a realistic matte-black vulcanized rubber hockey puck with beveled edge & highlight.
 */
fun DrawScope.drawHockeyPuck(center: Offset, radius: Float) {
    val r = radius.coerceAtLeast(6f)
    // Ice shadow
    drawCircle(Color(0x45000000), radius = r * 1.05f, center = Offset(center.x + 2f, center.y + 4f))
    // Outer rubber body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF424756), PuckBlack),
            center = Offset(center.x - r * 0.26f, center.y - r * 0.26f),
            radius = (r * 1.4f).coerceAtLeast(1f)
        ),
        radius = r,
        center = center
    )
    // Beveled inner rim ring
    drawCircle(Color(0x66FFFFFF), radius = r * 0.72f, center = center, style = Stroke(1.6f))
    drawCircle(Color(0xFF0A0C10), radius = r, center = center, style = Stroke(2.dp.toPx()))
    // Subtle specular gleam
    drawArc(
        color = Color.White.copy(alpha = 0.55f),
        startAngle = 200f,
        sweepAngle = 70f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.78f, center.y - r * 0.78f),
        size = Size(r * 1.56f, r * 1.56f),
        style = Stroke(2f, cap = StrokeCap.Round)
    )
}

/**
 * Draws a detailed top-down ice-hockey striker player with jersey shoulders,
 * gloved hands, curved hockey stick, helmet, and custom HockeyAccessory gear.
 */
fun DrawScope.drawHockeyPlayer(
    center: Offset,
    radius: Float,
    facingAngleRad: Float,
    style: HockeyStyle
) {
    val r = radius.coerceAtLeast(10f)
    val deg = (facingAngleRad * 180.0 / PI).toFloat()

    // Ground shadow
    drawCircle(Color(0x48000000), radius = r * 1.06f, center = Offset(center.x + 2f, center.y + 4f))

    withTransform({
        translate(center.x, center.y)
        rotate(degrees = deg, pivot = Offset.Zero)
    }) {
        // Hockey stick extending slightly along the side/front of striker
        drawLine(
            color = Color(0xFF3E2723),
            start = Offset(-r * 0.1f, r * 0.64f),
            end = Offset(r * 0.96f, r * 0.52f),
            strokeWidth = (r * 0.18f).coerceAtLeast(2.5f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFF1A1D24),
            start = Offset(r * 0.94f, r * 0.52f),
            end = Offset(r * 1.06f, r * 0.10f),
            strokeWidth = (r * 0.22f).coerceAtLeast(3f),
            cap = StrokeCap.Round
        )

        // Team jersey broad pads / shoulders
        drawRoundRect(
            color = style.color.darkColor,
            topLeft = Offset(-r * 0.56f, -r * 0.96f),
            size = Size(r * 1.08f, r * 1.92f),
            cornerRadius = CornerRadius(r * 0.44f)
        )
        drawRoundRect(
            color = style.color.color,
            topLeft = Offset(-r * 0.50f, -r * 0.90f),
            size = Size(r * 0.96f, r * 1.80f),
            cornerRadius = CornerRadius(r * 0.40f)
        )
        // White jersey shoulder stripes
        drawRect(Color.White.copy(alpha = 0.85f), Offset(-r * 0.14f, -r * 0.88f), Size(r * 0.24f, r * 1.76f))

        // Captain C golden badge on shoulder
        if (style.accessory == HockeyAccessory.CAPTAIN_C) {
            drawCircle(ArcadeGold, radius = (r * 0.22f).coerceAtLeast(3f), center = Offset(r * 0.18f, -r * 0.48f))
            drawCircle(style.color.darkColor, radius = (r * 0.11f).coerceAtLeast(1.5f), center = Offset(r * 0.21f, -r * 0.48f))
        }

        // Gloved hands
        drawCircle(style.color.darkColor, radius = r * 0.24f, center = Offset(r * 0.48f, r * 0.58f))
        drawCircle(style.color.darkColor, radius = r * 0.24f, center = Offset(r * 0.48f, -r * 0.58f))

        // Head / Helmet
        val hr = r * 0.52f
        val headC = Offset(r * 0.08f, 0f)
        if (style.accessory == HockeyAccessory.NONE || style.accessory == HockeyAccessory.SCARF) {
            drawCircle(SkinLight, radius = hr, center = headC)
            drawCircle(Color(0xFF1A1D28), radius = (hr * 0.14f).coerceAtLeast(1.5f), center = Offset(headC.x + hr * 0.44f, -hr * 0.30f))
            drawCircle(Color(0xFF1A1D28), radius = (hr * 0.14f).coerceAtLeast(1.5f), center = Offset(headC.x + hr * 0.44f, hr * 0.30f))
        } else {
            // Hockey Helmet shell
            drawCircle(Color(0xFF111520), radius = hr * 1.06f, center = headC)
            drawCircle(style.color.color, radius = hr * 0.94f, center = headC)
            drawArc(
                color = Color.White.copy(alpha = 0.5f),
                startAngle = 140f,
                sweepAngle = 95f,
                useCenter = false,
                topLeft = Offset(headC.x - hr * 0.72f, headC.y - hr * 0.72f),
                size = Size(hr * 1.44f, hr * 1.44f),
                style = Stroke(2f, cap = StrokeCap.Round)
            )
            // Face visor shield
            if (style.accessory == HockeyAccessory.VISOR) {
                drawArc(
                    color = Color(0xAA80D8FF),
                    startAngle = -68f,
                    sweepAngle = 136f,
                    useCenter = true,
                    topLeft = Offset(headC.x - hr * 0.94f, headC.y - hr * 0.94f),
                    size = Size(hr * 1.88f, hr * 1.88f)
                )
            }
        }

        // Scarf tails trailing behind
        if (style.accessory == HockeyAccessory.SCARF) {
            drawLine(ArcadeGold, Offset(-r * 0.36f, -r * 0.18f), Offset(-r * 1.05f, -r * 0.38f), (r * 0.18f).coerceAtLeast(2.5f), StrokeCap.Round)
            drawLine(Color.White, Offset(-r * 0.36f, r * 0.18f), Offset(-r * 0.98f, r * 0.32f), (r * 0.16f).coerceAtLeast(2.2f), StrokeCap.Round)
        }

        // Crown resting atop helmet
        if (style.accessory == HockeyAccessory.CROWN) {
            drawRoundRect(
                color = ArcadeGold,
                topLeft = Offset(headC.x - hr * 0.36f, headC.y - hr * 0.42f),
                size = Size(hr * 0.72f, hr * 0.84f),
                cornerRadius = CornerRadius(4f)
            )
            drawCircle(Color(0xFFFF3B5C), radius = (hr * 0.14f).coerceAtLeast(1.8f), center = headC)
        }

        // Crisp striker border for unmistakable collision readability
        drawCircle(
            color = Color.White.copy(alpha = 0.72f),
            radius = r * 0.98f,
            center = Offset.Zero,
            style = Stroke(width = 1.8f)
        )
    }
}

/**
 * Live Hockey striker preview badge used inside AccessoriesDialog Hockey tab.
 */
@Composable
fun HockeyPlayerPreview(
    style: HockeyStyle,
    modifier: Modifier = Modifier,
    size: Dp = 58.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(IceLight)
            .border(2.dp, style.color.color.copy(alpha = 0.9f), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawHockeyPlayer(
                center = Offset(this.size.width * 0.48f, this.size.height * 0.50f),
                radius = (this.size.minDimension * 0.32f).coerceAtLeast(10f),
                facingAngleRad = -0.32f,
                style = style
            )
        }
    }
}
