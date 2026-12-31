package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.model.AiDifficulty
import com.example.model.GameType
import com.example.model.LocalPlayerNames
import com.example.model.LocalStrings
import com.example.model.PlayerId
import com.example.model.PlayerScoreEntry
import com.example.model.PaintStyle
import com.example.model.RoundResult
import com.example.model.buildParticipants
import com.example.model.defaultPaintStyles
import com.example.ui.components.ArcadeBackdrop
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.InGameUtilityBar
import com.example.ui.components.PowerUpType
import com.example.ui.components.drawPainterAvatar
import com.example.ui.components.drawPowerUpOrb
import com.example.ui.components.drawShieldRing
import com.example.ui.components.drawSpeedAura
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeDanger
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeTextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val PAINT_COLS = 20
private const val PAINT_ROWS = 24
private const val PAINT_DURATION_SEC = 30f
private const val BRUSH_RADIUS = 0.044f
private const val MAX_PAINTER_SPEED = 0.68f

private class PainterAvatar(
    val id: PlayerId,
    val isBot: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var inputX: Float = 0f,
    var inputY: Float = 0f,
    var facingAngle: Float = 0f,
    var botTargetX: Float = 0.5f,
    var botTargetY: Float = 0.5f,
    var botTimer: Float = 0.4f,
    var paintedCount: Int = 0,
    var speedBoostTimer: Float = 0f,
    var shieldTimer: Float = 0f
)

private data class PaintPowerUp(
    val x: Float,
    val y: Float,
    val type: PowerUpType
)

private data class PaintSplash(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val life: Float
)

private data class ActiveDrag(
    val owner: PlayerId,
    val origin: Offset
)

@Composable
fun TerritoryPaintScreen(
    playerCount: Int,
    aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    paintStyles: Map<PlayerId, PaintStyle> = defaultPaintStyles(),
    tabletopMode: Boolean,
    soundEnabled: Boolean,
    musicPlaying: Boolean,
    soundEngine: SoundEngine,
    onHome: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleTabletop: () -> Unit,
    onOpenMusic: () -> Unit,
    onRoundFinished: (RoundResult) -> Unit
) {
    val defaultStyles = remember { defaultPaintStyles() }
    fun styleFor(id: PlayerId): PaintStyle = paintStyles[id] ?: defaultStyles.getValue(id)

    val participants = remember(playerCount) { buildParticipants(playerCount) }
    val grid = remember(playerCount) { IntArray(PAINT_COLS * PAINT_ROWS) { -1 } }
    val painters = remember(playerCount) {
        participants.map { p ->
            val (sx, sy) = when (p.id) {
                PlayerId.RED -> 0.22f to 0.78f
                PlayerId.BLUE -> 0.78f to 0.22f
                PlayerId.GREEN -> 0.22f to 0.22f
                PlayerId.YELLOW -> 0.78f to 0.78f
            }
            PainterAvatar(id = p.id, isBot = p.isBot, x = sx, y = sy)
        }
    }

    val splashes = remember { mutableStateListOf<PaintSplash>() }
    val powerUps = remember { mutableStateListOf<PaintPowerUp>() }
    var screenSize by remember { mutableStateOf(IntSize.Zero) }
    var countdown by remember { mutableIntStateOf(3) }
    var timeLeft by remember { mutableFloatStateOf(PAINT_DURATION_SEC) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var finished by remember { mutableStateOf(false) }
    var disposed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            disposed = true
            finished = true
            soundEngine.stopAll()
        }
    }

    fun paintUnder(p: PainterAvatar) {
        val cx = (p.x * PAINT_COLS).toInt().coerceIn(0, PAINT_COLS - 1)
        val cy = (p.y * PAINT_ROWS).toInt().coerceIn(0, PAINT_ROWS - 1)
        val wide = p.shieldTimer > 0f
        for (dx in -1..1) {
            for (dy in -1..1) {
                if (!wide && dx != 0 && dy != 0) continue // Shield widens brush to full 3x3!
                val gx = cx + dx
                val gy = cy + dy
                if (gx !in 0 until PAINT_COLS || gy !in 0 until PAINT_ROWS) continue
                val cellIdx = gy * PAINT_COLS + gx
                val prev = grid[cellIdx]
                if (prev != p.id.index) {
                    grid[cellIdx] = p.id.index
                    if (prev != -1) {
                        // Extra juicy splash when stealing an opponent's tile!
                        repeat(3) {
                            val a = Random.nextFloat() * Math.PI * 2.0
                            val sp = 0.08f + Random.nextFloat() * 0.16f
                            splashes.add(
                                PaintSplash(
                                    x = (gx + 0.5f) / PAINT_COLS,
                                    y = (gy + 0.5f) / PAINT_ROWS,
                                    vx = (cos(a) * sp).toFloat(),
                                    vy = (sin(a) * sp).toFloat(),
                                    color = styleFor(p.id).color.glowColor,
                                    life = 1f
                                )
                            )
                        }
                    }
                }
            }
        }
    }

    fun paintBomb(p: PainterAvatar) {
        val cx = (p.x * PAINT_COLS).toInt().coerceIn(0, PAINT_COLS - 1)
        val cy = (p.y * PAINT_ROWS).toInt().coerceIn(0, PAINT_ROWS - 1)
        val col = styleFor(p.id).color.glowColor
        for (dx in -2..2) {
            for (dy in -2..2) {
                val gx = cx + dx
                val gy = cy + dy
                if (gx !in 0 until PAINT_COLS || gy !in 0 until PAINT_ROWS) continue
                grid[gy * PAINT_COLS + gx] = p.id.index
            }
        }
        repeat(16) {
            val a = Random.nextFloat() * Math.PI * 2.0
            val sp = 0.14f + Random.nextFloat() * 0.25f
            splashes.add(
                PaintSplash(p.x, p.y, (cos(a) * sp).toFloat(), (sin(a) * sp).toFloat(), col, 1f)
            )
        }
    }

    fun recountTiles() {
        val counts = IntArray(4)
        for (v in grid) {
            if (v in 0..3) counts[v]++
        }
        for (p in painters) {
            p.paintedCount = counts[p.id.index]
        }
    }

    fun resolveDragOwner(pos: Offset): PlayerId {
        val w = screenSize.width.coerceAtLeast(1).toFloat()
        val h = screenSize.height.coerceAtLeast(1).toFloat()
        val nx = pos.x / w
        val ny = pos.y / h
        return when (playerCount) {
            1 -> PlayerId.RED
            2 -> if (ny >= 0.5f) PlayerId.RED else PlayerId.BLUE
            3 -> when {
                ny < 0.5f -> PlayerId.GREEN
                nx < 0.5f -> PlayerId.RED
                else -> PlayerId.BLUE
            }
            else -> when {
                ny < 0.5f && nx < 0.5f -> PlayerId.GREEN
                ny < 0.5f && nx >= 0.5f -> PlayerId.YELLOW
                ny >= 0.5f && nx < 0.5f -> PlayerId.RED
                else -> PlayerId.BLUE
            }
        }
    }

    fun chooseBotTarget(bot: PainterAvatar) {
        var bestX = Random.nextFloat() * 0.8f + 0.1f
        var bestY = Random.nextFloat() * 0.8f + 0.1f
        var bestScore = -1f
        val samples = when (aiDifficulty) {
            AiDifficulty.EASY -> 5
            AiDifficulty.MEDIUM -> 14
            AiDifficulty.HARD -> 28
        }
        repeat(samples) {
            val gx = Random.nextInt(PAINT_COLS)
            val gy = Random.nextInt(PAINT_ROWS)
            val v = grid[gy * PAINT_COLS + gx]
            if (v == bot.id.index) return@repeat
            val tx = (gx + 0.5f) / PAINT_COLS
            val ty = (gy + 0.5f) / PAINT_ROWS
            val dist = hypot(tx - bot.x, ty - bot.y).coerceAtLeast(0.05f)
            val bonus = when {
                v == -1 -> 1.5f
                aiDifficulty == AiDifficulty.HARD -> 1.85f
                else -> 1.15f
            }
            val sc = bonus / dist
            if (sc > bestScore) {
                bestScore = sc
                bestX = tx
                bestY = ty
            }
        }
        bot.botTargetX = bestX
        bot.botTargetY = bestY
    }

    LaunchedEffect(Unit) {
        painters.forEach { paintUnder(it) }
        recountTiles()
        frameTick++

        for (c in 3 downTo 1) {
            if (disposed || !isActive) return@LaunchedEffect
            countdown = c
            soundEngine.playCountdownTick()
            delay(600)
        }
        if (disposed || !isActive) return@LaunchedEffect
        countdown = 0
        soundEngine.playGo()
        delay(280)
        countdown = -1

        var lastNanos = 0L
        var lastBumpMs = 0L
        var powerSpawnTimer = 4.5f

        while (!finished && !disposed && isActive) {
            withFrameNanos { nanos ->
                if (finished || disposed) return@withFrameNanos
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos
                animTime += dt
                timeLeft = (timeLeft - dt).coerceAtLeast(0f)

                powerSpawnTimer -= dt
                if (powerSpawnTimer <= 0f) {
                    powerSpawnTimer = 5.5f + Random.nextFloat() * 2.5f
                    if (powerUps.size < 2) {
                        val px = 0.14f + Random.nextFloat() * 0.72f
                        val py = 0.14f + Random.nextFloat() * 0.72f
                        val kind = PowerUpType.entries[Random.nextInt(PowerUpType.entries.size)]
                        powerUps.add(PaintPowerUp(px, py, kind))
                    }
                }

                for (p in painters) {
                    if (p.speedBoostTimer > 0f) p.speedBoostTimer = (p.speedBoostTimer - dt).coerceAtLeast(0f)
                    if (p.shieldTimer > 0f) p.shieldTimer = (p.shieldTimer - dt).coerceAtLeast(0f)

                    if (p.isBot) {
                        p.botTimer -= dt
                        if (p.botTimer <= 0f || hypot(p.botTargetX - p.x, p.botTargetY - p.y) < 0.07f) {
                            p.botTimer = when (aiDifficulty) {
                                AiDifficulty.EASY -> 1.2f + Random.nextFloat() * 0.6f
                                AiDifficulty.MEDIUM -> 0.60f + Random.nextFloat() * 0.45f
                                AiDifficulty.HARD -> 0.22f + Random.nextFloat() * 0.20f
                            }
                            chooseBotTarget(p)
                        }
                        val dx = p.botTargetX - p.x
                        val dy = p.botTargetY - p.y
                        val d = hypot(dx, dy).coerceAtLeast(0.01f)
                        val speedScale = when (aiDifficulty) {
                            AiDifficulty.EASY -> 0.68f
                            AiDifficulty.MEDIUM -> 0.94f
                            AiDifficulty.HARD -> 1.12f
                        }
                        p.inputX = (dx / d) * speedScale
                        p.inputY = (dy / d) * speedScale
                    }

                    val speedMult = if (p.speedBoostTimer > 0f) 1.45f else 1.0f
                    val accel = 3.55f * speedMult
                    p.vx += p.inputX * accel * dt
                    p.vy += p.inputY * accel * dt
                    // Silky frame-rate-independent damping for ultra-responsive painting turns
                    val damp = exp(-6.0f * dt)
                    p.vx *= damp
                    p.vy *= damp
                    val maxSpd = MAX_PAINTER_SPEED * speedMult
                    val spd = hypot(p.vx, p.vy)
                    if (spd > maxSpd) {
                        val sInv = maxSpd / spd
                        p.vx *= sInv
                        p.vy *= sInv
                    }
                    p.x = (p.x + p.vx * dt).coerceIn(BRUSH_RADIUS, 1f - BRUSH_RADIUS)
                    p.y = (p.y + p.vy * dt).coerceIn(BRUSH_RADIUS, 1f - BRUSH_RADIUS)

                    // Smoothly turn painter avatar to face movement direction
                    val desiredAng = if (spd > 0.05f) atan2(p.vy, p.vx) else p.facingAngle
                    var diff = desiredAng - p.facingAngle
                    while (diff > PI) diff -= (2.0 * PI).toFloat()
                    while (diff < -PI) diff += (2.0 * PI).toFloat()
                    p.facingAngle += diff * (12f * dt).coerceAtMost(1f)

                    paintUnder(p)

                    // Power-Up pickups
                    for (i in powerUps.lastIndex downTo 0) {
                        val pu = powerUps[i]
                        if (hypot(p.x - pu.x, p.y - pu.y) <= BRUSH_RADIUS + 0.052f) {
                            powerUps.removeAt(i)
                            soundEngine.playPowerUp()
                            when (pu.type) {
                                PowerUpType.SPEED -> p.speedBoostTimer = 4.5f
                                PowerUpType.BONUS_POINTS -> paintBomb(p)
                                PowerUpType.SHIELD -> p.shieldTimer = 5.5f
                            }
                        }
                    }
                }

                // Soft rival bumper pushback
                for (i in 0 until painters.size) {
                    val a = painters[i]
                    for (j in i + 1 until painters.size) {
                        val b = painters[j]
                        val dx = b.x - a.x
                        val dy = b.y - a.y
                        val dist = hypot(dx, dy)
                        val minDist = BRUSH_RADIUS * 2.1f
                        if (dist in 0.0001f..minDist) {
                            val nx = dx / dist
                            val ny = dy / dist
                            val push = 0.65f
                            a.vx -= nx * push
                            a.vy -= ny * push
                            b.vx += nx * push
                            b.vy += ny * push
                            val now = System.currentTimeMillis()
                            if (now - lastBumpMs > 220L) {
                                lastBumpMs = now
                                soundEngine.playBump()
                            }
                        }
                    }
                }

                recountTiles()

                for (i in splashes.lastIndex downTo 0) {
                    val sp = splashes[i]
                    val nextLife = sp.life - dt * 2.6f
                    if (nextLife <= 0f) splashes.removeAt(i)
                    else splashes[i] = sp.copy(x = sp.x + sp.vx * dt, y = sp.y + sp.vy * dt, life = nextLife)
                }

                frameTick++

                if (timeLeft <= 0f) {
                    finished = true
                }
            }
        }

        if (disposed || !isActive) return@LaunchedEffect
        soundEngine.stopAll()
        val total = (PAINT_COLS * PAINT_ROWS).toFloat()
        val sorted = painters.sortedByDescending { it.paintedCount }
        val topCount = sorted.firstOrNull()?.paintedCount ?: 0
        val winners = sorted.filter { it.paintedCount == topCount }.map { it.id }
        val entries = sorted.map { p ->
            val pct = ((p.paintedCount / total) * 100f).roundToInt()
            PlayerScoreEntry(
                id = p.id,
                isBot = p.isBot,
                score = pct,
                isWinner = p.id in winners,
                survived = true,
                metricText = "$pct% 🎨"
            )
        }
        onRoundFinished(RoundResult(GameType.TERRITORY_PAINT, winners, entries))
    }

    val readTick = frameTick
    val totalTiles = (PAINT_COLS * PAINT_ROWS).toFloat()

    val safeHome: () -> Unit = {
        disposed = true
        finished = true
        soundEngine.stopAll()
        onHome()
    }
    val safeRestart: () -> Unit = {
        disposed = true
        finished = true
        soundEngine.stopAll()
        onRestart()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { screenSize = it }
            // Full-screen independent multi-touch drag zones so 1–4 players paint simultaneously
            .pointerInput(playerCount, countdown, finished) {
                if (countdown >= 0 || finished) return@pointerInput
                val activeDrags = mutableMapOf<PointerId, ActiveDrag>()
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (change.pressed && !change.previousPressed) {
                                val owner = resolveDragOwner(change.position)
                                activeDrags[change.id] = ActiveDrag(owner, change.position)
                            } else if (change.pressed) {
                                val drag = activeDrags[change.id] ?: return@forEach
                                val dx = change.position.x - drag.origin.x
                                val dy = change.position.y - drag.origin.y
                                val dist = hypot(dx, dy)
                                val p = painters.firstOrNull { it.id == drag.owner }
                                if (p != null && dist > 6f) {
                                    val strength = (dist / 68f).coerceIn(0f, 1f)
                                    p.inputX = (dx / dist) * strength
                                    p.inputY = (dy / dist) * strength
                                    // Recenter origin slightly when dragging far so turning feels instant
                                    if (dist > 95f) {
                                        activeDrags[change.id] = ActiveDrag(
                                            owner = drag.owner,
                                            origin = Offset(
                                                change.position.x - (dx / dist) * 70f,
                                                change.position.y - (dy / dist) * 70f
                                            )
                                        )
                                    }
                                }
                                change.consume()
                            } else {
                                val drag = activeDrags.remove(change.id)
                                if (drag != null) {
                                    painters.firstOrNull { it.id == drag.owner }?.let {
                                        it.inputX = 0f
                                        it.inputY = 0f
                                    }
                                }
                            }
                        }
                    }
                }
            }
    ) {
        ArcadeBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar with utility controls + countdown timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                InGameUtilityBar(
                    soundEnabled = soundEnabled,
                    tabletopMode = tabletopMode,
                    showTabletopToggle = false,
                    musicPlaying = musicPlaying,
                    onHome = safeHome,
                    onRestart = safeRestart,
                    onToggleSound = onToggleSound,
                    onToggleTabletop = onToggleTabletop,
                    onOpenMusic = onOpenMusic
                )

                val cs = MaterialTheme.colorScheme
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (timeLeft <= 6f) ArcadeDanger.copy(alpha = 0.25f) else cs.surface,
                    border = BorderStroke(1.5.dp, if (timeLeft <= 6f) ArcadeDanger else ArcadeGold)
                ) {
                    Text(
                        text = "⏱ ${timeLeft.roundToInt()}s",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (timeLeft <= 6f) ArcadeDanger else cs.onSurface,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Live stacked Territory Share % bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(50))
                    .background(ArcadeBgDeep)
                    .border(1.dp, ArcadeBorder, RoundedCornerShape(50))
            ) {
                painters.forEach { p ->
                    val frac = (p.paintedCount / totalTiles).coerceAtLeast(0.01f)
                    Box(
                        modifier = Modifier
                            .weight(frac)
                            .fillMaxHeight()
                            .background(styleFor(p.id).color.color)
                    )
                }
                val unpainted = (1f - painters.sumOf { (it.paintedCount / totalTiles).toDouble() }.toFloat()).coerceAtLeast(0.01f)
                if (unpainted > 0.02f) {
                    Box(
                        modifier = Modifier
                            .weight(unpainted)
                            .fillMaxHeight()
                            .background(Color(0xFF1A2044))
                    )
                }
            }

            // Live per-player percentage badges with custom names
            val s = LocalStrings.current
            val customNames = LocalPlayerNames.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                painters.forEach { p ->
                    val pct = ((p.paintedCount / totalTiles) * 100f).roundToInt()
                    val name = s.playerDisplayName(p.id, customNames)
                    val pStyle = styleFor(p.id)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = pStyle.color.darkColor.copy(alpha = 0.78f),
                        border = BorderStroke(1.5.dp, pStyle.color.color),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(pStyle.color.color)
                                )
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeTextPrimary.copy(alpha = 0.9f),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "$pct%",
                                style = MaterialTheme.typography.titleMedium,
                                color = ArcadeTextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Territory Paint Arena Grid
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(ArcadeBgDeep)
                    .border(2.dp, ArcadeBorder, RoundedCornerShape(22.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                    if (readTick < 0L || size.minDimension <= 2f) return@Canvas
                    val w = size.width
                    val h = size.height
                    val cellW = w / PAINT_COLS
                    val cellH = h / PAINT_ROWS
                    val gap = 1.dp.toPx()

                    for (gy in 0 until PAINT_ROWS) {
                        for (gx in 0 until PAINT_COLS) {
                            val ownerIdx = grid[gy * PAINT_COLS + gx]
                            val tx = gx * cellW + gap
                            val ty = gy * cellH + gap
                            val tw = (cellW - gap * 2).coerceAtLeast(1f)
                            val th = (cellH - gap * 2).coerceAtLeast(1f)
                            if (ownerIdx in 0..3) {
                                val st = styleFor(PlayerId.fromIndex(ownerIdx))
                                drawRoundRect(
                                    color = st.color.color.copy(alpha = 0.88f),
                                    topLeft = Offset(tx, ty),
                                    size = Size(tw, th),
                                    cornerRadius = CornerRadius(4.dp.toPx())
                                )
                                // Glossy top paint sheen highlight
                                drawRoundRect(
                                    color = st.color.glowColor.copy(alpha = 0.25f),
                                    topLeft = Offset(tx + 1f, ty + 1f),
                                    size = Size((tw - 2f).coerceAtLeast(1f), (th * 0.34f).coerceAtLeast(1f)),
                                    cornerRadius = CornerRadius(2.dp.toPx())
                                )
                            } else {
                                drawRoundRect(
                                    color = if ((gx + gy) % 2 == 0) Color(0xFF181D3A) else Color(0xFF141831),
                                    topLeft = Offset(tx, ty),
                                    size = Size(tw, th),
                                    cornerRadius = CornerRadius(3.dp.toPx())
                                )
                            }
                        }
                    }

                    // Faint zone dividers matching drag zones
                    if (playerCount >= 2) {
                        drawLine(Color(0x33FFFFFF), Offset(0f, h / 2f), Offset(w, h / 2f), 1.5.dp.toPx())
                    }
                    if (playerCount >= 3) {
                        val startY = if (playerCount == 3) h / 2f else 0f
                        drawLine(Color(0x33FFFFFF), Offset(w / 2f, startY), Offset(w / 2f, h), 1.5.dp.toPx())
                    }

                    // Steal splash particles
                    for (sp in splashes) {
                        drawCircle(
                            color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                            radius = (5.dp.toPx() * sp.life).coerceAtLeast(1f),
                            center = Offset(sp.x * w, sp.y * h)
                        )
                    }

                    // Glowing collectible Power-Up orbs
                    for (pu in powerUps) {
                        drawPowerUpOrb(
                            center = Offset(pu.x * w, pu.y * h),
                            radius = (size.minDimension * 0.044f).coerceAtLeast(11f),
                            type = pu.type,
                            timeSec = animTime
                        )
                    }

                    // Detailed Painter characters with live paint rollers & accessories
                    val brushR = (BRUSH_RADIUS * size.minDimension).coerceAtLeast(11f)
                    for (p in painters) {
                        val pc = Offset(p.x * w, p.y * h)
                        if (p.speedBoostTimer > 0f) {
                            drawSpeedAura(pc, brushR * 1.48f, animTime)
                        }
                        if (p.shieldTimer > 0f) {
                            drawShieldRing(pc, brushR * 1.56f, animTime)
                        }
                        val spdRatio = (hypot(p.vx, p.vy) / MAX_PAINTER_SPEED).coerceIn(0f, 1f)
                        drawPainterAvatar(
                            center = pc,
                            radius = brushR * 1.15f,
                            facingAngleRad = p.facingAngle,
                            speedRatio = spdRatio,
                            style = styleFor(p.id),
                            timeSec = animTime
                        )
                    }
                }
            }

            // Friendly touch hint
            Text(
                text = LocalStrings.current.paintHint,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        if (countdown >= 0) {
            CountdownOverlay(value = countdown, accentColor = GameType.TERRITORY_PAINT.accent)
        }
    }
}
