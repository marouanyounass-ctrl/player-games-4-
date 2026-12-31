package com.example.ui.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.withTransform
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
import com.example.model.RoundResult
import com.example.model.SnakeStyle
import com.example.model.buildParticipants
import com.example.model.defaultSnakeStyles
import com.example.ui.components.ArcadeBackdrop
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.GridDir
import com.example.ui.components.InGameUtilityBar
import com.example.ui.components.PowerUpType
import com.example.ui.components.SnakeFruitType
import com.example.ui.components.drawPowerUpOrb
import com.example.ui.components.drawShieldRing
import com.example.ui.components.drawSnakeFruit
import com.example.ui.components.drawSnakeHead
import com.example.ui.components.drawSnakePatternMark
import com.example.ui.components.drawSpeedAura
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeTextPrimary
import com.example.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val SNAKE_RADIUS = 0.0175f
private const val FOOD_RADIUS = 0.022f
private const val INITIAL_BODY_LEN = 0.092f
private const val SEGMENT_SPACING = 0.0055f

private class SmoothSnake(
    val id: PlayerId,
    val isBot: Boolean,
    var headX: Float,
    var headY: Float,
    var angle: Float,          // current smooth movement angle (radians)
    var targetDir: GridDir,    // desired cardinal direction
    var targetLength: Float = INITIAL_BODY_LEN,
    var alive: Boolean = true,
    var score: Int = 0,
    var survivedSec: Float = 0f,
    var botDecisionTimer: Float = 0.15f,
    var speedBoostTimer: Float = 0f,
    var shieldTimer: Float = 0f,
    val trail: ArrayDeque<Offset> = ArrayDeque()
)

private data class SmoothFood(val x: Float, val y: Float, val type: SnakeFruitType)
private data class SnakePowerUp(val x: Float, val y: Float, val type: PowerUpType)

private data class SmoothBurst(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val life: Float
)

private data class SwipeFlash(
    val start: Offset,
    val end: Offset,
    val color: Color,
    val life: Float
)

private data class ActiveSwipe(
    val owner: PlayerId,
    val start: Offset,
    var lastTriggeredDir: GridDir? = null
)

@Composable
fun SnakeBattleScreen(
    playerCount: Int,
    aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    snakeStyles: Map<PlayerId, SnakeStyle> = defaultSnakeStyles(),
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
    val defaultStyles = remember { defaultSnakeStyles() }
    fun styleFor(id: PlayerId): SnakeStyle = snakeStyles[id] ?: defaultStyles.getValue(id)

    val participants = remember(playerCount) { buildParticipants(playerCount) }
    val snakes = remember(playerCount) {
        participants.map { p ->
            val (sx, sy, dir) = when (p.id) {
                PlayerId.RED -> Triple(0.10f, 0.90f, GridDir.RIGHT)
                PlayerId.BLUE -> Triple(0.90f, 0.10f, GridDir.LEFT)
                PlayerId.GREEN -> Triple(0.10f, 0.10f, GridDir.DOWN)
                PlayerId.YELLOW -> Triple(0.90f, 0.90f, GridDir.UP)
            }
            val ang = dirToAngle(dir)
            SmoothSnake(
                id = p.id,
                isBot = p.isBot,
                headX = sx,
                headY = sy,
                angle = ang,
                targetDir = dir
            ).apply {
                // Pre-seed a smooth initial tail behind the head
                val count = (INITIAL_BODY_LEN / SEGMENT_SPACING).toInt()
                for (i in 0..count) {
                    val d = i * SEGMENT_SPACING
                    trail.addLast(
                        Offset(
                            (sx - cos(ang) * d).coerceIn(0.03f, 0.97f),
                            (sy - sin(ang) * d).coerceIn(0.03f, 0.97f)
                        )
                    )
                }
            }
        }
    }

    val foods = remember { mutableStateListOf<SmoothFood>() }
    val powerUps = remember { mutableStateListOf<SnakePowerUp>() }
    val bursts = remember { mutableStateListOf<SmoothBurst>() }
    val swipeFlashes = remember { mutableStateListOf<SwipeFlash>() }
    var screenSize by remember { mutableStateOf(IntSize.Zero) }
    var countdown by remember { mutableIntStateOf(3) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var powerToast by remember { mutableStateOf<Pair<String, Color>?>(null) }
    var powerToastTimer by remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(false) }
    var disposed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            disposed = true
            soundEngine.stopAll()
        }
    }

    fun resolveSwipeZone(pos: Offset): PlayerId {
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

    fun applyDirection(id: PlayerId, dir: GridDir) {
        val s = snakes.firstOrNull { it.id == id } ?: return
        if (!s.alive) return
        // Reject exact 180-degree reversal
        if (dir.dx == -s.targetDir.dx && dir.dy == -s.targetDir.dy) return
        if (dir != s.targetDir) {
            s.targetDir = dir
            soundEngine.playSwipe()
        }
    }

    fun spawnFood(forceBonus: Boolean = false) {
        var best = Offset(0.5f, 0.5f)
        repeat(24) {
            val fx = 0.09f + Random.nextFloat() * 0.82f
            val fy = 0.09f + Random.nextFloat() * 0.82f
            val clearOfSnakes = snakes.filter { it.alive }.all { s ->
                hypot(s.headX - fx, s.headY - fy) > 0.13f
            }
            val clearOfFoods = foods.all { hypot(it.x - fx, it.y - fy) > 0.12f }
            best = Offset(fx, fy)
            if (clearOfSnakes && clearOfFoods) return@repeat
        }
        val fruitType = if (forceBonus || Random.nextFloat() < 0.18f) {
            SnakeFruitType.PINEAPPLE
        } else {
            val regular = listOf(
                SnakeFruitType.RED_APPLE,
                SnakeFruitType.GREEN_APPLE,
                SnakeFruitType.PURPLE_GRAPES,
                SnakeFruitType.GREEN_GRAPES,
                SnakeFruitType.LEMON
            )
            regular[Random.nextInt(regular.size)]
        }
        foods.add(SmoothFood(best.x, best.y, fruitType))
    }

    fun spawnPowerUp() {
        if (powerUps.size >= 2) return
        var best = Offset(0.5f, 0.5f)
        repeat(20) {
            val px = 0.14f + Random.nextFloat() * 0.72f
            val py = 0.14f + Random.nextFloat() * 0.72f
            val clearOfSnakes = snakes.filter { it.alive }.all { s ->
                hypot(s.headX - px, s.headY - py) > 0.16f
            }
            val clearOfFoods = foods.all { hypot(it.x - px, it.y - py) > 0.10f }
            val clearOfPowerUps = powerUps.all { hypot(it.x - px, it.y - py) > 0.18f }
            best = Offset(px, py)
            if (clearOfSnakes && clearOfFoods && clearOfPowerUps) return@repeat
        }
        val kind = PowerUpType.entries[Random.nextInt(PowerUpType.entries.size)]
        powerUps.add(SnakePowerUp(best.x, best.y, kind))
    }

    fun emitBurst(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            val a = Random.nextFloat() * (PI * 2.0)
            val spd = 0.16f + Random.nextFloat() * 0.34f
            bursts.add(SmoothBurst(x, y, (cos(a) * spd).toFloat(), (sin(a) * spd).toFloat(), color, 1f))
        }
    }

    fun isSafePoint(x: Float, y: Float, self: SmoothSnake): Boolean {
        if (x < 0.04f || x > 0.96f || y < 0.04f || y > 0.96f) return false
        val hitDist = SNAKE_RADIUS * 1.95f
        for (other in snakes) {
            if (!other.alive) continue
            val skip = if (other.id == self.id) 18 else 0
            for (i in skip until other.trail.size step 3) {
                val pt = other.trail[i]
                if (hypot(pt.x - x, pt.y - y) < hitDist) return false
            }
        }
        return true
    }

    val sStringsForPower = LocalStrings.current

    fun chooseBotDirection(bot: SmoothSnake): GridDir {
        val targetPower = if (aiDifficulty != AiDifficulty.EASY) {
            powerUps.minByOrNull { hypot(it.x - bot.headX, it.y - bot.headY) }
                ?.takeIf { hypot(it.x - bot.headX, it.y - bot.headY) < 0.38f }
        } else null
        val targetFood = foods.minByOrNull { f ->
            val d = hypot(f.x - bot.headX, f.y - bot.headY)
            if (aiDifficulty == AiDifficulty.HARD && f.type.isBonus) d * 0.65f else d
        }
        val target: Offset? = if (targetPower != null) Offset(targetPower.x, targetPower.y)
        else targetFood?.let { Offset(it.x, it.y) }
        val allowed = GridDir.entries.filterNot {
            it.dx == -bot.targetDir.dx && it.dy == -bot.targetDir.dy
        }
        val lookDist = when (aiDifficulty) {
            AiDifficulty.EASY -> 0.085f
            AiDifficulty.MEDIUM -> 0.11f
            AiDifficulty.HARD -> 0.13f
        }
        val noise = when (aiDifficulty) {
            AiDifficulty.EASY -> 4.6f
            AiDifficulty.MEDIUM -> 0.9f
            AiDifficulty.HARD -> 0.18f
        }
        val scored = allowed.map { d ->
            val lx = bot.headX + d.dx * lookDist
            val ly = bot.headY + d.dy * lookDist
            val lxFar = bot.headX + d.dx * (lookDist * 1.9f)
            val lyFar = bot.headY + d.dy * (lookDist * 1.9f)
            var score = 0f
            if (!isSafePoint(lx, ly, bot)) {
                score -= if (aiDifficulty == AiDifficulty.EASY) 55f else 110f
            }
            if (aiDifficulty != AiDifficulty.EASY && !isSafePoint(lxFar, lyFar, bot)) {
                score -= if (aiDifficulty == AiDifficulty.HARD) 60f else 42f
            }
            if (target != null) {
                score -= hypot(target.x - lx, target.y - ly) * 18f
            }
            if (d == bot.targetDir) score += 1.2f
            score += Random.nextFloat() * noise
            d to score
        }
        return scored.maxByOrNull { it.second }?.first ?: bot.targetDir
    }

    LaunchedEffect(Unit) {
        foods.clear()
        // Seed a rich variety including every fruit type right from the start
        val initialFruits = listOf(
            SnakeFruitType.RED_APPLE,
            SnakeFruitType.GREEN_APPLE,
            SnakeFruitType.PURPLE_GRAPES,
            SnakeFruitType.GREEN_GRAPES,
            SnakeFruitType.LEMON,
            SnakeFruitType.PINEAPPLE,
            SnakeFruitType.RED_APPLE,
            SnakeFruitType.PINEAPPLE
        )
        for (ft in initialFruits) {
            spawnFood(forceBonus = ft == SnakeFruitType.PINEAPPLE)
            val lastIdx = foods.lastIndex
            if (lastIdx >= 0 && ft != SnakeFruitType.PINEAPPLE) {
                foods[lastIdx] = foods[lastIdx].copy(type = ft)
            }
        }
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

        var elapsed = 0f
        var lastNanos = 0L
        var powerSpawnTimer = 5.5f

        while (!finished && !disposed && isActive) {
            withFrameNanos { nanos ->
                if (disposed || finished) return@withFrameNanos
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos
                elapsed += dt
                animTime = elapsed
                if (powerToastTimer > 0f) {
                    powerToastTimer = (powerToastTimer - dt).coerceAtLeast(0f)
                    if (powerToastTimer <= 0f) powerToast = null
                }

                powerSpawnTimer -= dt
                if (powerSpawnTimer <= 0f) {
                    powerSpawnTimer = 6.5f + Random.nextFloat() * 3.5f
                    spawnPowerUp()
                }

                // Smoothly accelerating continuous speed across the large arena
                val baseSpeed = (0.22f + elapsed * 0.004f).coerceAtMost(0.35f)
                val turnRate = 15.0f // radians/sec for silky rounded corners

                // Move snakes smoothly every frame
                for (s in snakes) {
                    if (!s.alive) continue
                    s.survivedSec = elapsed
                    if (s.speedBoostTimer > 0f) s.speedBoostTimer = (s.speedBoostTimer - dt).coerceAtLeast(0f)
                    if (s.shieldTimer > 0f) s.shieldTimer = (s.shieldTimer - dt).coerceAtLeast(0f)

                    if (s.isBot) {
                        s.botDecisionTimer -= dt
                        if (s.botDecisionTimer <= 0f) {
                            s.botDecisionTimer = when (aiDifficulty) {
                                AiDifficulty.EASY -> 0.27f
                                AiDifficulty.MEDIUM -> 0.11f
                                AiDifficulty.HARD -> 0.045f
                            }
                            s.targetDir = chooseBotDirection(s)
                        }
                    }

                    // Shortest signed angle difference toward target direction
                    val desiredAngle = dirToAngle(s.targetDir)
                    val diff = normalizeAngle(desiredAngle - s.angle)
                    val maxStep = turnRate * dt
                    s.angle = if (abs(diff) <= maxStep) desiredAngle else s.angle + maxStep * (if (diff > 0) 1f else -1f)

                    val moveSpeed = if (s.speedBoostTimer > 0f) baseSpeed * 1.42f else baseSpeed
                    s.headX += cos(s.angle) * moveSpeed * dt
                    s.headY += sin(s.angle) * moveSpeed * dt

                    val newHead = Offset(s.headX, s.headY)
                    val front = s.trail.firstOrNull()
                    if (front == null || hypot(newHead.x - front.x, newHead.y - front.y) >= SEGMENT_SPACING) {
                        s.trail.addFirst(newHead)
                    }

                    // Trim tail to match target smooth arc length
                    val maxPoints = (s.targetLength / SEGMENT_SPACING).toInt().coerceAtLeast(10)
                    while (s.trail.size > maxPoints) {
                        s.trail.removeLast()
                    }
                }

                // Check food pickups
                for (s in snakes) {
                    if (!s.alive) continue
                    for (i in foods.lastIndex downTo 0) {
                        val f = foods[i]
                        if (hypot(s.headX - f.x, s.headY - f.y) <= SNAKE_RADIUS + FOOD_RADIUS + 0.012f) {
                            foods.removeAt(i)
                            s.score += f.type.points
                            s.targetLength += f.type.growthLen
                            val burstColor = if (f.type.isBonus) ArcadeGold else styleFor(s.id).color.glowColor
                            emitBurst(f.x, f.y, burstColor, if (f.type.isBonus) 14 else 10)
                            if (f.type.isBonus) soundEngine.playGoldenPickup() else soundEngine.playPickup()
                            spawnFood()
                        }
                    }

                    // Check Power-Up pickups
                    for (i in powerUps.lastIndex downTo 0) {
                        val pu = powerUps[i]
                        if (hypot(s.headX - pu.x, s.headY - pu.y) <= SNAKE_RADIUS + 0.036f) {
                            powerUps.removeAt(i)
                            emitBurst(pu.x, pu.y, pu.type.glowColor, 16)
                            soundEngine.playPowerUp()
                            when (pu.type) {
                                PowerUpType.SPEED -> {
                                    s.speedBoostTimer = 4.5f
                                    powerToast = "⚡ ${sStringsForPower.powerUpSpeed}" to pu.type.color
                                }
                                PowerUpType.BONUS_POINTS -> {
                                    s.score += 3
                                    s.targetLength += 0.038f
                                    powerToast = "★ ${sStringsForPower.powerUpBonus} +3" to pu.type.color
                                }
                                PowerUpType.SHIELD -> {
                                    s.shieldTimer = 6.0f
                                    powerToast = "🛡 ${sStringsForPower.powerUpShield}" to pu.type.color
                                }
                            }
                            powerToastTimer = 1.4f
                        }
                    }
                }

                // Smooth wall & body collision checks (Shield saves you once!)
                val deadNow = mutableSetOf<PlayerId>()
                val hitDist = SNAKE_RADIUS * 1.62f
                for (s in snakes) {
                    if (!s.alive) continue
                    val outOfWall = s.headX <= SNAKE_RADIUS || s.headX >= 1f - SNAKE_RADIUS ||
                        s.headY <= SNAKE_RADIUS || s.headY >= 1f - SNAKE_RADIUS
                    if (outOfWall) {
                        if (s.shieldTimer > 0f) {
                            // Shield bounces snake cleanly back toward center!
                            s.shieldTimer = 0f
                            s.headX = s.headX.coerceIn(SNAKE_RADIUS * 1.8f, 1f - SNAKE_RADIUS * 1.8f)
                            s.headY = s.headY.coerceIn(SNAKE_RADIUS * 1.8f, 1f - SNAKE_RADIUS * 1.8f)
                            s.targetDir = s.targetDir.invert()
                            s.angle = dirToAngle(s.targetDir)
                            emitBurst(s.headX, s.headY, PowerUpType.SHIELD.glowColor, 14)
                            soundEngine.playShieldBlock()
                            continue
                        }
                        deadNow.add(s.id)
                        continue
                    }

                    for (other in snakes) {
                        if (!other.alive) continue
                        // Skip own recent neck segments so turning never self-collides
                        val skip = if (other.id == s.id) 20 else 0
                        var collided = false
                        for (i in skip until other.trail.size step 2) {
                            val pt = other.trail[i]
                            if (hypot(s.headX - pt.x, s.headY - pt.y) < hitDist) {
                                collided = true
                                break
                            }
                        }
                        if (collided) {
                            if (s.shieldTimer > 0f) {
                                s.shieldTimer = 0f
                                emitBurst(s.headX, s.headY, PowerUpType.SHIELD.glowColor, 14)
                                soundEngine.playShieldBlock()
                                break
                            }
                            deadNow.add(s.id)
                            break
                        }
                    }
                }

                for (s in snakes) {
                    if (s.id in deadNow) {
                        s.alive = false
                        emitBurst(s.headX, s.headY, styleFor(s.id).color.color, 18)
                        soundEngine.playCrash()
                    }
                }

                // Update particles
                for (i in bursts.lastIndex downTo 0) {
                    val p = bursts[i]
                    val nextLife = p.life - dt * 2.1f
                    if (nextLife <= 0f) bursts.removeAt(i)
                    else bursts[i] = p.copy(x = p.x + p.vx * dt, y = p.y + p.vy * dt, life = nextLife)
                }

                // Update swipe gesture trail flashes
                for (i in swipeFlashes.lastIndex downTo 0) {
                    val sf = swipeFlashes[i]
                    val nextLife = sf.life - dt * 3.4f
                    if (nextLife <= 0f) swipeFlashes.removeAt(i)
                    else swipeFlashes[i] = sf.copy(life = nextLife)
                }

                frameTick++

                if (snakes.count { it.alive } <= 1) {
                    finished = true
                }
            }
        }

        if (disposed || !isActive) return@LaunchedEffect
        soundEngine.stopAll()
        delay(360)
        if (disposed || !isActive) return@LaunchedEffect

        val sorted = snakes.sortedWith(
            compareByDescending<SmoothSnake> { it.alive }
                .thenByDescending { it.survivedSec }
                .thenByDescending { it.score }
        )
        val aliveCount = snakes.count { it.alive }
        val winners = if (aliveCount == 1) {
            listOf(sorted.first().id)
        } else {
            val top = sorted.first()
            sorted.filter { it.survivedSec == top.survivedSec && it.score == top.score }.map { it.id }
        }
        val entries = sorted.map {
            PlayerScoreEntry(
                id = it.id,
                isBot = it.isBot,
                score = it.score,
                isWinner = it.id in winners,
                survived = it.alive,
                metricText = "${it.score} ★"
            )
        }
        onRoundFinished(RoundResult(GameType.SNAKE, winners, entries))
    }

    val readTick = frameTick
    val minSwipePx = 28f
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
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
            // Full-screen multi-touch swipe gesture capture divided by player zones
            .pointerInput(playerCount, countdown, finished) {
                if (countdown >= 0 || finished) return@pointerInput
                val activePointers = mutableMapOf<PointerId, ActiveSwipe>()
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (change.pressed && !change.previousPressed) {
                                val owner = resolveSwipeZone(change.position)
                                activePointers[change.id] = ActiveSwipe(owner, change.position)
                            } else if (change.pressed) {
                                val swipe = activePointers[change.id] ?: return@forEach
                                val dx = change.position.x - swipe.start.x
                                val dy = change.position.y - swipe.start.y
                                if (hypot(dx, dy) >= minSwipePx) {
                                    val dir = if (abs(dx) > abs(dy)) {
                                        if (dx > 0f) GridDir.RIGHT else GridDir.LEFT
                                    } else {
                                        if (dy > 0f) GridDir.DOWN else GridDir.UP
                                    }
                                    if (dir != swipe.lastTriggeredDir) {
                                        swipe.lastTriggeredDir = dir
                                        applyDirection(swipe.owner, dir)
                                        swipeFlashes.add(
                                            SwipeFlash(
                                                start = swipe.start,
                                                end = change.position,
                                                color = styleFor(swipe.owner).color.color,
                                                life = 1f
                                            )
                                        )
                                        // Allow chained swipes without lifting the finger
                                        activePointers[change.id] = ActiveSwipe(
                                            owner = swipe.owner,
                                            start = change.position,
                                            lastTriggeredDir = dir
                                        )
                                    }
                                }
                                change.consume()
                            } else {
                                activePointers.remove(change.id)
                            }
                        }
                    }
                }
            }
    ) {
        ArcadeBackdrop()

        // Subtle player swipe zone color overlays (NO buttons!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (readTick < 0L || size.minDimension <= 2f) return@Canvas
            val w = size.width
            val h = size.height
            val dividerColor = if (isDark) Color(0x33FFFFFF) else Color(0x33141936)
            when (playerCount) {
                2 -> {
                    drawLine(dividerColor, Offset(0f, h / 2f), Offset(w, h / 2f), 2.dp.toPx())
                    drawRect(styleFor(PlayerId.BLUE).color.color.copy(alpha = 0.055f), Offset.Zero, Size(w, h / 2f))
                    drawRect(styleFor(PlayerId.RED).color.color.copy(alpha = 0.055f), Offset(0f, h / 2f), Size(w, h / 2f))
                }
                3 -> {
                    drawLine(dividerColor, Offset(0f, h / 2f), Offset(w, h / 2f), 2.dp.toPx())
                    drawLine(dividerColor, Offset(w / 2f, h / 2f), Offset(w / 2f, h), 2.dp.toPx())
                    drawRect(styleFor(PlayerId.GREEN).color.color.copy(alpha = 0.055f), Offset.Zero, Size(w, h / 2f))
                    drawRect(styleFor(PlayerId.RED).color.color.copy(alpha = 0.055f), Offset(0f, h / 2f), Size(w / 2f, h / 2f))
                    drawRect(styleFor(PlayerId.BLUE).color.color.copy(alpha = 0.055f), Offset(w / 2f, h / 2f), Size(w / 2f, h / 2f))
                }
                4 -> {
                    drawLine(dividerColor, Offset(0f, h / 2f), Offset(w, h / 2f), 2.dp.toPx())
                    drawLine(dividerColor, Offset(w / 2f, 0f), Offset(w / 2f, h), 2.dp.toPx())
                    drawRect(styleFor(PlayerId.GREEN).color.color.copy(alpha = 0.055f), Offset.Zero, Size(w / 2f, h / 2f))
                    drawRect(styleFor(PlayerId.YELLOW).color.color.copy(alpha = 0.055f), Offset(w / 2f, 0f), Size(w / 2f, h / 2f))
                    drawRect(styleFor(PlayerId.RED).color.color.copy(alpha = 0.055f), Offset(0f, h / 2f), Size(w / 2f, h / 2f))
                    drawRect(styleFor(PlayerId.BLUE).color.color.copy(alpha = 0.055f), Offset(w / 2f, h / 2f), Size(w / 2f, h / 2f))
                }
                else -> Unit
            }

            // Glowing swipe trail feedback lines
            for (sf in swipeFlashes) {
                drawLine(
                    color = sf.color.copy(alpha = sf.life.coerceIn(0f, 1f) * 0.85f),
                    start = sf.start,
                    end = sf.end,
                    strokeWidth = 6.dp.toPx() * sf.life.coerceIn(0.2f, 1f),
                    cap = StrokeCap.Round
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top utility bar with prominent Home button on its own uncrowded row
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = when (playerCount) {
                        4 -> Arrangement.SpaceBetween
                        else -> Arrangement.Center
                    },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (playerCount) {
                        3 -> {
                            val g = snakes.firstOrNull { it.id == PlayerId.GREEN }
                            if (g != null) SwipeZoneChip(g.id, styleFor(g.id), g.score, g.alive)
                        }
                        4 -> {
                            val g = snakes.firstOrNull { it.id == PlayerId.GREEN }
                            val y = snakes.firstOrNull { it.id == PlayerId.YELLOW }
                            if (g != null) SwipeZoneChip(g.id, styleFor(g.id), g.score, g.alive)
                            if (y != null) SwipeZoneChip(y.id, styleFor(y.id), y.score, y.alive)
                        }
                        2 -> {
                            val b = snakes.firstOrNull { it.id == PlayerId.BLUE }
                            if (b != null) SwipeZoneChip(b.id, styleFor(b.id), b.score, b.alive)
                        }
                        else -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                snakes.filter { it.isBot }.forEach { bot ->
                                    SwipeZoneChip(bot.id, styleFor(bot.id), bot.score, bot.alive)
                                }
                            }
                        }
                    }
                }
            }

            // Spacious extended Snake Arena maximizing screen real estate
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(ArcadeBgDeep.copy(alpha = 0.94f))
                        .border(2.dp, ArcadeBorder, RoundedCornerShape(22.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                        if (readTick < 0L || size.minDimension <= 2f) return@Canvas
                        val w = size.width
                        val h = size.height
                        val s = size.minDimension

                        // Subtle spacious 16x16 ambient grid
                        val stepX = w / 16f
                        val stepY = h / 16f
                        for (k in 1 until 16) {
                            drawLine(Color(0x0BFFFFFF), Offset(k * stepX, 0f), Offset(k * stepX, h), 1f)
                            drawLine(Color(0x0BFFFFFF), Offset(0f, k * stepY), Offset(w, k * stepY), 1f)
                        }

                        // Rich detailed fruit sprites
                        for (f in foods) {
                            drawSnakeFruit(
                                type = f.type,
                                center = Offset(f.x * w, f.y * h),
                                radius = (FOOD_RADIUS * s).coerceAtLeast(6f),
                                timeSec = animTime
                            )
                        }

                        // Glowing collectible Power-Up orbs
                        for (pu in powerUps) {
                            drawPowerUpOrb(
                                center = Offset(pu.x * w, pu.y * h),
                                radius = (s * 0.036f).coerceAtLeast(11f),
                                type = pu.type,
                                timeSec = animTime
                            )
                        }

                        // Tapered patterned snakes with expressive heads
                        for (sn in snakes) {
                            if (!sn.alive || sn.trail.isEmpty()) continue
                            val style = styleFor(sn.id)
                            val maxIdx = sn.trail.lastIndex.coerceAtLeast(1)
                            val baseRadius = (SNAKE_RADIUS * s).coerceAtLeast(5f)

                            // Pass 1: subtle glow + crisp dark skin outline tail-to-head
                            for (i in sn.trail.lastIndex downTo 0) {
                                val pt = sn.trail[i]
                                val t = 1f - (i.toFloat() / maxIdx) // 0 at tail tip, 1 at head
                                val taper = 0.36f + 0.64f * t
                                val segR = (baseRadius * taper).coerceAtLeast(2.5f)
                                val c = Offset(pt.x * w, pt.y * h)
                                drawCircle(
                                    color = style.color.color.copy(alpha = 0.14f),
                                    radius = segR * 1.38f,
                                    center = c
                                )
                                drawCircle(
                                    color = style.color.darkColor,
                                    radius = segR * 1.12f,
                                    center = c
                                )
                            }

                            // Pass 2: smooth main body fill + alternating dorsal scale/spot pattern
                            for (i in sn.trail.lastIndex downTo 0) {
                                val pt = sn.trail[i]
                                val t = 1f - (i.toFloat() / maxIdx)
                                val taper = 0.36f + 0.64f * t
                                val segR = (baseRadius * taper).coerceAtLeast(2.5f)
                                val c = Offset(pt.x * w, pt.y * h)
                                drawCircle(
                                    color = style.color.color,
                                    radius = segR,
                                    center = c
                                )
                                // Subtle belly/dorsal sheen highlight on alternating mid segments
                                if (i in 2 until sn.trail.lastIndex && i % 4 == 0) {
                                    val ahead = sn.trail[(i - 1).coerceAtLeast(0)]
                                    val segAngleDeg = (atan2(
                                        (ahead.y - pt.y) * h,
                                        (ahead.x - pt.x) * w
                                    ) * 180.0 / PI).toFloat()
                                    withTransform({
                                        translate(c.x, c.y)
                                        rotate(degrees = segAngleDeg, pivot = Offset.Zero)
                                    }) {
                                        drawSnakePatternMark(segR, style)
                                    }
                                }
                            }

                            // Find nearest fruit for eye tracking & excited tongue flicking
                            var nearestDist = Float.MAX_VALUE
                            var nearestFruitPx: Offset? = null
                            for (f in foods) {
                                val d = hypot(f.x - sn.headX, f.y - sn.headY)
                                if (d < nearestDist) {
                                    nearestDist = d
                                    nearestFruitPx = Offset(f.x * w, f.y * h)
                                }
                            }

                            val tongueExtend = if (nearestDist < 0.20f) {
                                val wave = sin(animTime * 15f + sn.id.index * 2.1f)
                                ((wave + 0.2f) / 1.2f).coerceIn(0f, 1f)
                            } else {
                                val idleWave = sin(animTime * 3.8f + sn.id.index * 1.7f)
                                if (idleWave > 0.72f) ((idleWave - 0.72f) / 0.28f).coerceIn(0f, 1f) else 0f
                            }

                            drawSnakeHead(
                                center = Offset(sn.headX * w, sn.headY * h),
                                headRadius = (baseRadius * 1.32f).coerceAtLeast(6f),
                                angleRad = sn.angle,
                                style = style,
                                lookTarget = nearestFruitPx,
                                tongueExtend = tongueExtend
                            )

                            // Active Power-Up aura rings around snake head
                            val hc = Offset(sn.headX * w, sn.headY * h)
                            if (sn.speedBoostTimer > 0f) {
                                drawSpeedAura(hc, (baseRadius * 1.9f).coerceAtLeast(12f), animTime)
                            }
                            if (sn.shieldTimer > 0f) {
                                drawShieldRing(hc, (baseRadius * 2.15f).coerceAtLeast(14f), animTime)
                            }
                        }

                        // Burst particles
                        for (p in bursts) {
                            drawCircle(
                                color = p.color.copy(alpha = p.life.coerceIn(0f, 1f)),
                                radius = (5.dp.toPx() * p.life).coerceAtLeast(1f),
                                center = Offset(p.x * w, p.y * h)
                            )
                        }
                    }

                    powerToast?.let { (label, color) ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ArcadeBgDeep.copy(alpha = 0.88f),
                            border = androidx.compose.foundation.BorderStroke(2.dp, color),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleMedium,
                                color = color,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Text(
                    text = s.snakeHint,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Bottom player chips (status only, NO D-Pad buttons)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = when (playerCount) {
                    1, 2 -> Arrangement.Center
                    else -> Arrangement.SpaceBetween
                }
            ) {
                val r = snakes.firstOrNull { it.id == PlayerId.RED }
                val b = snakes.firstOrNull { it.id == PlayerId.BLUE }
                if (r != null) SwipeZoneChip(r.id, styleFor(r.id), r.score, r.alive)
                if (playerCount >= 3 && b != null) SwipeZoneChip(b.id, styleFor(b.id), b.score, b.alive)
            }
        }

        if (countdown >= 0) {
            CountdownOverlay(value = countdown, accentColor = GameType.SNAKE.accent)
        }
    }
}

@Composable
private fun SwipeZoneChip(id: PlayerId, style: SnakeStyle, score: Int, alive: Boolean) {
    val s = LocalStrings.current
    val customNames = LocalPlayerNames.current
    val label = s.playerDisplayName(id, customNames)
    Surface(
        shape = RoundedCornerShape(50),
        color = if (alive) style.color.darkColor.copy(alpha = 0.85f) else ArcadeSurface.copy(alpha = 0.45f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, style.color.color.copy(alpha = if (alive) 0.9f else 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(style.color.color.copy(alpha = if (alive) 1f else 0.35f))
            )
            Text(
                text = if (alive) "$label · $score" else "$label · ✕",
                style = MaterialTheme.typography.labelMedium,
                color = ArcadeTextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

private fun dirToAngle(dir: GridDir): Float = when (dir) {
    GridDir.RIGHT -> 0f
    GridDir.DOWN -> (PI / 2.0).toFloat()
    GridDir.LEFT -> PI.toFloat()
    GridDir.UP -> (-PI / 2.0).toFloat()
}

private fun normalizeAngle(a: Float): Float {
    var x = a
    while (x > PI) x -= (2.0 * PI).toFloat()
    while (x < -PI) x += (2.0 * PI).toFloat()
    return x
}
