package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.RaceStyle
import com.example.model.RaceVehicleType
import com.example.ui.theme.ArcadeGold
import kotlin.math.abs

private val AsphaltDark = Color(0xFF1F232C)
private val AsphaltMid = Color(0xFF2D3340)
private val GrassOuter = Color(0xFF2B6B38)
private val GrassLight = Color(0xFF3E8E4A)
private val CurbRed = Color(0xFFE53935)
private val CurbWhite = Color(0xFFF5F5F5)

/**
 * Draws a rich, long top-down racing circuit highway with grass shoulders,
 * red-and-white racing curbs, dark asphalt, scrolling lane dashes, start grid & checkered finish.
 */
fun DrawScope.drawRaceTrack(
    laneCount: Int,
    scrollOffset: Float,
    startX: Float,
    finishX: Float
) {
    val w = size.width
    val h = size.height
    val shoulderH = (h * 0.085f).coerceIn(6f, 16f)
    val curbH = (h * 0.042f).coerceIn(4f, 8f)
    val roadTop = shoulderH + curbH
    val roadBottom = h - shoulderH - curbH
    val roadH = (roadBottom - roadTop).coerceAtLeast(20f)
    val laneH = roadH / laneCount.coerceAtLeast(1)

    // Green grass track shoulders
    drawRect(
        brush = Brush.verticalGradient(listOf(GrassLight, GrassOuter)),
        topLeft = Offset.Zero,
        size = Size(w, h)
    )

    // Asphalt highway bed
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(AsphaltDark, AsphaltMid, AsphaltDark),
            startY = roadTop,
            endY = roadBottom
        ),
        topLeft = Offset(0f, roadTop),
        size = Size(w, roadH)
    )

    // Subtle moving asphalt speed texture streaks
    val texSpacing = 48.dp.toPx()
    val texShift = (scrollOffset * 90f) % texSpacing
    var tx = -texShift
    while (tx < w + texSpacing) {
        drawLine(
            color = Color(0x16FFFFFF),
            start = Offset(tx, roadTop + roadH * 0.15f),
            end = Offset(tx + 14.dp.toPx(), roadTop + roadH * 0.15f),
            strokeWidth = 1.5f
        )
        drawLine(
            color = Color(0x14FFFFFF),
            start = Offset(tx + 20.dp.toPx(), roadBottom - roadH * 0.15f),
            end = Offset(tx + 34.dp.toPx(), roadBottom - roadH * 0.15f),
            strokeWidth = 1.5f
        )
        tx += texSpacing
    }

    // Red-and-white racing curbs along top and bottom track edges
    val curbW = 16.dp.toPx()
    val curbShift = (scrollOffset * 55f) % (curbW * 2f)
    var cx = -curbShift - curbW * 2f
    var idx = 0
    while (cx < w + curbW * 2f) {
        val c = if (idx % 2 == 0) CurbRed else CurbWhite
        drawRect(color = c, topLeft = Offset(cx, shoulderH), size = Size(curbW, curbH))
        drawRect(color = c, topLeft = Offset(cx, roadBottom), size = Size(curbW, curbH))
        cx += curbW
        idx++
    }

    // Trackside subtle trees / grandstand bushes on grass shoulders
    val treeSpacing = 54.dp.toPx()
    val treeShift = (scrollOffset * 40f) % treeSpacing
    var treeX = -treeShift
    while (treeX < w + treeSpacing) {
        drawCircle(Color(0xFF1F512A), radius = (shoulderH * 0.42f).coerceAtLeast(3f), center = Offset(treeX, shoulderH * 0.5f))
        drawCircle(Color(0xFF1F512A), radius = (shoulderH * 0.42f).coerceAtLeast(3f), center = Offset(treeX + treeSpacing * 0.5f, h - shoulderH * 0.5f))
        treeX += treeSpacing
    }

    // Solid white outer lane lines
    drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, roadTop + 2f), Offset(w, roadTop + 2f), 2f)
    drawLine(Color.White.copy(alpha = 0.85f), Offset(0f, roadBottom - 2f), Offset(w, roadBottom - 2f), 2f)

    // Scrolling dashed lane dividers
    val dashLen = 18.dp.toPx()
    val dashGap = 14.dp.toPx()
    val step = dashLen + dashGap
    val dashShift = (scrollOffset * 110f) % step
    for (lane in 1 until laneCount) {
        val ly = roadTop + lane * laneH
        var dx = -dashShift
        while (dx < w) {
            drawLine(
                color = Color.White.copy(alpha = 0.65f),
                start = Offset(dx.coerceAtLeast(0f), ly),
                end = Offset((dx + dashLen).coerceAtMost(w), ly),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
            dx += step
        }
    }

    // Painted starting grid brackets
    for (lane in 0 until laneCount) {
        val ly = roadTop + lane * laneH + laneH / 2f
        val bh = laneH * 0.36f
        drawLine(Color.White.copy(alpha = 0.72f), Offset(startX + 4.dp.toPx(), ly - bh), Offset(startX + 4.dp.toPx(), ly + bh), 2.5f)
        drawLine(Color.White.copy(alpha = 0.72f), Offset(startX - 4.dp.toPx(), ly - bh), Offset(startX + 4.dp.toPx(), ly - bh), 2f)
        drawLine(Color.White.copy(alpha = 0.72f), Offset(startX - 4.dp.toPx(), ly + bh), Offset(startX + 4.dp.toPx(), ly + bh), 2f)
    }

    // Checkered finish line across asphalt
    val sq = 7.dp.toPx()
    var fy = roadTop
    var row = 0
    while (fy < roadBottom) {
        val cellH = (roadBottom - fy).coerceAtMost(sq)
        drawRect(if (row % 2 == 0) Color.White else Color(0xFF11131A), Offset(finishX, fy), Size(sq, cellH))
        drawRect(if (row % 2 == 0) Color(0xFF11131A) else Color.White, Offset(finishX + sq, fy), Size(sq, cellH))
        fy += sq
        row++
    }
    // Golden finish gate pillar caps
    drawCircle(ArcadeGold, radius = 4.dp.toPx(), center = Offset(finishX + sq, roadTop - 2.dp.toPx()))
    drawCircle(ArcadeGold, radius = 4.dp.toPx(), center = Offset(finishX + sq, roadBottom + 2.dp.toPx()))
}

/**
 * Draws detailed top-down racing cars and motorcycles facing right (+X).
 */
fun DrawScope.drawRaceVehicle(
    center: Offset,
    length: Float,
    style: RaceStyle,
    boostPulse: Float = 0f
) {
    val len = length.coerceAtLeast(22f)
    val c = style.color.color
    val dark = style.color.darkColor
    val glow = style.color.glowColor
    val tire = Color(0xFF12141A)
    val glass = Color(0xFF1E2D45)

    // Exhaust boost flame when player taps!
    if (boostPulse > 0.08f) {
        val flameLen = len * (0.28f + boostPulse * 0.42f)
        val flameW = len * 0.14f * (0.6f + boostPulse * 0.6f)
        val flamePath = Path().apply {
            moveTo(center.x - len * 0.46f, center.y - flameW)
            lineTo(center.x - len * 0.46f - flameLen, center.y)
            lineTo(center.x - len * 0.46f, center.y + flameW)
            close()
        }
        drawPath(flamePath, color = Color(0xFFFF9100).copy(alpha = (boostPulse * 0.9f).coerceIn(0f, 1f)))
        drawCircle(
            color = Color(0xFFFFF59D).copy(alpha = (boostPulse * 0.95f).coerceIn(0f, 1f)),
            radius = (flameW * 0.65f).coerceAtLeast(1.5f),
            center = Offset(center.x - len * 0.50f, center.y)
        )
    }

    when (style.vehicle) {
        RaceVehicleType.SPORTS_CAR -> {
            val w = len * 0.52f
            // Shadow
            drawRoundRect(Color(0x55000000), Offset(center.x - len * 0.48f, center.y - w * 0.44f + 3f), Size(len, w), CornerRadius(w * 0.34f))
            // 4 wheels
            val wx = len * 0.28f
            val wy = w * 0.48f
            for (sx in listOf(-wx, wx)) {
                for (sy in listOf(-wy, wy)) {
                    drawRoundRect(tire, Offset(center.x + sx - len * 0.10f, center.y + sy - w * 0.12f), Size(len * 0.20f, w * 0.24f), CornerRadius(3f))
                }
            }
            // Body shell
            drawRoundRect(dark, Offset(center.x - len * 0.50f, center.y - w * 0.50f), Size(len, w), CornerRadius(w * 0.38f))
            drawRoundRect(c, Offset(center.x - len * 0.47f, center.y - w * 0.46f), Size(len * 0.94f, w * 0.92f), CornerRadius(w * 0.36f))
            // Dual racing stripes
            drawRect(Color.White.copy(alpha = 0.85f), Offset(center.x - len * 0.44f, center.y - w * 0.11f), Size(len * 0.88f, w * 0.07f))
            drawRect(Color.White.copy(alpha = 0.85f), Offset(center.x - len * 0.44f, center.y + w * 0.04f), Size(len * 0.88f, w * 0.07f))
            // Tinted cabin + windshield
            drawRoundRect(glass, Offset(center.x - len * 0.16f, center.y - w * 0.34f), Size(len * 0.36f, w * 0.68f), CornerRadius(w * 0.22f))
            drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(center.x + len * 0.05f, center.y - w * 0.28f), Size(len * 0.10f, w * 0.56f), CornerRadius(w * 0.12f))
            // Rear spoiler
            drawRoundRect(dark, Offset(center.x - len * 0.50f, center.y - w * 0.52f), Size(len * 0.10f, w * 1.04f), CornerRadius(3f))
            // Headlights
            drawCircle(Color(0xFFFFF59D), (w * 0.12f).coerceAtLeast(1.8f), Offset(center.x + len * 0.43f, center.y - w * 0.28f))
            drawCircle(Color(0xFFFFF59D), (w * 0.12f).coerceAtLeast(1.8f), Offset(center.x + len * 0.43f, center.y + w * 0.28f))
        }

        RaceVehicleType.F1_CAR -> {
            val w = len * 0.56f
            // Shadow
            drawRoundRect(Color(0x55000000), Offset(center.x - len * 0.46f, center.y - w * 0.26f + 3f), Size(len * 0.92f, w * 0.52f), CornerRadius(w * 0.20f))
            // Open slick tires
            drawRoundRect(tire, Offset(center.x - len * 0.40f, center.y - w * 0.52f), Size(len * 0.24f, w * 0.24f), CornerRadius(4f))
            drawRoundRect(tire, Offset(center.x - len * 0.40f, center.y + w * 0.28f), Size(len * 0.24f, w * 0.24f), CornerRadius(4f))
            drawRoundRect(tire, Offset(center.x + len * 0.16f, center.y - w * 0.48f), Size(len * 0.20f, w * 0.20f), CornerRadius(4f))
            drawRoundRect(tire, Offset(center.x + len * 0.16f, center.y + w * 0.28f), Size(len * 0.20f, w * 0.20f), CornerRadius(4f))
            // Front wing & rear wing
            drawRoundRect(dark, Offset(center.x + len * 0.36f, center.y - w * 0.48f), Size(len * 0.13f, w * 0.96f), CornerRadius(3f))
            drawRoundRect(c, Offset(center.x - len * 0.50f, center.y - w * 0.44f), Size(len * 0.13f, w * 0.88f), CornerRadius(3f))
            // Sleek pointed nose cone body
            val body = Path().apply {
                moveTo(center.x + len * 0.48f, center.y)
                lineTo(center.x + len * 0.10f, center.y - w * 0.24f)
                lineTo(center.x - len * 0.42f, center.y - w * 0.28f)
                lineTo(center.x - len * 0.42f, center.y + w * 0.28f)
                lineTo(center.x + len * 0.10f, center.y + w * 0.24f)
                close()
            }
            drawPath(body, color = c)
            drawPath(body, color = dark, style = Stroke(1.8f))
            // Cockpit + driver helmet
            drawOval(Color(0xFF161A26), Offset(center.x - len * 0.16f, center.y - w * 0.14f), Size(len * 0.28f, w * 0.28f))
            drawCircle(Color.White, (w * 0.11f).coerceAtLeast(2.2f), Offset(center.x - len * 0.02f, center.y))
        }

        RaceVehicleType.TRUCK -> {
            val w = len * 0.58f
            drawRoundRect(Color(0x55000000), Offset(center.x - len * 0.48f, center.y - w * 0.44f + 3f), Size(len * 0.96f, w * 0.88f), CornerRadius(6f))
            // Heavy rugged wheels
            for (sx in listOf(-len * 0.29f, len * 0.26f)) {
                for (sy in listOf(-w * 0.48f, w * 0.48f)) {
                    drawRoundRect(tire, Offset(center.x + sx - len * 0.12f, center.y + sy - w * 0.14f), Size(len * 0.24f, w * 0.28f), CornerRadius(4f))
                }
            }
            // Body
            drawRoundRect(dark, Offset(center.x - len * 0.48f, center.y - w * 0.46f), Size(len * 0.96f, w * 0.92f), CornerRadius(6f))
            drawRoundRect(c, Offset(center.x - len * 0.45f, center.y - w * 0.42f), Size(len * 0.90f, w * 0.84f), CornerRadius(5f))
            // Cargo bed in back
            drawRoundRect(Color(0xFF23262E), Offset(center.x - len * 0.42f, center.y - w * 0.34f), Size(len * 0.38f, w * 0.68f), CornerRadius(4f))
            // Cab windshield + roof stripe
            drawRoundRect(glass, Offset(center.x + len * 0.12f, center.y - w * 0.34f), Size(len * 0.16f, w * 0.68f), CornerRadius(4f))
            drawRect(glow.copy(alpha = 0.7f), Offset(center.x - len * 0.02f, center.y - w * 0.22f), Size(len * 0.12f, w * 0.44f))
            // Headlights
            drawCircle(Color(0xFFFFF59D), (w * 0.11f).coerceAtLeast(1.8f), Offset(center.x + len * 0.43f, center.y - w * 0.26f))
            drawCircle(Color(0xFFFFF59D), (w * 0.11f).coerceAtLeast(1.8f), Offset(center.x + len * 0.43f, center.y + w * 0.26f))
        }

        RaceVehicleType.MOTORCYCLE, RaceVehicleType.SUPERBIKE -> {
            val isSuper = style.vehicle == RaceVehicleType.SUPERBIKE
            val w = len * (if (isSuper) 0.42f else 0.36f)
            // Shadow
            drawOval(Color(0x55000000), Offset(center.x - len * 0.44f, center.y - w * 0.28f + 3f), Size(len * 0.88f, w * 0.56f))
            // Front & rear tires
            drawRoundRect(tire, Offset(center.x - len * 0.48f, center.y - w * 0.16f), Size(len * 0.28f, w * 0.32f), CornerRadius(6f))
            drawRoundRect(tire, Offset(center.x + len * 0.20f, center.y - w * 0.14f), Size(len * 0.28f, w * 0.28f), CornerRadius(6f))
            // Sleek frame & fairing
            drawRoundRect(dark, Offset(center.x - len * 0.32f, center.y - w * 0.30f), Size(len * 0.68f, w * 0.60f), CornerRadius(w * 0.32f))
            drawRoundRect(c, Offset(center.x - len * 0.28f, center.y - w * 0.26f), Size(len * 0.62f, w * 0.52f), CornerRadius(w * 0.30f))
            if (isSuper) {
                // Aerodynamic racing fairing flare
                val fairing = Path().apply {
                    moveTo(center.x + len * 0.44f, center.y)
                    lineTo(center.x + len * 0.08f, center.y - w * 0.38f)
                    lineTo(center.x + len * 0.08f, center.y + w * 0.38f)
                    close()
                }
                drawPath(fairing, color = glow)
            }
            // Handlebars
            drawLine(
                color = Color(0xFFDDE2EB),
                start = Offset(center.x + len * 0.14f, center.y - w * 0.48f),
                end = Offset(center.x + len * 0.14f, center.y + w * 0.48f),
                strokeWidth = (len * 0.06f).coerceAtLeast(2f),
                cap = StrokeCap.Round
            )
            // Leaning rider torso + helmet
            drawOval(Color(0xFF1E2230), Offset(center.x - len * 0.24f, center.y - w * 0.28f), Size(len * 0.32f, w * 0.56f))
            drawCircle(c, (w * 0.28f).coerceAtLeast(3.5f), Offset(center.x - len * 0.02f, center.y))
            drawCircle(Color.White.copy(alpha = 0.9f), (w * 0.20f).coerceAtLeast(2.4f), Offset(center.x + len * 0.02f, center.y))
            // Visor
            drawArc(
                color = Color(0xFF151924),
                startAngle = -55f,
                sweepAngle = 110f,
                useCenter = true,
                topLeft = Offset(center.x - len * 0.08f, center.y - w * 0.20f),
                size = Size(w * 0.40f, w * 0.40f)
            )
            // Bright headlight beam dot
            drawCircle(Color(0xFFFFF59D), (w * 0.12f).coerceAtLeast(1.6f), Offset(center.x + len * 0.36f, center.y))
        }
    }
}

/**
 * Live vehicle preview badge used inside AccessoriesDialog Race tab.
 */
@Composable
fun RaceVehiclePreview(
    style: RaceStyle,
    modifier: Modifier = Modifier,
    width: Dp = 74.dp,
    height: Dp = 48.dp
) {
    Box(
        modifier = modifier
            .size(width = width, height = height)
            .clip(RoundedCornerShape(14.dp))
            .background(AsphaltMid)
            .border(1.8.dp, style.color.color.copy(alpha = 0.88f), RoundedCornerShape(14.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawLine(
                color = Color.White.copy(alpha = 0.35f),
                start = Offset(6f, size.height / 2f),
                end = Offset(size.width - 6f, size.height / 2f),
                strokeWidth = 2f
            )
            drawRaceVehicle(
                center = Offset(size.width * 0.52f, size.height * 0.5f),
                length = (size.width * 0.68f).coerceAtLeast(32f),
                style = style,
                boostPulse = abs(0.35f)
            )
        }
    }
}
