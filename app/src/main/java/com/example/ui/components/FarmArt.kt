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

/** Deterministic rural grass tufts & wildflowers arranged inside the circular yard. */
private val GrassTufts: List<Triple<Float, Float, Int>> = List(38) { i ->
    val angle = i * 2.39996f
    val rad = (((i * 29 + 11) % 86) / 100f) * 0.92f
    Triple(cos(angle) * rad, sin(angle) * rad, i % 3)
}

/**
 * Draws a warm circular rural countryside pasture (بادية ريفية) arena with dirt trails,
 * rustic circular wooden post fence border, grass tufts, wildflowers, and a woven-straw center nest.
 */
fun DrawScope.drawFarmArena(
    arenaRadius: Float,
    penRadius: Float,
    timeSec: Float
) {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val scale = size.minDimension / 2f
    val outerR = (arenaRadius * scale).coerceAtLeast(40f)
    val penR = (penRadius * scale).coerceAtLeast(24f)

    // Soft grounding drop shadow beneath the circular farmyard
    drawCircle(
        color = Color(0x44000000),
        radius = (outerR + 8.dp.toPx()).coerceAtLeast(1f),
        center = Offset(cx, cy + 5.dp.toPx())
    )

    // Earthy wooden rim under fence
    drawCircle(
        color = WoodFence,
        radius = (outerR + 6.dp.toPx()).coerceAtLeast(1f),
        center = Offset(cx, cy)
    )

    // Main circular sun-baked rural meadow floor
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(DesertGrassCenter, DesertGrassMid, DesertGrassEdge),
            center = Offset(cx - outerR * 0.12f, cy - outerR * 0.12f),
            radius = (outerR * 1.12f).coerceAtLeast(1f)
        ),
        radius = outerR,
        center = Offset(cx, cy)
    )

    // Subtle diagonal dirt footpaths connecting the 4 farm corner nests to the center nest
    val pathW = (outerR * 0.16f).coerceAtLeast(12f)
    val pathReach = outerR * 0.88f
    val diag = pathReach * 0.7071f
    drawLine(DirtPath.copy(alpha = 0.48f), Offset(cx - diag, cy - diag), Offset(cx + diag, cy + diag), pathW, StrokeCap.Round)
    drawLine(DirtPath.copy(alpha = 0.48f), Offset(cx + diag, cy - diag), Offset(cx - diag, cy + diag), pathW, StrokeCap.Round)

    // Grass tufts & tiny rural wildflowers clipped safely inside the circle
    for ((gx, gy, kind) in GrassTufts) {
        val px = cx + gx * outerR * 0.90f
        val py = cy + gy * outerR * 0.90f
        if (kind == 0) {
            drawLine(Color(0xFF5D7A32), Offset(px, py), Offset(px - 3.5f, py - 7.5f), 2f, StrokeCap.Round)
            drawLine(Color(0xFF70913D), Offset(px, py), Offset(px + 2.8f, py - 8.5f), 2f, StrokeCap.Round)
        } else if (kind == 1) {
            drawCircle(Color(0xFFFFF8E1).copy(alpha = 0.85f), radius = 3f, center = Offset(px, py))
            drawCircle(Color(0xFFFFCA28), radius = 1.3f, center = Offset(px, py))
        } else {
            drawOval(Color(0x45634A2F), Offset(px - 3.5f, py - 2.2f), Size(7f, 4.4f))
        }
    }

    // Realistic woven-straw chicken nest in the center!
    drawCircle(Color(0x3D3B2914), radius = penR * 1.12f, center = Offset(cx, cy + 3f))
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFA0743A), HayDark),
            center = Offset(cx, cy),
            radius = penR * 1.08f
        ),
        radius = penR * 1.08f,
        center = Offset(cx, cy)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(HayLight, HayMid, HayDark),
            center = Offset(cx, cy),
            radius = penR * 0.90f
        ),
        radius = penR * 0.88f,
        center = Offset(cx, cy)
    )
    val twigCount = 30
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
            strokeWidth = (outerR * 0.022f).coerceIn(1.8f, 4f),
            cap = StrokeCap.Round
        )
    }

    // Circular rustic wooden rail + fence posts around the outer ring perimeter
    drawCircle(
        color = WoodFenceTop,
        radius = outerR,
        center = Offset(cx, cy),
        style = Stroke(width = 5.5.dp.toPx())
    )
    drawCircle(
        color = Color(0xFF4A2E16),
        radius = outerR + 3.dp.toPx(),
        center = Offset(cx, cy),
        style = Stroke(width = 2.dp.toPx())
    )
    val postCount = 18
    val postR = (outerR * 0.036f).coerceIn(3.5f, 7f)
    for (i in 0 until postCount) {
        val a = i * (2.0 * PI / postCount) + sin(timeSec * 0.0f)
        val px = cx + (cos(a) * outerR).toFloat()
        val py = cy + (sin(a) * outerR).toFloat()
        drawCircle(WoodFence, radius = postR * 1.15f, center = Offset(px, py))
        drawCircle(WoodFenceTop, radius = postR * 0.72f, center = Offset(px - 0.8f, py - 0.8f))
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
    for (i in 0 until 14) {
        val a = i * (2.0 * PI / 14.0)
        val p1 = Offset(center.x + (cos(a) * radius * 0.72f).toFloat(), center.y + (sin(a) * radius * 0.72f).toFloat())
        val p2 = Offset(center.x + (cos(a + 0.35) * radius * 0.94f).toFloat(), center.y + (sin(a + 0.35) * radius * 0.94f).toFloat())
        drawLine(HayLight, p1, p2, 2.2f, StrokeCap.Round)
    }
}

/**
 * Draws a cute, detailed fluffy chicken/hen facing its travel direction with wing flutter & leg stride.
 */
fun DrawScope.drawChicken(
    center: Offset,
    radius: Float,
    bobOffset: Float = 0f,
    goldenTint: Boolean = false,
    facingAngleRad: Float = 0f,
    scared: Boolean = false,
    stridePhase: Float = 0f
) {
    val r = radius.coerceAtLeast(5.5f)
    val c = Offset(center.x, center.y + bobOffset)
    val bodyColor = if (goldenTint) Color(0xFFFFE082) else Color(0xFFFFF3CC)
    val shadeColor = if (goldenTint) Color(0xFFFFB300) else Color(0xFFE6CF9A)
    val facingLeft = cos(facingAngleRad) < -0.05f
    val flipX = if (facingLeft) -1f else 1f
    val legSwing = sin(stridePhase) * r * (if (scared) 0.42f else 0.16f)
    val wingLift = if (scared) kotlin.math.abs(sin(stridePhase * 1.6f)) * r * 0.28f else 0f

    // Ground shadow stays pinned beneath bobbing chicken
    drawOval(Color(0x3A000000), Offset(center.x - r * 0.8f, center.y + r * 0.45f), Size(r * 1.6f, r * 0.65f))

    withTransform({
        translate(c.x, c.y)
        scale(scaleX = flipX, scaleY = 1f, pivot = Offset.Zero)
        rotate(degrees = (sin(facingAngleRad) * 14f).coerceIn(-18f, 18f), pivot = Offset.Zero)
    }) {
        // Cute orange legs animating as chicken walks/runs
        drawLine(Color(0xFFEF6C00), Offset(-r * 0.25f, r * 0.48f), Offset(-r * 0.30f + legSwing, r * 0.96f), 2.1f, StrokeCap.Round)
        drawLine(Color(0xFFEF6C00), Offset(r * 0.25f, r * 0.48f), Offset(r * 0.30f - legSwing, r * 0.96f), 2.1f, StrokeCap.Round)

        // Plump oval feathered body
        drawOval(shadeColor, Offset(-r * 1.02f, -r * 0.80f), Size(r * 2.04f, r * 1.64f))
        drawOval(bodyColor, Offset(-r * 0.92f, -r * 0.72f), Size(r * 1.84f, r * 1.44f))

        // Fluffy wing arc that flaps upward when scared/fleeing
        drawArc(
            color = shadeColor,
            startAngle = 30f,
            sweepAngle = 155f,
            useCenter = false,
            topLeft = Offset(-r * 0.62f, -r * 0.28f - wingLift),
            size = Size(r * 0.95f, r * 0.72f),
            style = Stroke(width = (r * 0.22f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
        )

        // Tiny triangular tail feathers on back
        val tail = Path().apply {
            moveTo(-r * 0.85f, -r * 0.1f)
            lineTo(-r * 1.28f, -r * 0.45f)
            lineTo(-r * 1.18f, r * 0.15f)
            close()
        }
        drawPath(tail, color = bodyColor)

        // Red comb on crown
        drawCircle(Color(0xFFE53935), radius = (r * 0.24f).coerceAtLeast(1.8f), center = Offset(r * 0.22f, -r * 0.82f))
        drawCircle(Color(0xFFE53935), radius = (r * 0.20f).coerceAtLeast(1.6f), center = Offset(r * 0.48f, -r * 0.74f))

        // Pointed orange beak
        val beak = Path().apply {
            moveTo(r * 0.88f, -r * 0.24f)
            lineTo(r * 1.38f, -r * 0.02f)
            lineTo(r * 0.88f, r * 0.22f)
            close()
        }
        drawPath(beak, color = Color(0xFFFF6D00))

        // Red wattle under beak
        drawCircle(Color(0xFFD32F2F), radius = (r * 0.16f).coerceAtLeast(1.3f), center = Offset(r * 0.85f, r * 0.30f))

        // Bright expressive eye (slightly wider when startled!)
        val eyeScale = if (scared) 1.22f else 1f
        drawCircle(Color(0xFF1A1614), radius = (r * 0.18f * eyeScale).coerceAtLeast(1.5f), center = Offset(r * 0.56f, -r * 0.24f))
        drawCircle(Color.White, radius = (r * 0.07f * eyeScale).coerceAtLeast(0.8f), center = Offset(r * 0.60f, -r * 0.29f))
    }
}

/**
 * Draws an expressive top-down farmer character wearing a classic straw sun hat
 * with realistic stride-linked footsteps, arm swings, subtle lean while running, and carried chick.
 */
fun DrawScope.drawFarmerAvatar(
    center: Offset,
    radius: Float,
    facingAngleRad: Float,
    playerId: PlayerId,
    carrying: Boolean,
    timeSec: Float,
    walkPhase: Float = 0f,
    speedRatio: Float = 0f
) {
    val r = radius.coerceAtLeast(12f)
    val deg = (facingAngleRad * 180.0 / PI).toFloat()
    val sp = speedRatio.coerceIn(0f, 1.3f)
    val stride = sin(walkPhase) * r * (0.28f * sp.coerceAtMost(1f))
    val sway = sin(walkPhase) * (4.5f * sp.coerceAtMost(1f))
    val stretchX = 1f + sp * 0.08f
    val stretchY = 1f - sp * 0.04f

    // Shadow slightly shifts with running bounce
    drawCircle(Color(0x4D000000), radius = r * 1.06f, center = Offset(center.x + 2f, center.y + 4f))

    withTransform({
        translate(center.x, center.y)
        rotate(degrees = deg + sway, pivot = Offset.Zero)
        scale(scaleX = stretchX, scaleY = stretchY, pivot = Offset.Zero)
    }) {
        // Animated walking boots peeking beneath shoulders
        drawRoundRect(
            color = Color(0xFF4E342E),
            topLeft = Offset(-r * 0.18f + stride * 1.15f, -r * 0.62f),
            size = Size(r * 0.44f, r * 0.30f),
            cornerRadius = CornerRadius(r * 0.14f)
        )
        drawRoundRect(
            color = Color(0xFF4E342E),
            topLeft = Offset(-r * 0.18f - stride * 1.15f, r * 0.32f),
            size = Size(r * 0.44f, r * 0.30f),
            cornerRadius = CornerRadius(r * 0.14f)
        )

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

        // Swinging arms (opposite to feet when walking/running, tucked forward when carrying!)
        val armBase = if (carrying) r * 0.72f else r * 0.42f
        val armSwing = if (carrying) 0f else stride * 0.85f
        drawCircle(FarmerSkin, radius = r * 0.25f, center = Offset(armBase - armSwing, -r * 0.58f))
        drawCircle(FarmerSkin, radius = r * 0.25f, center = Offset(armBase + armSwing, r * 0.58f))

        // Golden straw sun hat brim + ribbon + crown
        val hatR = r * 0.74f
        val hatShift = sp * r * 0.06f
        drawCircle(StrawHatDark, radius = hatR * 1.05f, center = Offset(r * 0.04f + hatShift, 0f))
        drawCircle(StrawHatMain, radius = hatR, center = Offset(r * 0.04f + hatShift, 0f))
        drawCircle(StrawHatDark.copy(alpha = 0.45f), radius = hatR * 0.78f, center = Offset(r * 0.04f + hatShift, 0f), style = Stroke(1.6f))
        drawCircle(playerId.color, radius = hatR * 0.56f, center = Offset(r * 0.04f + hatShift, 0f))
        drawCircle(StrawHatMain, radius = hatR * 0.42f, center = Offset(r * 0.04f + hatShift, 0f))
        drawCircle(playerId.color, radius = r * 1.02f, center = Offset.Zero, style = Stroke(width = if (carrying) 3.dp.toPx() else 1.8.dp.toPx()))
    }

    // Captured fluffy chicken perched right overhead when carrying!
    if (carrying) {
        val bob = sin(timeSec * 12f) * 2.5.dp.toPx()
        drawChicken(
            center = Offset(center.x, center.y - r * 1.05f),
            radius = (r * 0.50f).coerceAtLeast(6.5f),
            bobOffset = bob,
            goldenTint = true,
            facingAngleRad = facingAngleRad,
            scared = true,
            stridePhase = walkPhase * 1.4f
        )
    }
}
