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
import com.example.model.SumoAccessory
import com.example.model.SumoStyle
import com.example.ui.theme.ArcadeDanger
import com.example.ui.theme.ArcadeGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SandCenter = Color(0xFFF0D5A3)
private val SandMid = Color(0xFFDDB87E)
private val SandEdge = Color(0xFFB88C52)
private val ClayOuter = Color(0xFF6B4728)
private val CedarDark = Color(0xFF3E2614)
private val StrawLight = Color(0xFFF5DE9A)
private val StrawDark = Color(0xFF9C7232)
private val SkinLight = Color(0xFFFFD8B8)
private val SkinMid = Color(0xFFF1B98F)
private val SkinDark = Color(0xFFC88B61)
private val HairDark = Color(0xFF1F1A24)

/** Deterministic sand speckle positions so the arena floor never flickers frame to frame. */
private val SandSpecks: List<Triple<Float, Float, Float>> = List(68) { idx ->
    val a = (idx * 2.39996f)
    val rad = ((idx * 17 % 97) / 100f) * 0.90f
    val sz = 1.0f + (idx % 3) * 0.55f
    Triple(cos(a) * rad, sin(a) * rad, sz)
}

/**
 * Draws a traditional Japanese sumo dohyo ring:
 * - Warm cedar wooden raised platform base
 * - Textured sandy clay ring floor with deterministic sand grain
 * - Center circle & crisp white shikiri-sen starting lines
 * - Braided straw tawara border rope with woven ticks
 * - Subtle corner roof-pillar color accents
 */
fun DrawScope.drawSumoDohyo(
    center: Offset,
    scale: Float,
    arenaRadius: Float,
    timeSec: Float
) {
    val rPx = (arenaRadius * scale).coerceAtLeast(10f)
    val outerRim = (scale * 0.99f).coerceAtLeast(rPx + 4f)
    val warning = arenaRadius < 0.78f

    // Raised wooden outer base (shows shrinking zone clearly)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF5A3B22), CedarDark),
            center = center,
            radius = outerRim
        ),
        radius = outerRim,
        center = center
    )
    // Corner traditional silk tassel cues on outer wooden base
    val tasselAngles = listOf(
        -3f * PI.toFloat() / 4f to Color(0xFF2E7D32), // green
        -PI.toFloat() / 4f to Color(0xFFF5F5F5),      // white
        PI.toFloat() / 4f to Color(0xFFC62828),       // red
        3f * PI.toFloat() / 4f to Color(0xFF1A1A22)   // black
    )
    for ((ang, col) in tasselAngles) {
        val tx = center.x + cos(ang) * outerRim * 0.94f
        val ty = center.y + sin(ang) * outerRim * 0.94f
        drawCircle(color = col.copy(alpha = 0.85f), radius = (scale * 0.032f).coerceAtLeast(3f), center = Offset(tx, ty))
        drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = (scale * 0.032f).coerceAtLeast(3f), center = Offset(tx, ty), style = Stroke(1.4f))
    }

    // Subtle dashed outer original ring marker
    drawCircle(
        color = Color(0x33F5DE9A),
        radius = outerRim,
        center = center,
        style = Stroke(width = 3.dp.toPx())
    )

    // Clay skirt drop-off ring right outside the straw rope
    drawCircle(
        color = ClayOuter,
        radius = (rPx + 10.dp.toPx()).coerceAtLeast(rPx + 2f),
        center = center
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.30f),
        radius = (rPx + 10.dp.toPx()).coerceAtLeast(rPx + 2f),
        center = center,
        style = Stroke(width = 2.dp.toPx())
    )

    // Main sandy dohyo floor
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(SandCenter, SandMid, SandEdge),
            center = Offset(center.x - rPx * 0.14f, center.y - rPx * 0.14f),
            radius = (rPx * 1.15f).coerceAtLeast(1f)
        ),
        radius = rPx,
        center = center
    )

    // Soft edge-grip zone shading inside the straw rope (tells players where grip resistance activates)
    val gripPulse = if (warning) 0.16f + 0.08f * sin(timeSec * 6f) else 0.10f
    drawCircle(
        color = (if (warning) ArcadeDanger else Color(0xFF7A4B1A)).copy(alpha = gripPulse),
        radius = (rPx * 0.91f).coerceAtLeast(1f),
        center = center,
        style = Stroke(width = (rPx * 0.16f).coerceAtLeast(3f))
    )

    // Deterministic sand grain texture speckles
    for ((sx, sy, sz) in SandSpecks) {
        val px = center.x + sx * rPx
        val py = center.y + sy * rPx
        drawCircle(
            color = if (sz > 1.6f) Color(0x286D4822) else Color(0x38FFF3D4),
            radius = sz.dp.toPx() * 0.55f,
            center = Offset(px, py)
        )
    }

    // Center sacred circle
    drawCircle(
        color = Color(0x70FFFFFF),
        radius = (rPx * 0.24f).coerceAtLeast(4f),
        center = center,
        style = Stroke(width = 2.5.dp.toPx())
    )
    drawCircle(
        color = Color(0x26A87338),
        radius = (rPx * 0.24f).coerceAtLeast(4f),
        center = center
    )
    // Inner balance ring
    drawCircle(
        color = Color(0x2A7D4F20),
        radius = (rPx * 0.58f).coerceAtLeast(4f),
        center = center,
        style = Stroke(width = 1.6.dp.toPx())
    )

    // Two white shikiri-sen starting lines (horizontal pair centered around dohyo middle)
    val lineHalfLen = rPx * 0.19f
    val lineGapY = rPx * 0.11f
    val lineW = (rPx * 0.026f).coerceIn(2.5f, 6f)
    drawLine(
        color = Color.White.copy(alpha = 0.88f),
        start = Offset(center.x - lineHalfLen, center.y - lineGapY),
        end = Offset(center.x + lineHalfLen, center.y - lineGapY),
        strokeWidth = lineW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.88f),
        start = Offset(center.x - lineHalfLen, center.y + lineGapY),
        end = Offset(center.x + lineHalfLen, center.y + lineGapY),
        strokeWidth = lineW,
        cap = StrokeCap.Round
    )

    // Braided straw tawara border rope
    val ropeW = (scale * 0.056f).coerceIn(6f, 15f)
    drawCircle(
        color = StrawDark,
        radius = rPx,
        center = center,
        style = Stroke(width = ropeW + 3f)
    )
    drawCircle(
        color = if (warning) Color(0xFFFFA573) else StrawLight,
        radius = rPx,
        center = center,
        style = Stroke(width = ropeW)
    )

    // Woven rope ridges around the perimeter
    val weaveCount = 36
    val weaveColor = if (warning) Color(0xFFC84B31) else StrawDark
    for (k in 0 until weaveCount) {
        val ang = k * (2.0 * PI / weaveCount)
        val innerR = rPx - ropeW * 0.45f
        val outerR = rPx + ropeW * 0.45f
        drawLine(
            color = weaveColor.copy(alpha = 0.72f),
            start = Offset(center.x + (cos(ang) * innerR).toFloat(), center.y + (sin(ang) * innerR).toFloat()),
            end = Offset(center.x + (cos(ang + 0.04) * outerR).toFloat(), center.y + (sin(ang + 0.04) * outerR).toFloat()),
            strokeWidth = (ropeW * 0.24f).coerceAtLeast(1.5f),
            cap = StrokeCap.Round
        )
    }

    // Subtle warning pulse ring when arena shrinks near end
    if (warning) {
        drawCircle(
            color = ArcadeDanger.copy(alpha = 0.35f + 0.25f * sin(timeSec * 8f)),
            radius = rPx + ropeW * 0.65f,
            center = center,
            style = Stroke(width = 2.5.dp.toPx())
        )
    }
}

/**
 * Draws a charming, unmistakable top-down Sumo Wrestler character with:
 * - Soft contact shadow & dynamic dash/edge-strain aura
 * - Broad muscular arms that swing subtly when moving
 * - Custom-colored mawashi wrestling belt + folded knot
 * - Head with dark hair, chonmage topknot, determined brows & eyes
 * - Distinct outfits/accessories (Headband, Gold Yokozuna Rope, Robe, Mask, Sunglasses)
 */
fun DrawScope.drawSumoWrestler(
    center: Offset,
    radius: Float,
    facingAngleRad: Float,
    speedRatio: Float,
    style: SumoStyle,
    dashActive: Boolean = false,
    onEdge: Boolean = false,
    timeSec: Float = 0f
) {
    val r = radius.coerceAtLeast(8f)
    val deg = (facingAngleRad * 180.0 / PI).toFloat()
    val stride = sin(timeSec * (6f + speedRatio * 14f)) * r * 0.10f * speedRatio.coerceIn(0f, 1f)

    // Ground shadow
    drawCircle(
        color = Color(0x45000000),
        radius = r * 1.06f,
        center = Offset(center.x + r * 0.10f, center.y + r * 0.16f)
    )

    // Dash burst ring or edge resistance glow
    if (dashActive) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(style.color.glowColor.copy(alpha = 0.72f), Color.Transparent),
                center = center,
                radius = (r * 1.65f).coerceAtLeast(1f)
            ),
            radius = r * 1.65f,
            center = center
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.75f),
            radius = r * 1.24f,
            center = center,
            style = Stroke(width = 2.5.dp.toPx())
        )
    } else if (onEdge) {
        drawCircle(
            color = ArcadeGold.copy(alpha = 0.35f + 0.2f * sin(timeSec * 14f)),
            radius = r * 1.22f,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )
    }

    withTransform({
        translate(center.x, center.y)
        rotate(degrees = deg, pivot = Offset.Zero)
    }) {
        // Optional subtle motion streaks behind wrestler when moving fast / dashing
        if (dashActive || speedRatio > 0.55f) {
            val trailAlpha = if (dashActive) 0.55f else 0.26f * speedRatio
            drawLine(
                color = Color.White.copy(alpha = trailAlpha),
                start = Offset(-r * 0.9f, -r * 0.45f),
                end = Offset(-r * 1.48f, -r * 0.52f),
                strokeWidth = (r * 0.12f).coerceAtLeast(1.5f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White.copy(alpha = trailAlpha),
                start = Offset(-r * 0.9f, r * 0.45f),
                end = Offset(-r * 1.48f, r * 0.52f),
                strokeWidth = (r * 0.12f).coerceAtLeast(1.5f),
                cap = StrokeCap.Round
            )
        }

        // Broad pushing arms (swing gently while stepping)
        drawCircle(
            color = SkinDark,
            radius = r * 0.34f,
            center = Offset(r * 0.48f + stride, -r * 0.74f)
        )
        drawCircle(
            color = SkinLight,
            radius = r * 0.27f,
            center = Offset(r * 0.48f + stride, -r * 0.74f)
        )
        drawCircle(
            color = SkinDark,
            radius = r * 0.34f,
            center = Offset(r * 0.48f - stride, r * 0.74f)
        )
        drawCircle(
            color = SkinLight,
            radius = r * 0.27f,
            center = Offset(r * 0.48f - stride, r * 0.74f)
        )

        // Traditional Robe (Haori / Kesho cape) draped across back & shoulders
        if (style.accessory == SumoAccessory.ROBE) {
            val robePath = Path().apply {
                moveTo(r * 0.12f, -r * 0.96f)
                quadraticTo(-r * 1.15f, -r * 0.90f, -r * 1.06f, 0f)
                quadraticTo(-r * 1.15f, r * 0.90f, r * 0.12f, r * 0.96f)
                quadraticTo(-r * 0.25f, 0f, r * 0.12f, -r * 0.96f)
                close()
            }
            drawPath(robePath, color = style.color.darkColor)
            drawPath(robePath, color = ArcadeGold.copy(alpha = 0.9f), style = Stroke(width = (r * 0.10f).coerceAtLeast(1.5f), join = StrokeJoin.Round))
        }

        // Round heavy sumo torso outline + skin gradient
        drawCircle(
            color = SkinDark,
            radius = r * 0.95f,
            center = Offset.Zero
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(SkinLight, SkinMid, SkinDark),
                center = Offset(r * 0.24f, -r * 0.22f),
                radius = (r * 1.25f).coerceAtLeast(1f)
            ),
            radius = r * 0.88f,
            center = Offset.Zero
        )

        // Custom-colored Mawashi wrestling belt wrapped horizontally across the hips/waist
        val beltWidth = r * 0.44f
        drawRoundRect(
            color = style.color.darkColor,
            topLeft = Offset(-r * 0.56f, -r * 0.90f),
            size = Size(beltWidth + 3f, r * 1.80f),
            cornerRadius = CornerRadius(r * 0.22f)
        )
        drawRoundRect(
            color = style.color.color,
            topLeft = Offset(-r * 0.52f, -r * 0.88f),
            size = Size(beltWidth, r * 1.76f),
            cornerRadius = CornerRadius(r * 0.20f)
        )
        // Glossy silk mawashi center band highlight
        drawRoundRect(
            color = style.color.glowColor.copy(alpha = 0.55f),
            topLeft = Offset(-r * 0.45f, -r * 0.68f),
            size = Size(beltWidth * 0.36f, r * 1.36f),
            cornerRadius = CornerRadius(r * 0.14f)
        )
        // Folded mawashi back knot
        drawRoundRect(
            color = style.color.darkColor,
            topLeft = Offset(-r * 0.86f, -r * 0.24f),
            size = Size(r * 0.38f, r * 0.48f),
            cornerRadius = CornerRadius(r * 0.12f)
        )
        drawRoundRect(
            color = style.color.color,
            topLeft = Offset(-r * 0.82f, -r * 0.19f),
            size = Size(r * 0.30f, r * 0.38f),
            cornerRadius = CornerRadius(r * 0.10f)
        )

        // Yokozuna Champion Gold Rope + white paper shide pendants!
        if (style.accessory == SumoAccessory.CHAMPION_GOLD) {
            drawRoundRect(
                color = Color(0xFF8C6200),
                topLeft = Offset(-r * 0.46f, -r * 0.94f),
                size = Size(r * 0.34f, r * 1.88f),
                cornerRadius = CornerRadius(r * 0.16f)
            )
            drawRoundRect(
                color = ArcadeGold,
                topLeft = Offset(-r * 0.42f, -r * 0.90f),
                size = Size(r * 0.26f, r * 1.80f),
                cornerRadius = CornerRadius(r * 0.13f)
            )
            // White shide zig-zag pendants
            for (side in listOf(-0.48f, 0f, 0.48f)) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(-r * 0.62f, r * side - r * 0.08f),
                    size = Size(r * 0.22f, r * 0.16f),
                    cornerRadius = CornerRadius(2f)
                )
            }
        }

        // Player color shoulder ring outline for crystal-clear readability in fast battles
        drawCircle(
            color = style.color.color.copy(alpha = 0.82f),
            radius = r * 0.94f,
            center = Offset.Zero,
            style = Stroke(width = (r * 0.11f).coerceAtLeast(1.8f))
        )

        // Head sitting prominently forward
        val headCenter = Offset(r * 0.22f, 0f)
        val headR = r * 0.50f
        drawCircle(color = SkinDark, radius = headR * 1.05f, center = headCenter)
        drawCircle(color = SkinLight, radius = headR, center = headCenter)

        // Classic dark hair cap + chonmage topknot bun
        drawArc(
            color = HairDark,
            startAngle = 95f,
            sweepAngle = 170f,
            useCenter = true,
            topLeft = Offset(headCenter.x - headR * 1.02f, headCenter.y - headR * 1.02f),
            size = Size(headR * 2.04f, headR * 2.04f)
        )
        // Topknot bun & tie
        drawRoundRect(
            color = HairDark,
            topLeft = Offset(headCenter.x - headR * 0.72f, headCenter.y - headR * 0.22f),
            size = Size(headR * 0.78f, headR * 0.44f),
            cornerRadius = CornerRadius(headR * 0.22f)
        )
        drawLine(
            color = Color(0xFFFFD54F),
            start = Offset(headCenter.x - headR * 0.22f, headCenter.y - headR * 0.22f),
            end = Offset(headCenter.x - headR * 0.22f, headCenter.y + headR * 0.22f),
            strokeWidth = (headR * 0.12f).coerceAtLeast(1.2f)
        )

        // Headband (Hachimaki) with fluttering rear tails
        if (style.accessory == SumoAccessory.HEADBAND) {
            drawRoundRect(
                color = Color.White,
                topLeft = Offset(headCenter.x + headR * 0.02f, headCenter.y - headR * 0.96f),
                size = Size(headR * 0.28f, headR * 1.92f),
                cornerRadius = CornerRadius(headR * 0.12f)
            )
            // Knot tails fluttering behind head
            drawLine(
                color = style.color.color,
                start = Offset(headCenter.x - headR * 0.72f, -r * 0.12f),
                end = Offset(headCenter.x - headR * 1.32f, -r * 0.28f + stride * 0.8f),
                strokeWidth = (r * 0.11f).coerceAtLeast(1.6f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color.White,
                start = Offset(headCenter.x - headR * 0.72f, r * 0.12f),
                end = Offset(headCenter.x - headR * 1.32f, r * 0.28f - stride * 0.8f),
                strokeWidth = (r * 0.11f).coerceAtLeast(1.6f),
                cap = StrokeCap.Round
            )
        }

        // Kabuki Mask / Lucha Face Mask
        if (style.accessory == SumoAccessory.MASK) {
            drawArc(
                color = style.color.color,
                startAngle = -85f,
                sweepAngle = 170f,
                useCenter = true,
                topLeft = Offset(headCenter.x - headR * 0.92f, headCenter.y - headR * 0.92f),
                size = Size(headR * 1.84f, headR * 1.84f)
            )
            // Bold white kabuki mask trim
            drawArc(
                color = Color.White.copy(alpha = 0.9f),
                startAngle = -72f,
                sweepAngle = 144f,
                useCenter = false,
                topLeft = Offset(headCenter.x - headR * 0.76f, headCenter.y - headR * 0.76f),
                size = Size(headR * 1.52f, headR * 1.52f),
                style = Stroke(width = (headR * 0.12f).coerceAtLeast(1.4f))
            )
        }

        // Focused eyes & determined brows
        val eyeX = headCenter.x + headR * 0.44f
        val eyeOffsetY = headR * 0.34f
        if (style.accessory == SumoAccessory.SUNGLASSES) {
            // Sleek arcade sunglasses
            drawRoundRect(
                color = Color(0xFF0E1324),
                topLeft = Offset(eyeX - headR * 0.14f, headCenter.y - headR * 0.62f),
                size = Size(headR * 0.42f, headR * 1.24f),
                cornerRadius = CornerRadius(headR * 0.16f)
            )
            // Lens shine bars
            drawLine(
                color = Color(0xAAFFFFFF),
                start = Offset(eyeX - headR * 0.04f, headCenter.y - headR * 0.46f),
                end = Offset(eyeX + headR * 0.16f, headCenter.y - headR * 0.24f),
                strokeWidth = (headR * 0.09f).coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xAAFFFFFF),
                start = Offset(eyeX - headR * 0.04f, headCenter.y + headR * 0.18f),
                end = Offset(eyeX + headR * 0.16f, headCenter.y + headR * 0.40f),
                strokeWidth = (headR * 0.09f).coerceAtLeast(1f),
                cap = StrokeCap.Round
            )
        } else {
            val eyeColor = if (style.accessory == SumoAccessory.MASK) ArcadeGold else Color(0xFF141117)
            drawCircle(eyeColor, radius = (headR * 0.15f).coerceAtLeast(1.6f), center = Offset(eyeX, headCenter.y - eyeOffsetY))
            drawCircle(eyeColor, radius = (headR * 0.15f).coerceAtLeast(1.6f), center = Offset(eyeX, headCenter.y + eyeOffsetY))
            // Determined furrowed brows
            drawLine(
                color = HairDark,
                start = Offset(eyeX - headR * 0.14f, headCenter.y - eyeOffsetY - headR * 0.18f),
                end = Offset(eyeX + headR * 0.10f, headCenter.y - headR * 0.12f),
                strokeWidth = (headR * 0.10f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
            drawLine(
                color = HairDark,
                start = Offset(eyeX - headR * 0.14f, headCenter.y + eyeOffsetY + headR * 0.18f),
                end = Offset(eyeX + headR * 0.10f, headCenter.y + headR * 0.12f),
                strokeWidth = (headR * 0.10f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
        }
    }
}

/**
 * Live interactive Sumo wrestler preview badge used inside AccessoriesDialog.
 */
@Composable
fun SumoWrestlerPreview(
    style: SumoStyle,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(SandCenter, SandEdge)
                )
            )
            .border(2.dp, style.color.color.copy(alpha = 0.9f), CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawSumoWrestler(
                center = Offset(this.size.width * 0.50f, this.size.height * 0.52f),
                radius = (this.size.minDimension * 0.34f).coerceAtLeast(10f),
                facingAngleRad = -0.35f,
                speedRatio = 0.2f,
                style = style,
                dashActive = false,
                onEdge = false,
                timeSec = 0.5f
            )
        }
    }
}
