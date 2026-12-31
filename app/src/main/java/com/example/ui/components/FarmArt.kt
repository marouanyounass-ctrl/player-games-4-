package com.example.ui.components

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
import androidx.compose.ui.unit.dp
import com.example.model.PlayerId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DesertGrassCenter = Color(0xFFD2C17A)
private val DesertGrassMid = Color(0xFFB39F5B)
private val DesertGrassEdge = Color(0xFF7B6D3D)
private val DirtPath = Color(0xFFC29E68)
private val HayLight = Color(0xFFF3D57C)
private val HayMid = Color(0xFFD0A346)
private val HayDark = Color(0xFF8C6223)
private val WoodFence = Color(0xFF6F4827)
private val WoodFenceTop = Color(0xFF9E6E42)
private val FarmerSkin = Color(0xFFF3C69D)
private val StrawHatMain = Color(0xFFF1D27E)
private val StrawHatDark = Color(0xFFB78A38)

/** Deterministic rural grass tufts & wildflowers so the field looks organic without flickering. */
private val GrassTufts: List<Triple<Float, Float, Int>> = List(42) { i ->
    val x = ((i * 37 + 13) % 94 + 3) / 100f
    val y = ((i * 53 + 29) % 94 + 3) / 100f
    Triple(x, y, i % 3)
}

/**
 * Draws a warm rural countryside pasture (بادية ريفية) arena with dirt trails,
 * rustic wooden fence border, grass tufts, wildflowers, and a realistic woven-straw center nest.
 */
fun DrawScope.drawFarmArena(
    penRadiusNorm: Float,
    timeSec: Float
) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val cy = h / 2f
    val sMin = size.minDimension

    // Warm sun-baked rural meadow gradient
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(DesertGrassCenter, DesertGrassMid, DesertGrassEdge),
            center = Offset(cx, cy),
            radius = (size.maxDimension * 0.68f).coerceAtLeast(1f)
        )
    )

    // Subtle diagonal dirt footpaths connecting the 4 farm corners to the center nest
    val pathW = (sMin * 0.085f).coerceAtLeast(16f)
    drawLine(DirtPath.copy(alpha = 0.52f), Offset(0f, 0f), Offset(w, h), pathW, StrokeCap.Round)
    drawLine(DirtPath.copy(alpha = 0.52f), Offset(w, 0f), Offset(0f, h), pathW, StrokeCap.Round)

    // Grass tufts & tiny rural wildflowers
    for ((gx, gy, kind) in GrassTufts) {
        val px = gx * w
        val py = gy * h
        if (kind == 0) {
            // Tiny green grass blades
            drawLine(Color(0xFF5D7A32), Offset(px, py), Offset(px - 4f, py - 8f), 2f, StrokeCap.Round)
            drawLine(Color(0xFF70913D), Offset(px, py), Offset(px + 3f, py - 9f), 2f, StrokeCap.Round)
        } else if (kind == 1) {
            // Tiny white/gold desert daisy
            drawCircle(Color(0xFFFFF8E1).copy(alpha = 0.85f), radius = 3.2f, center = Offset(px, py))
            drawCircle(Color(0xFFFFCA28), radius = 1.4f, center = Offset(px, py))
        } else {
            // Small pebble
            drawOval(Color(0x45634A2F), Offset(px - 4f, py - 2.5f), Size(8f, 5f))
        }
    }

    // Realistic woven-straw chicken nest in the center!
    val penR = (penRadiusNorm * sMin).coerceAtLeast(28f)
    // Outer soft dirt ring & shadow
    drawCircle(Color(0x443B2914), radius = penR * 1.12f, center = Offset(cx, cy + 4f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFA0743A), HayDark),
            center = Offset(cx, cy),
            radius = penR * 1.08f
        ),
        radius = penR * 1.08f,
        center = Offset(cx, cy)
    )
    // Inner warm cozy hay floor
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(HayLight, HayMid, HayDark),
            center = Offset(cx, cy),
            radius = penR * 0.90f
        ),
        radius = penR * 0.88f,
        center = Offset(cx, cy)
    )
    // Layered criss-cross straw twigs around nest rim for authentic woven look
    val twigCount = 34
    for (i in 0 until twigCount) {
        val a = i * (2.0 * PI / twigCount)
        val rInner = penR * (0.78f + (i % 3) * 0.04f)
        val rOuter = penR * (1.03f + (i % 2) * 0.05f)
        val tang = a + 0.34
        val start = Offset(cx + (cos(a) * rInner).toFloat(), cy + (sin(a) * rInner).toFloat())
        val end = Offset(cx + (cos(tang) * rOuter).toFloat(), cy + (sin(tang) * rOuter).toFloat())
        drawLine(
            color = if (i % 2 == 0) HayLight else Color(0xFFB58632),
            start = start,
            end = end,
            strokeWidth = (sMin * 0.012f).coerceIn(2f, 4.5f),
            cap = StrokeCap.Round
        )
    }
    // Gentle rustic wooden fence posts around the nest perimeter
    val postCount = 12
    for (i in 0 until postCount) {
        val a = i * (2.0 * PI / postCount) + sin(timeSec * 0.1f) * 0.0
        val px = cx + (cos(a) * penR * 1.08f).toFloat()
        val py = cy + (sin(a) * penR * 1.08f).toFloat()
        drawCircle(WoodFence, radius = (sMin * 0.019f).coerceAtLeast(3.5f), center = Offset(px, py))
        drawCircle(WoodFenceTop, radius = (sMin * 0.011f).coerceAtLeast(2f), center = Offset(px - 1f, py - 1f))
    }
}

/**
 * Draws a cozy corner hay nest belonging to a farmer.
 */
fun DrawScope.drawCornerHayNest(center: Offset, radius: Float, ownerColor: Color) {
    drawCircle(Color(0x38000000), radius = radius * 1.06f, center = Offset(center.x, center.y + 3f))
    drawCircle(ownerColor.copy(alpha = 0.25f), radius = radius * 1.06f, center = center)
    drawCircle(HayDark, radius = radius * 0.94f, center = center)
    drawCircle(HayMid, radius = radius * 0.80f, center = center)
    drawCircle(ownerColor, radius = radius, center = center, style = Stroke(3.dp.toPx()))
    // Subtle straw rim twigs
    for (i in 0 until 14) {
        val a = i * (2.0 * PI / 14.0)
        val p1 = Offset(center.x + (cos(a) * radius * 0.72f).toFloat(), center.y + (sin(a) * radius * 0.72f).toFloat())
        val p2 = Offset(center.x + (cos(a + 0.35) * radius * 0.94f).toFloat(), center.y + (sin(a + 0.35) * radius * 0.94f).toFloat())
        drawLine(HayLight, p1, p2, 2.2f, StrokeCap.Round)
    }
}

/**
 * Draws a cute, detailed fluffy chicken/hen with feathered body, wing, red comb, beak & eye.
 */
fun DrawScope.drawChicken(center: Offset, radius: Float, bobOffset: Float = 0f, goldenTint: Boolean = false) {
    val r = radius.coerceAtLeast(5.5f)
    val c = Offset(center.x, center.y + bobOffset)
    val bodyColor = if (goldenTint) Color(0xFFFFE082) else Color(0xFFFFF3CC)
    val shadeColor = if (goldenTint) Color(0xFFFFB300) else Color(0xFFE6CF9A)

    // Ground shadow stays pinned beneath bobbing chicken
    drawOval(Color(0x3A000000), Offset(center.x - r * 0.8f, center.y + r * 0.45f), Size(r * 1.6f, r * 0.65f))
    // Cute orange legs peeking underneath
    drawLine(Color(0xFFEF6C00), Offset(c.x - r * 0.25f, c.y + r * 0.5f), Offset(c.x - r * 0.32f, c.y + r * 0.95f), 2f, StrokeCap.Round)
    drawLine(Color(0xFFEF6C00), Offset(c.x + r * 0.25f, c.y + r * 0.5f), Offset(c.x + r * 0.32f, c.y + r * 0.95f), 2f, StrokeCap.Round)

    // Plump oval feathered body
    drawOval(shadeColor, Offset(c.x - r * 1.02f, c.y - r * 0.80f), Size(r * 2.04f, r * 1.64f))
    drawOval(bodyColor, Offset(c.x - r * 0.92f, c.y - r * 0.72f), Size(r * 1.84f, r * 1.44f))

    // Fluffy wing arc on side
    drawArc(
        color = shadeColor,
        startAngle = 30f,
        sweepAngle = 155f,
        useCenter = false,
        topLeft = Offset(c.x - r * 0.62f, c.y - r * 0.28f),
        size = Size(r * 0.95f, r * 0.72f),
        style = Stroke(width = (r * 0.20f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
    )

    // Tiny triangular tail feathers on left
    val tail = Path().apply {
        moveTo(c.x - r * 0.85f, c.y - r * 0.1f)
        lineTo(c.x - r * 1.28f, c.y - r * 0.45f)
        lineTo(c.x - r * 1.18f, c.y + r * 0.15f)
        close()
    }
    drawPath(tail, color = bodyColor)

    // Red comb on crown
    drawCircle(Color(0xFFE53935), radius = (r * 0.24f).coerceAtLeast(1.8f), center = Offset(c.x + r * 0.22f, c.y - r * 0.82f))
    drawCircle(Color(0xFFE53935), radius = (r * 0.20f).coerceAtLeast(1.6f), center = Offset(c.x + r * 0.48f, c.y - r * 0.74f))

    // Pointed orange beak
    val beak = Path().apply {
        moveTo(c.x + r * 0.88f, c.y - r * 0.24f)
        lineTo(c.x + r * 1.38f, c.y - r * 0.02f)
        lineTo(c.x + r * 0.88f, c.y + r * 0.22f)
        close()
    }
    drawPath(beak, color = Color(0xFFFF6D00))

    // Red wattle under beak
    drawCircle(Color(0xFFD32F2F), radius = (r * 0.16f).coerceAtLeast(1.3f), center = Offset(c.x + r * 0.85f, c.y + r * 0.30f))

    // Bright eye
    drawCircle(Color(0xFF1A1614), radius = (r * 0.18f).coerceAtLeast(1.5f), center = Offset(c.x + r * 0.56f, c.y - r * 0.24f))
    drawCircle(Color.White, radius = (r * 0.07f).coerceAtLeast(0.8f), center = Offset(c.x + r * 0.60f, c.y - r * 0.29f))
}

/**
 * Draws an expressive top-down farmer character wearing a classic straw sun hat
 * with a player-colored ribbon, denim overalls, and swinging arms.
 */
fun DrawScope.drawFarmerAvatar(
    center: Offset,
    radius: Float,
    facingAngleRad: Float,
    playerId: PlayerId,
    carrying: Boolean,
    timeSec: Float
) {
    val r = radius.coerceAtLeast(12f)
    val deg = (facingAngleRad * 180.0 / PI).toFloat()

    // Shadow
    drawCircle(Color(0x50000000), radius = r * 1.08f, center = Offset(center.x + 2f, center.y + 4f))

    withTransform({
        translate(center.x, center.y)
        rotate(degrees = deg, pivot = Offset.Zero)
    }) {
        // Shoulders & player-colored shirt
        drawRoundRect(
            color = playerId.darkColor,
            topLeft = Offset(-r * 0.56f, -r * 0.92f),
            size = Size(r * 1.08f, r * 1.84f),
            cornerRadius = CornerRadius(r * 0.44f)
        )
        drawRoundRect(
            color = playerId.color,
            topLeft = Offset(-r * 0.50f, -r * 0.86f),
            size = Size(r * 0.96f, r * 1.72f),
            cornerRadius = CornerRadius(r * 0.40f)
        )
        // Blue denim overalls straps
        drawRect(Color(0xFF2B5B9A), Offset(-r * 0.34f, -r * 0.52f), Size(r * 0.62f, r * 0.22f))
        drawRect(Color(0xFF2B5B9A), Offset(-r * 0.34f, r * 0.30f), Size(r * 0.62f, r * 0.22f))

        // Outstretched arms (reaching forward when carrying!)
        val armX = if (carrying) r * 0.72f else r * 0.46f
        drawCircle(FarmerSkin, radius = r * 0.25f, center = Offset(armX, -r * 0.56f))
        drawCircle(FarmerSkin, radius = r * 0.25f, center = Offset(armX, r * 0.56f))

        // Golden straw sun hat brim + ribbon + crown
        val hatR = r * 0.74f
        drawCircle(StrawHatDark, radius = hatR * 1.05f, center = Offset(r * 0.04f, 0f))
        drawCircle(StrawHatMain, radius = hatR, center = Offset(r * 0.04f, 0f))
        // Woven straw brim detail ring
        drawCircle(StrawHatDark.copy(alpha = 0.45f), radius = hatR * 0.78f, center = Offset(r * 0.04f, 0f), style = Stroke(1.6f))
        // Player-colored ribbon around hat crown
        drawCircle(playerId.color, radius = hatR * 0.56f, center = Offset(r * 0.04f, 0f))
        drawCircle(StrawHatMain, radius = hatR * 0.42f, center = Offset(r * 0.04f, 0f))
        drawCircle(playerId.color, radius = r * 1.02f, center = Offset.Zero, style = Stroke(width = if (carrying) 3.dp.toPx() else 1.8.dp.toPx()))
    }

    // Captured fluffy chicken perched right in front/overhead when carrying!
    if (carrying) {
        val bob = sin(timeSec * 12f) * 2.5.dp.toPx()
        drawChicken(
            center = Offset(center.x, center.y - r * 1.05f),
            radius = (r * 0.52f).coerceAtLeast(6.5f),
            bobOffset = bob,
            goldenTint = true
        )
    }
}
