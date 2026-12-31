package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.example.model.HockeyAccessory
import com.example.model.PaintAccessory
import com.example.model.RaceStyle
import com.example.model.RaceVehicleType
import com.example.model.SnakeAccessory
import com.example.model.SnakeColorOption
import com.example.model.SnakePattern
import com.example.model.SumoAccessory
import com.example.ui.theme.ArcadeGold
import kotlin.math.min

private val CartoonInk = Color(0xFF1A1633)
private val CartoonWhite = Color(0xFFFFFFFF)
private val CartoonGoldDark = Color(0xFFB87400)
private val CartoonRed = Color(0xFFFF4D6D)
private val CartoonRedDark = Color(0xFFB71C3B)
private val CartoonBlue = Color(0xFF29B6F6)
private val CartoonPink = Color(0xFFFF4081)
private val CartoonYellow = Color(0xFFFFEA00)
private val CartoonSlate = Color(0xFF26304A)

@Composable
fun SnakePatternArtwork(
    pattern: SnakePattern,
    colorOption: SnakeColorOption,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val segW = w * 0.86f
        val segH = h * 0.60f
        val left = (w - segW) / 2f
        val top = (h - segH) / 2f
        val cr = CornerRadius(segH * 0.5f)
        val stroke = (min(w, h) * 0.065f).coerceIn(2f, 4f)

        // Cartoon drop shadow
        drawRoundRect(
            color = CartoonInk.copy(alpha = 0.28f),
            topLeft = Offset(left, top + stroke * 0.9f),
            size = Size(segW, segH),
            cornerRadius = cr
        )
        // Main plump body tube
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(colorOption.glowColor, colorOption.color, colorOption.darkColor),
                startY = top,
                endY = top + segH
            ),
            topLeft = Offset(left, top),
            size = Size(segW, segH),
            cornerRadius = cr
        )

        val cx = w / 2f
        val cy = h / 2f
        when (pattern) {
            SnakePattern.SPOTS -> {
                val r = segH * 0.22f
                listOf(Offset(-segW * 0.26f, -segH * 0.06f), Offset(0f, segH * 0.08f), Offset(segW * 0.25f, -segH * 0.06f)).forEach { o ->
                    drawCircle(colorOption.patternColor, radius = r, center = Offset(cx + o.x, cy + o.y))
                    drawCircle(CartoonInk, radius = r, center = Offset(cx + o.x, cy + o.y), style = Stroke(stroke * 0.5f))
                }
            }
            SnakePattern.STRIPES -> {
                listOf(-segW * 0.25f, 0f, segW * 0.25f).forEach { ox ->
                    drawRoundRect(
                        color = colorOption.patternColor,
                        topLeft = Offset(cx + ox - segW * 0.065f, top + stroke * 0.7f),
                        size = Size(segW * 0.13f, segH - stroke * 1.4f),
                        cornerRadius = CornerRadius(segW * 0.06f)
                    )
                }
            }
            SnakePattern.DIAMONDS -> {
                listOf(-segW * 0.24f, 0f, segW * 0.24f).forEach { ox ->
                    val dw = segW * 0.11f
                    val dh = segH * 0.30f
                    val path = Path().apply {
                        moveTo(cx + ox, cy - dh)
                        lineTo(cx + ox + dw, cy)
                        lineTo(cx + ox, cy + dh)
                        lineTo(cx + ox - dw, cy)
                        close()
                    }
                    drawPath(path, color = colorOption.patternColor)
                    drawPath(path, color = CartoonInk, style = Stroke(stroke * 0.5f, join = StrokeJoin.Round))
                }
            }
            SnakePattern.SOLID -> {
                // Glossy cartoon belly shine
                drawRoundRect(
                    color = CartoonWhite.copy(alpha = 0.55f),
                    topLeft = Offset(left + segW * 0.16f, top + segH * 0.16f),
                    size = Size(segW * 0.68f, segH * 0.22f),
                    cornerRadius = CornerRadius(segH * 0.12f)
                )
            }
        }

        // Bold cartoon outline
        drawRoundRect(
            color = CartoonInk,
            topLeft = Offset(left, top),
            size = Size(segW, segH),
            cornerRadius = cr,
            style = Stroke(stroke)
        )
    }
}

@Composable
fun SnakeAccessoryArtwork(
    accessory: SnakeAccessory,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = min(w, h)
        val cx = w / 2f
        val cy = h / 2f
        val stroke = (s * 0.065f).coerceIn(2f, 3.8f)

        when (accessory) {
            SnakeAccessory.NONE -> drawNoAccessoryIcon(cx, cy, s * 0.34f, stroke)
            SnakeAccessory.CROWN -> drawCartoonCrown(cx, cy + s * 0.03f, s * 0.78f, s * 0.56f, stroke)
            SnakeAccessory.PARTY_HAT -> drawCartoonPartyHat(cx, cy + s * 0.05f, s * 0.62f, s * 0.76f, stroke)
            SnakeAccessory.CAP -> drawCartoonCap(cx, cy + s * 0.04f, s * 0.78f, s * 0.48f, accentColor, stroke)
            SnakeAccessory.GLASSES -> drawCartoonGlasses(cx, cy, s * 0.86f, s * 0.38f, stroke, tintedDark = true)
            SnakeAccessory.SCARF -> drawCartoonScarf(cx, cy + s * 0.02f, s * 0.78f, s * 0.56f, CartoonRed, CartoonWhite, stroke)
        }
    }
}

@Composable
fun SumoAccessoryArtwork(
    accessory: SumoAccessory,
    accentColor: Color,
    accentDark: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = min(w, h)
        val cx = w / 2f
        val cy = h / 2f
        val stroke = (s * 0.065f).coerceIn(2f, 3.8f)

        when (accessory) {
            SumoAccessory.NONE -> drawNoAccessoryIcon(cx, cy, s * 0.34f, stroke)
            SumoAccessory.HEADBAND -> {
                // Fluttering tails
                val tail1 = Path().apply {
                    moveTo(cx + s * 0.12f, cy - s * 0.04f)
                    lineTo(cx + s * 0.42f, cy + s * 0.14f)
                    lineTo(cx + s * 0.36f, cy + s * 0.28f)
                    lineTo(cx + s * 0.08f, cy + s * 0.08f)
                    close()
                }
                val tail2 = Path().apply {
                    moveTo(cx + s * 0.04f, cy + s * 0.04f)
                    lineTo(cx + s * 0.22f, cy + s * 0.34f)
                    lineTo(cx + s * 0.06f, cy + s * 0.36f)
                    lineTo(cx - s * 0.06f, cy + s * 0.06f)
                    close()
                }
                drawPath(tail1, color = accentColor)
                drawPath(tail1, color = CartoonInk, style = Stroke(stroke, join = StrokeJoin.Round))
                drawPath(tail2, color = CartoonWhite)
                drawPath(tail2, color = CartoonInk, style = Stroke(stroke, join = StrokeJoin.Round))
                // White hachimaki wrap
                drawRoundRect(
                    color = CartoonWhite,
                    topLeft = Offset(cx - s * 0.40f, cy - s * 0.16f),
                    size = Size(s * 0.78f, s * 0.28f),
                    cornerRadius = CornerRadius(s * 0.12f)
                )
                drawCircle(accentColor, radius = s * 0.085f, center = Offset(cx - s * 0.04f, cy - s * 0.02f))
                drawRoundRect(
                    color = CartoonInk,
                    topLeft = Offset(cx - s * 0.40f, cy - s * 0.16f),
                    size = Size(s * 0.78f, s * 0.28f),
                    cornerRadius = CornerRadius(s * 0.12f),
                    style = Stroke(stroke)
                )
            }
            SumoAccessory.CHAMPION_GOLD -> {
                // Thick braided Yokozuna gold rope
                drawRoundRect(
                    color = ArcadeGold,
                    topLeft = Offset(cx - s * 0.42f, cy - s * 0.26f),
                    size = Size(s * 0.84f, s * 0.26f),
                    cornerRadius = CornerRadius(s * 0.13f)
                )
                drawRoundRect(
                    color = CartoonInk,
                    topLeft = Offset(cx - s * 0.42f, cy - s * 0.26f),
                    size = Size(s * 0.84f, s * 0.26f),
                    cornerRadius = CornerRadius(s * 0.13f),
                    style = Stroke(stroke)
                )
                // White shide zig-zag pendants
                listOf(-s * 0.24f, 0f, s * 0.24f).forEach { ox ->
                    val pendant = Path().apply {
                        moveTo(cx + ox - s * 0.06f, cy - s * 0.01f)
                        lineTo(cx + ox + s * 0.06f, cy - s * 0.01f)
                        lineTo(cx + ox + s * 0.08f, cy + s * 0.16f)
                        lineTo(cx + ox + s * 0.02f, cy + s * 0.16f)
                        lineTo(cx + ox + s * 0.06f, cy + s * 0.34f)
                        lineTo(cx + ox - s * 0.08f, cy + s * 0.34f)
                        lineTo(cx + ox - s * 0.04f, cy + s * 0.16f)
                        close()
                    }
                    drawPath(pendant, color = CartoonWhite)
                    drawPath(pendant, color = CartoonInk, style = Stroke(stroke * 0.72f, join = StrokeJoin.Round))
                }
            }
            SumoAccessory.ROBE -> {
                val cape = Path().apply {
                    moveTo(cx - s * 0.24f, cy - s * 0.34f)
                    lineTo(cx + s * 0.24f, cy - s * 0.34f)
                    lineTo(cx + s * 0.42f, cy + s * 0.34f)
                    quadraticTo(cx, cy + s * 0.44f, cx - s * 0.42f, cy + s * 0.34f)
                    close()
                }
                drawPath(cape, color = accentColor)
                drawPath(cape, color = ArcadeGold, style = Stroke(stroke * 1.9f, join = StrokeJoin.Round))
                drawPath(cape, color = CartoonInk, style = Stroke(stroke, join = StrokeJoin.Round))
                // Inner collar
                val collar = Path().apply {
                    moveTo(cx - s * 0.16f, cy - s * 0.34f)
                    lineTo(cx, cy - s * 0.06f)
                    lineTo(cx + s * 0.16f, cy - s * 0.34f)
                }
                drawPath(collar, color = accentDark)
                drawPath(collar, color = ArcadeGold, style = Stroke(stroke * 0.9f, join = StrokeJoin.Round))
            }
            SumoAccessory.MASK -> {
                drawOval(
                    color = accentColor,
                    topLeft = Offset(cx - s * 0.34f, cy - s * 0.36f),
                    size = Size(s * 0.68f, s * 0.72f)
                )
                drawOval(
                    color = CartoonInk,
                    topLeft = Offset(cx - s * 0.34f, cy - s * 0.36f),
                    size = Size(s * 0.68f, s * 0.72f),
                    style = Stroke(stroke)
                )
                // Kabuki golden forehead crest
                val crest = Path().apply {
                    moveTo(cx, cy - s * 0.30f)
                    lineTo(cx + s * 0.10f, cy - s * 0.12f)
                    lineTo(cx - s * 0.10f, cy - s * 0.12f)
                    close()
                }
                drawPath(crest, color = ArcadeGold)
                // Mask eye cutouts
                listOf(-s * 0.14f, s * 0.14f).forEach { ox ->
                    drawOval(
                        color = ArcadeGold,
                        topLeft = Offset(cx + ox - s * 0.09f, cy - s * 0.04f),
                        size = Size(s * 0.18f, s * 0.11f)
                    )
                    drawOval(
                        color = CartoonInk,
                        topLeft = Offset(cx + ox - s * 0.09f, cy - s * 0.04f),
                        size = Size(s * 0.18f, s * 0.11f),
                        style = Stroke(stroke * 0.55f)
                    )
                }
                // Bold white cheek stripes
                drawLine(CartoonWhite, Offset(cx - s * 0.22f, cy + s * 0.16f), Offset(cx - s * 0.06f, cy + s * 0.22f), stroke * 0.85f, StrokeCap.Round)
                drawLine(CartoonWhite, Offset(cx + s * 0.22f, cy + s * 0.16f), Offset(cx + s * 0.06f, cy + s * 0.22f), stroke * 0.85f, StrokeCap.Round)
            }
            SumoAccessory.SUNGLASSES -> drawCartoonGlasses(cx, cy, s * 0.86f, s * 0.38f, stroke, tintedDark = true)
        }
    }
}

@Composable
fun RaceVehicleArtwork(
    vehicle: RaceVehicleType,
    colorOption: SnakeColorOption,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Subtle cartoon track oval pill behind vehicle
        drawRoundRect(
            color = Color(0xFF283044),
            topLeft = Offset(w * 0.04f, h * 0.18f),
            size = Size(w * 0.92f, h * 0.64f),
            cornerRadius = CornerRadius(h * 0.32f)
        )
        drawLine(
            color = CartoonWhite.copy(alpha = 0.4f),
            start = Offset(w * 0.14f, h * 0.5f),
            end = Offset(w * 0.86f, h * 0.5f),
            strokeWidth = 2f,
            cap = StrokeCap.Round
        )
        drawRaceVehicle(
            center = Offset(w * 0.50f, h * 0.50f),
            length = (w * 0.72f).coerceAtLeast(24f),
            style = RaceStyle(color = colorOption, vehicle = vehicle),
            boostPulse = 0.32f
        )
    }
}

@Composable
fun PaintAccessoryArtwork(
    accessory: PaintAccessory,
    accentColor: Color,
    accentDark: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = min(w, h)
        val cx = w / 2f
        val cy = h / 2f
        val stroke = (s * 0.065f).coerceIn(2f, 3.8f)

        when (accessory) {
            PaintAccessory.NONE -> drawNoAccessoryIcon(cx, cy, s * 0.34f, stroke)
            PaintAccessory.BERET -> {
                // Cute French painter beret!
                drawRoundRect(
                    color = accentDark,
                    topLeft = Offset(cx - s * 0.30f, cy + s * 0.10f),
                    size = Size(s * 0.60f, s * 0.16f),
                    cornerRadius = CornerRadius(s * 0.08f)
                )
                withTransform({ rotate(-10f, pivot = Offset(cx, cy)) }) {
                    drawOval(
                        color = accentColor,
                        topLeft = Offset(cx - s * 0.40f, cy - s * 0.22f),
                        size = Size(s * 0.80f, s * 0.42f)
                    )
                    drawOval(
                        color = CartoonWhite.copy(alpha = 0.42f),
                        topLeft = Offset(cx - s * 0.24f, cy - s * 0.16f),
                        size = Size(s * 0.36f, s * 0.12f)
                    )
                    drawOval(
                        color = CartoonInk,
                        topLeft = Offset(cx - s * 0.40f, cy - s * 0.22f),
                        size = Size(s * 0.80f, s * 0.42f),
                        style = Stroke(stroke)
                    )
                }
                // Little stem nub on top
                drawLine(CartoonInk, Offset(cx, cy - s * 0.20f), Offset(cx + s * 0.05f, cy - s * 0.34f), stroke * 1.15f, StrokeCap.Round)
            }
            PaintAccessory.CAP -> drawCartoonCap(cx, cy + s * 0.04f, s * 0.78f, s * 0.48f, accentColor, stroke)
            PaintAccessory.CROWN -> drawCartoonCrown(cx, cy + s * 0.03f, s * 0.78f, s * 0.56f, stroke)
            PaintAccessory.HEADBAND -> {
                drawRoundRect(
                    color = CartoonWhite,
                    topLeft = Offset(cx - s * 0.40f, cy - s * 0.14f),
                    size = Size(s * 0.80f, s * 0.28f),
                    cornerRadius = CornerRadius(s * 0.12f)
                )
                drawRect(accentColor, Offset(cx - s * 0.38f, cy - s * 0.045f), Size(s * 0.76f, s * 0.09f))
                drawRoundRect(
                    color = CartoonInk,
                    topLeft = Offset(cx - s * 0.40f, cy - s * 0.14f),
                    size = Size(s * 0.80f, s * 0.28f),
                    cornerRadius = CornerRadius(s * 0.12f),
                    style = Stroke(stroke)
                )
            }
            PaintAccessory.GLASSES -> drawCartoonGlasses(cx, cy, s * 0.86f, s * 0.38f, stroke, tintedDark = false)
        }
    }
}

@Composable
fun HockeyAccessoryArtwork(
    accessory: HockeyAccessory,
    accentColor: Color,
    accentDark: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val s = min(w, h)
        val cx = w / 2f
        val cy = h / 2f
        val stroke = (s * 0.065f).coerceIn(2f, 3.8f)

        when (accessory) {
            HockeyAccessory.NONE -> drawNoAccessoryIcon(cx, cy, s * 0.34f, stroke)
            HockeyAccessory.HELMET -> drawCartoonHelmet(cx, cy + s * 0.02f, s * 0.72f, accentColor, withVisor = false, stroke = stroke)
            HockeyAccessory.VISOR -> drawCartoonHelmet(cx, cy + s * 0.02f, s * 0.72f, accentColor, withVisor = true, stroke = stroke)
            HockeyAccessory.CAPTAIN_C -> {
                // Golden Captain "C" emblem shield
                drawCircle(ArcadeGold, radius = s * 0.36f, center = Offset(cx, cy))
                drawCircle(CartoonInk, radius = s * 0.36f, center = Offset(cx, cy), style = Stroke(stroke))
                drawArc(
                    color = accentDark,
                    startAngle = 42f,
                    sweepAngle = 276f,
                    useCenter = false,
                    topLeft = Offset(cx - s * 0.18f, cy - s * 0.18f),
                    size = Size(s * 0.36f, s * 0.36f),
                    style = Stroke(width = s * 0.13f, cap = StrokeCap.Round)
                )
            }
            HockeyAccessory.CROWN -> drawCartoonCrown(cx, cy + s * 0.03f, s * 0.78f, s * 0.56f, stroke)
            HockeyAccessory.SCARF -> drawCartoonScarf(cx, cy + s * 0.02f, s * 0.78f, s * 0.56f, ArcadeGold, accentColor, stroke)
        }
    }
}

private fun DrawScope.drawNoAccessoryIcon(cx: Float, cy: Float, r: Float, stroke: Float) {
    drawCircle(Color(0xFFE0E5F5), radius = r, center = Offset(cx, cy))
    drawCircle(Color(0xFF9AA5C4), radius = r, center = Offset(cx, cy), style = Stroke(stroke * 0.9f))
    val d = r * 0.62f
    drawLine(Color(0xFF7B87A8), Offset(cx - d, cy + d), Offset(cx + d, cy - d), stroke * 1.15f, StrokeCap.Round)
}

private fun DrawScope.drawCartoonCrown(cx: Float, cy: Float, w: Float, h: Float, stroke: Float) {
    val left = cx - w / 2f
    val right = cx + w / 2f
    val bottom = cy + h / 2f
    val top = cy - h / 2f
    val crown = Path().apply {
        moveTo(left + w * 0.06f, bottom - h * 0.18f)
        lineTo(left, top + h * 0.18f)
        lineTo(left + w * 0.28f, top + h * 0.52f)
        lineTo(cx, top)
        lineTo(right - w * 0.28f, top + h * 0.52f)
        lineTo(right, top + h * 0.18f)
        lineTo(right - w * 0.06f, bottom - h * 0.18f)
        close()
    }
    drawPath(crown, color = ArcadeGold)
    drawPath(crown, color = CartoonInk, style = Stroke(stroke, join = StrokeJoin.Round))
    // Base band
    drawRoundRect(
        color = CartoonGoldDark,
        topLeft = Offset(left + w * 0.04f, bottom - h * 0.22f),
        size = Size(w * 0.92f, h * 0.24f),
        cornerRadius = CornerRadius(h * 0.08f)
    )
    drawRoundRect(
        color = CartoonInk,
        topLeft = Offset(left + w * 0.04f, bottom - h * 0.22f),
        size = Size(w * 0.92f, h * 0.24f),
        cornerRadius = CornerRadius(h * 0.08f),
        style = Stroke(stroke)
    )
    // Jewels
    drawCircle(CartoonRed, radius = h * 0.11f, center = Offset(cx, bottom - h * 0.42f))
    drawCircle(CartoonBlue, radius = h * 0.08f, center = Offset(cx - w * 0.25f, bottom - h * 0.36f))
    drawCircle(CartoonBlue, radius = h * 0.08f, center = Offset(cx + w * 0.25f, bottom - h * 0.36f))
    // Tip pearls
    drawCircle(CartoonYellow, radius = h * 0.085f, center = Offset(cx, top + h * 0.02f))
    drawCircle(CartoonInk, radius = h * 0.085f, center = Offset(cx, top + h * 0.02f), style = Stroke(stroke * 0.6f))
}

private fun DrawScope.drawCartoonPartyHat(cx: Float, cy: Float, w: Float, h: Float, stroke: Float) {
    val bottom = cy + h * 0.40f
    val top = cy - h * 0.44f
    val cone = Path().apply {
        moveTo(cx, top)
        lineTo(cx + w * 0.46f, bottom)
        quadraticTo(cx, bottom + h * 0.12f, cx - w * 0.46f, bottom)
        close()
    }
    drawPath(cone, color = CartoonPink)
    // Fun stripes clipped visually via centered lines
    drawLine(CartoonYellow, Offset(cx - w * 0.30f, cy + h * 0.18f), Offset(cx + w * 0.28f, cy + h * 0.02f), stroke * 1.6f, StrokeCap.Round)
    drawLine(CartoonBlue, Offset(cx - w * 0.18f, cy - h * 0.08f), Offset(cx + w * 0.16f, cy - h * 0.20f), stroke * 1.4f, StrokeCap.Round)
    drawPath(cone, color = CartoonInk, style = Stroke(stroke, join = StrokeJoin.Round))
    // Pom-pom
    drawCircle(CartoonYellow, radius = w * 0.18f, center = Offset(cx, top))
    drawCircle(CartoonInk, radius = w * 0.18f, center = Offset(cx, top), style = Stroke(stroke * 0.85f))
}

private fun DrawScope.drawCartoonCap(cx: Float, cy: Float, w: Float, h: Float, capColor: Color, stroke: Float) {
    // Back dome
    drawArc(
        color = capColor,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - w * 0.42f, cy - h * 0.56f),
        size = Size(w * 0.76f, h * 1.12f)
    )
    drawArc(
        color = CartoonWhite.copy(alpha = 0.4f),
        startAngle = 200f,
        sweepAngle = 60f,
        useCenter = false,
        topLeft = Offset(cx - w * 0.34f, cy - h * 0.44f),
        size = Size(w * 0.60f, h * 0.88f),
        style = Stroke(stroke * 0.9f, cap = StrokeCap.Round)
    )
    drawArc(
        color = CartoonInk,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(cx - w * 0.42f, cy - h * 0.56f),
        size = Size(w * 0.76f, h * 1.12f),
        style = Stroke(stroke, join = StrokeJoin.Round)
    )
    // Forward visor brim
    drawRoundRect(
        color = CartoonSlate,
        topLeft = Offset(cx - w * 0.42f, cy - h * 0.04f),
        size = Size(w * 0.90f, h * 0.24f),
        cornerRadius = CornerRadius(h * 0.12f)
    )
    drawRoundRect(
        color = CartoonInk,
        topLeft = Offset(cx - w * 0.42f, cy - h * 0.04f),
        size = Size(w * 0.90f, h * 0.24f),
        cornerRadius = CornerRadius(h * 0.12f),
        style = Stroke(stroke)
    )
    // Top button
    drawCircle(CartoonWhite, radius = h * 0.10f, center = Offset(cx - w * 0.04f, cy - h * 0.58f))
    drawCircle(CartoonInk, radius = h * 0.10f, center = Offset(cx - w * 0.04f, cy - h * 0.58f), style = Stroke(stroke * 0.65f))
}

private fun DrawScope.drawCartoonGlasses(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    stroke: Float,
    tintedDark: Boolean
) {
    val lensW = w * 0.40f
    val gap = w * 0.08f
    val lensColor = if (tintedDark) CartoonSlate else Color(0xFF7BE3FF)
    // Bridge
    drawLine(CartoonInk, Offset(cx - gap, cy - h * 0.12f), Offset(cx + gap, cy - h * 0.12f), stroke * 1.3f, StrokeCap.Round)
    // Left & Right Lenses
    listOf(cx - gap / 2f - lensW, cx + gap / 2f).forEach { lx ->
        drawRoundRect(
            color = lensColor,
            topLeft = Offset(lx, cy - h * 0.48f),
            size = Size(lensW, h * 0.96f),
            cornerRadius = CornerRadius(h * 0.34f)
        )
        // Diagonal glossy glint
        drawLine(
            color = CartoonWhite.copy(alpha = 0.72f),
            start = Offset(lx + lensW * 0.22f, cy - h * 0.22f),
            end = Offset(lx + lensW * 0.48f, cy + h * 0.18f),
            strokeWidth = stroke * 0.9f,
            cap = StrokeCap.Round
        )
        drawRoundRect(
            color = CartoonInk,
            topLeft = Offset(lx, cy - h * 0.48f),
            size = Size(lensW, h * 0.96f),
            cornerRadius = CornerRadius(h * 0.34f),
            style = Stroke(stroke * 1.1f)
        )
    }
}

private fun DrawScope.drawCartoonScarf(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    mainColor: Color,
    stripeColor: Color,
    stroke: Float
) {
    // Hanging scarf tail
    drawRoundRect(
        color = mainColor,
        topLeft = Offset(cx + w * 0.06f, cy - h * 0.06f),
        size = Size(w * 0.24f, h * 0.56f),
        cornerRadius = CornerRadius(w * 0.09f)
    )
    drawRect(stripeColor, Offset(cx + w * 0.08f, cy + h * 0.26f), Size(w * 0.20f, h * 0.10f))
    drawRoundRect(
        color = CartoonInk,
        topLeft = Offset(cx + w * 0.06f, cy - h * 0.06f),
        size = Size(w * 0.24f, h * 0.56f),
        cornerRadius = CornerRadius(w * 0.09f),
        style = Stroke(stroke)
    )
    // Neck wrap collar
    drawRoundRect(
        color = mainColor,
        topLeft = Offset(cx - w * 0.42f, cy - h * 0.34f),
        size = Size(w * 0.84f, h * 0.38f),
        cornerRadius = CornerRadius(h * 0.19f)
    )
    drawRect(stripeColor, Offset(cx - w * 0.22f, cy - h * 0.32f), Size(w * 0.12f, h * 0.34f))
    drawRect(stripeColor, Offset(cx + w * 0.08f, cy - h * 0.32f), Size(w * 0.12f, h * 0.34f))
    drawRoundRect(
        color = CartoonInk,
        topLeft = Offset(cx - w * 0.42f, cy - h * 0.34f),
        size = Size(w * 0.84f, h * 0.38f),
        cornerRadius = CornerRadius(h * 0.19f),
        style = Stroke(stroke)
    )
}

private fun DrawScope.drawCartoonHelmet(
    cx: Float,
    cy: Float,
    s: Float,
    helmetColor: Color,
    withVisor: Boolean,
    stroke: Float
) {
    // Helmet dome
    drawArc(
        color = helmetColor,
        startAngle = 145f,
        sweepAngle = 250f,
        useCenter = true,
        topLeft = Offset(cx - s * 0.46f, cy - s * 0.46f),
        size = Size(s * 0.92f, s * 0.92f)
    )
    // Glossy white streak
    drawArc(
        color = CartoonWhite.copy(alpha = 0.55f),
        startAngle = 200f,
        sweepAngle = 62f,
        useCenter = false,
        topLeft = Offset(cx - s * 0.34f, cy - s * 0.34f),
        size = Size(s * 0.68f, s * 0.68f),
        style = Stroke(stroke * 1.1f, cap = StrokeCap.Round)
    )
    drawArc(
        color = CartoonInk,
        startAngle = 145f,
        sweepAngle = 250f,
        useCenter = true,
        topLeft = Offset(cx - s * 0.46f, cy - s * 0.46f),
        size = Size(s * 0.92f, s * 0.92f),
        style = Stroke(stroke, join = StrokeJoin.Round)
    )
    // Earhole dot
    drawCircle(CartoonInk, radius = s * 0.08f, center = Offset(cx - s * 0.08f, cy + s * 0.10f))
    // Optional icy translucent visor shield
    if (withVisor) {
        drawRoundRect(
            color = Color(0xBB80E8FF),
            topLeft = Offset(cx + s * 0.04f, cy - s * 0.08f),
            size = Size(s * 0.44f, s * 0.30f),
            cornerRadius = CornerRadius(s * 0.14f)
        )
        drawLine(CartoonWhite, Offset(cx + s * 0.14f, cy - s * 0.02f), Offset(cx + s * 0.34f, cy + s * 0.16f), stroke * 0.8f, StrokeCap.Round)
        drawRoundRect(
            color = CartoonInk,
            topLeft = Offset(cx + s * 0.04f, cy - s * 0.08f),
            size = Size(s * 0.44f, s * 0.30f),
            cornerRadius = CornerRadius(s * 0.14f),
            style = Stroke(stroke * 0.9f)
        )
    }
    // Chin strap
    drawArc(
        color = CartoonInk,
        startAngle = 20f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(cx - s * 0.30f, cy + s * 0.02f),
        size = Size(s * 0.62f, s * 0.38f),
        style = Stroke(stroke * 0.85f, cap = StrokeCap.Round)
    )
}
