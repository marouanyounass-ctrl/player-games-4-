package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.model.AiDifficulty
import com.example.model.GameType
import com.example.model.HockeyStyle
import com.example.model.LocalPlayerNames
import com.example.model.LocalStrings
import com.example.model.ParticipantConfig
import com.example.model.PlayerId
import com.example.model.PlayerScoreEntry
import com.example.model.RoundResult
import com.example.model.defaultHockeyStyles
import com.example.ui.components.ArcadeBackdrop
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.InGameUtilityBar
import com.example.ui.components.drawHockeyPlayer
import com.example.ui.components.drawHockeyPuck
import com.example.ui.components.drawHockeyRink
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.ArcadeDanger
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeTextPrimary
import com.example.ui.theme.HockeyAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val HOCKEY_TARGET_GOALS = 5
private const val HOCKEY_DURATION_SEC = 60f
private const val PUCK_RADIUS = 0.038f
private const val PADDLE_RADIUS = 0.068f
private const val GOAL_HALF_SPAN = 0.19f
// Slightly slower, more controllable puck speed
private const val MAX_PUCK_SPEED = 1.12f
private const val START_PUCK_SPEED = 0.30f
private const val PADDLE_MOVE_SPEED = 1.12f

private enum class RinkSide { BOTTOM, TOP, LEFT, RIGHT }

private class HockeyPaddle(
    val id: PlayerId,
    val isBot: Boolean,
    val side: RinkSide,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var inputX: Float = 0f,
    var inputY: Float = 0f,
    var score: Int = 0
)

private data class HockeySpark(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val life: Float
)

@Composable
fun TableHockeyScreen(
    playerCount: Int,
    aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    hockeyStyles: Map<PlayerId, HockeyStyle> = defaultHockeyStyles(),
    tabletopMode: Boolean,
    soundEnabled: Boolean,
    soundEngine: SoundEngine,
    onHome: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleTabletop: () -> Unit,
    onRoundFinished: (RoundResult) -> Unit
) {
    val s = LocalStrings.current
    val customNames = LocalPlayerNames.current
    val cs = MaterialTheme.colorScheme
    val fallbackStyles = remember { defaultHockeyStyles() }
    fun styleFor(id: PlayerId): HockeyStyle =
        hockeyStyles[id] ?: fallbackStyles[id] ?: fallbackStyles.values.first()

    // In 1P mode, allow playing vs 1, 2, or 3 AI opponents across 2, 3, or 4-sided rinks!
    var aiOpponentCount by remember(playerCount) { mutableIntStateOf(1) }

    val roster = remember(playerCount, aiOpponentCount) {
        when (playerCount) {
            1 -> when (aiOpponentCount) {
                2 -> listOf(
                    ParticipantConfig(PlayerId.RED, isBot = false),
                    ParticipantConfig(PlayerId.GREEN, isBot = true),
                    ParticipantConfig(PlayerId.BLUE, isBot = true)
                )
                3 -> listOf(
                    ParticipantConfig(PlayerId.RED, isBot = false),
                    ParticipantConfig(PlayerId.BLUE, isBot = true),
                    ParticipantConfig(PlayerId.GREEN, isBot = true),
                    ParticipantConfig(PlayerId.YELLOW, isBot = true)
                )
                else -> listOf(
                    ParticipantConfig(PlayerId.RED, isBot = false),
                    ParticipantConfig(PlayerId.BLUE, isBot = true)
                )
            }
            2 -> listOf(
                ParticipantConfig(PlayerId.RED, isBot = false),
                ParticipantConfig(PlayerId.BLUE, isBot = false)
            )
            3 -> listOf(
                ParticipantConfig(PlayerId.RED, isBot = false),
                ParticipantConfig(PlayerId.GREEN, isBot = false),
                ParticipantConfig(PlayerId.BLUE, isBot = false)
            )
            else -> listOf(
                ParticipantConfig(PlayerId.RED, isBot = false),
                ParticipantConfig(PlayerId.BLUE, isBot = false),
                ParticipantConfig(PlayerId.GREEN, isBot = false),
                ParticipantConfig(PlayerId.YELLOW, isBot = false)
            )
        }
    }

    fun initialPaddlePos(side: RinkSide): Offset = when (side) {
        RinkSide.BOTTOM -> Offset(0.5f, 0.84f)
        RinkSide.TOP -> Offset(0.5f, 0.16f)
        RinkSide.LEFT -> Offset(0.16f, 0.5f)
        RinkSide.RIGHT -> Offset(0.84f, 0.5f)
    }

    val paddles = remember(playerCount, aiOpponentCount) {
        roster.mapIndexed { idx, p ->
            val side = when (roster.size) {
                2 -> if (idx == 0) RinkSide.BOTTOM else RinkSide.TOP
                3 -> when (idx) {
                    0 -> RinkSide.BOTTOM
                    1 -> RinkSide.LEFT
                    else -> RinkSide.RIGHT
                }
                else -> when (p.id) {
                    PlayerId.RED -> RinkSide.BOTTOM
                    PlayerId.BLUE -> RinkSide.TOP
                    PlayerId.GREEN -> RinkSide.LEFT
                    PlayerId.YELLOW -> RinkSide.RIGHT
                }
            }
            val start = initialPaddlePos(side)
            HockeyPaddle(
                id = p.id,
                isBot = p.isBot,
                side = side,
                x = start.x,
                y = start.y
            )
        }
    }

    val sparks = remember { mutableStateListOf<HockeySpark>() }
    val puckTrail = remember { ArrayDeque<Offset>() }

    var puckX by remember { mutableFloatStateOf(0.5f) }
    var puckY by remember { mutableFloatStateOf(0.5f) }
    var puckVx by remember { mutableFloatStateOf(0f) }
    var puckVy by remember { mutableFloatStateOf(0f) }
    var lastHitter by remember { mutableStateOf<PlayerId?>(null) }

    var countdown by remember { mutableIntStateOf(3) }
    var timeLeft by remember { mutableFloatStateOf(HOCKEY_DURATION_SEC) }
    var goalBannerColor by remember { mutableStateOf<Color?>(null) }
    var goalPause by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var finished by remember { mutableStateOf(false) }
    var disposed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            disposed = true
            finished = true
            sparks.clear()
            puckTrail.clear()
            soundEngine.stopAll()
        }
    }

    fun emitSparks(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            val a = Random.nextFloat() * PI * 2.0
            val sp = 0.22f + Random.nextFloat() * 0.45f
            sparks.add(
                HockeySpark(x, y, (cos(a) * sp).toFloat(), (sin(a) * sp).toFloat(), color, 1f)
            )
        }
    }

    fun resetPuck(towardSide: RinkSide? = null) {
        puckX = 0.5f
        puckY = 0.5f
        val angle = when (towardSide) {
            RinkSide.TOP -> (-PI / 2.0 + (Random.nextFloat() - 0.5) * 0.7)
            RinkSide.BOTTOM -> (PI / 2.0 + (Random.nextFloat() - 0.5) * 0.7)
            else -> Random.nextFloat() * PI * 2.0
        }
        puckVx = (cos(angle) * START_PUCK_SPEED).toFloat()
        puckVy = (sin(angle) * START_PUCK_SPEED).toFloat()
        puckTrail.clear()
        lastHitter = null
        paddles.forEach { p ->
            val st = initialPaddlePos(p.side)
            p.x = st.x
            p.y = st.y
            p.vx = 0f
            p.vy = 0f
        }
    }

    fun clampPaddleToZone(p: HockeyPaddle, nx: Float, ny: Float): Offset {
        val pad = PADDLE_RADIUS
        return when (p.side) {
            RinkSide.BOTTOM -> Offset(
                nx.coerceIn(pad, 1f - pad),
                ny.coerceIn(if (paddles.size == 2) 0.54f else 0.62f, 1f - pad)
            )
            RinkSide.TOP -> Offset(
                nx.coerceIn(pad, 1f - pad),
                ny.coerceIn(pad, if (paddles.size == 2) 0.46f else 0.38f)
            )
            RinkSide.LEFT -> Offset(
                nx.coerceIn(pad, 0.38f),
                ny.coerceIn(pad, 1f - pad)
            )
            RinkSide.RIGHT -> Offset(
                nx.coerceIn(0.62f, 1f - pad),
                ny.coerceIn(pad, 1f - pad)
            )
        }
    }

    LaunchedEffect(playerCount, aiOpponentCount) {
        timeLeft = HOCKEY_DURATION_SEC
        finished = false
        goalPause = 0f
        goalBannerColor = null
        sparks.clear()
        paddles.forEach { p -> p.score = 0; p.inputX = 0f; p.inputY = 0f }
        resetPuck(null)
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
        delay(260)
        countdown = -1

        var lastNanos = 0L
        var botRefreshTimer = 0f
        var botAimOffset = 0f

        while (!finished && !disposed && isActive) {
            withFrameNanos { nanos ->
                if (finished || disposed) return@withFrameNanos
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos

                if (goalPause > 0f) {
                    goalPause = (goalPause - dt).coerceAtLeast(0f)
                    if (goalPause <= 0f) {
                        goalBannerColor = null
                        resetPuck(null)
                    }
                    for (i in sparks.lastIndex downTo 0) {
                        val sp = sparks[i]
                        val next = sp.life - dt * 1.8f
                        if (next <= 0f) sparks.removeAt(i)
                        else sparks[i] = sp.copy(x = sp.x + sp.vx * dt, y = sp.y + sp.vy * dt, life = next)
                    }
                    frameTick++
                    return@withFrameNanos
                }

                timeLeft = (timeLeft - dt).coerceAtLeast(0f)

                // AI bot update (genuine difficulty impact on speed, prediction & error!)
                botRefreshTimer -= dt
                val refreshRate = when (aiDifficulty) {
                    AiDifficulty.EASY -> 0.30f
                    AiDifficulty.MEDIUM -> 0.14f
                    AiDifficulty.HARD -> 0.05f
                }
                if (botRefreshTimer <= 0f) {
                    botRefreshTimer = refreshRate
                    val errMag = when (aiDifficulty) {
                        AiDifficulty.EASY -> 0.11f
                        AiDifficulty.MEDIUM -> 0.04f
                        AiDifficulty.HARD -> 0.01f
                    }
                    botAimOffset = (Random.nextFloat() - 0.5f) * 2f * errMag
                }

                for (p in paddles) {
                    if (p.isBot) {
                        val trackSpeed = when (aiDifficulty) {
                            AiDifficulty.EASY -> 0.48f
                            AiDifficulty.MEDIUM -> 0.86f
                            AiDifficulty.HARD -> 1.28f
                        }
                        val predict = when (aiDifficulty) {
                            AiDifficulty.EASY -> 0.0f
                            AiDifficulty.MEDIUM -> 0.08f
                            AiDifficulty.HARD -> 0.18f
                        }
                        val sideJitter = botAimOffset * (if (p.id.index % 2 == 0) 1f else -1f)
                        val (desX, desY) = when (p.side) {
                            RinkSide.TOP -> {
                                val tx = (puckX + puckVx * predict + sideJitter).coerceIn(PADDLE_RADIUS, 1f - PADDLE_RADIUS)
                                val ty = if (puckY < 0.50f) {
                                    if (aiDifficulty == AiDifficulty.HARD && puckY > 0.18f) (puckY - 0.02f) else (puckY - 0.04f)
                                } else {
                                    if (aiDifficulty == AiDifficulty.HARD) 0.14f else 0.18f
                                }
                                tx to ty
                            }
                            RinkSide.BOTTOM -> {
                                val tx = (puckX + puckVx * predict + sideJitter).coerceIn(PADDLE_RADIUS, 1f - PADDLE_RADIUS)
                                val ty = if (puckY > 0.50f) {
                                    if (aiDifficulty == AiDifficulty.HARD && puckY < 0.82f) (puckY + 0.02f) else (puckY + 0.04f)
                                } else {
                                    if (aiDifficulty == AiDifficulty.HARD) 0.86f else 0.82f
                                }
                                tx to ty
                            }
                            RinkSide.LEFT -> {
                                val ty = (puckY + puckVy * predict + sideJitter).coerceIn(PADDLE_RADIUS, 1f - PADDLE_RADIUS)
                                val tx = if (puckX < 0.45f) {
                                    if (aiDifficulty == AiDifficulty.HARD && puckX > 0.16f) (puckX - 0.02f) else (puckX - 0.04f)
                                } else {
                                    if (aiDifficulty == AiDifficulty.HARD) 0.13f else 0.17f
                                }
                                tx to ty
                            }
                            RinkSide.RIGHT -> {
                                val ty = (puckY + puckVy * predict + sideJitter).coerceIn(PADDLE_RADIUS, 1f - PADDLE_RADIUS)
                                val tx = if (puckX > 0.55f) {
                                    if (aiDifficulty == AiDifficulty.HARD && puckX < 0.84f) (puckX + 0.02f) else (puckX + 0.04f)
                                } else {
                                    if (aiDifficulty == AiDifficulty.HARD) 0.87f else 0.83f
                                }
                                tx to ty
                            }
                        }
                        val clamped = clampPaddleToZone(p, desX, desY)
                        val dx = clamped.x - p.x
                        val dy = clamped.y - p.y
                        val dist = hypot(dx, dy)
                        if (dist > 0.002f) {
                            val step = (trackSpeed * dt).coerceAtMost(dist)
                            p.vx = (dx / dist) * (step / dt)
                            p.vy = (dy / dist) * (step / dt)
                            p.x += (dx / dist) * step
                            p.y += (dy / dist) * step
                        } else {
                            p.vx = 0f
                            p.vy = 0f
                        }
                    } else {
                        // Crisp fixed glass-joystick control for human paddles
                        val targetVx = p.inputX * PADDLE_MOVE_SPEED
                        val targetVy = p.inputY * PADDLE_MOVE_SPEED
                        val prevX = p.x
                        val prevY = p.y
                        val clamped = clampPaddleToZone(p, p.x + targetVx * dt, p.y + targetVy * dt)
                        p.x = clamped.x
                        p.y = clamped.y
                        p.vx = ((p.x - prevX) / dt).coerceIn(-1.65f, 1.65f)
                        p.vy = ((p.y - prevY) / dt).coerceIn(-1.65f, 1.65f)
                    }
                }

                // Sub-stepped puck physics (no power-ups, smoother controlled speed)
                val subSteps = 3
                val subDt = dt / subSteps
                var scoredGoalOn: RinkSide? = null

                for (step in 0 until subSteps) {
                    puckX += puckVx * subDt
                    puckY += puckVy * subDt

                    // Slightly higher ice drag so puck feels smooth and readable
                    val drag = (1f - 0.24f * subDt).coerceIn(0.94f, 1f)
                    puckVx *= drag
                    puckVy *= drag

                    val spd = hypot(puckVx, puckVy)
                    if (spd > MAX_PUCK_SPEED) {
                        val inv = MAX_PUCK_SPEED / spd
                        puckVx *= inv
                        puckVy *= inv
                    }

                    // Paddle collisions
                    val minDist = PADDLE_RADIUS + PUCK_RADIUS
                    for (p in paddles) {
                        val dx = puckX - p.x
                        val dy = puckY - p.y
                        val dist = hypot(dx, dy)
                        if (dist in 0.0001f..minDist) {
                            val nx = dx / dist
                            val ny = dy / dist
                            val overlap = minDist - dist
                            puckX += nx * overlap
                            puckY += ny * overlap

                            val relVx = puckVx - p.vx
                            val relVy = puckVy - p.vy
                            val vn = relVx * nx + relVy * ny
                            if (vn < 0f) {
                                val bounce = -1.52f * vn
                                puckVx += nx * bounce + p.vx * 0.32f
                                puckVy += ny * bounce + p.vy * 0.32f
                            } else {
                                puckVx += p.vx * 0.34f + nx * 0.24f
                                puckVy += p.vy * 0.34f + ny * 0.24f
                            }
                            lastHitter = p.id
                            emitSparks(puckX - nx * PUCK_RADIUS, puckY - ny * PUCK_RADIUS, styleFor(p.id).color.glowColor, 7)
                            soundEngine.playPuckHit()
                        }
                    }

                    // Wall & Goal checks
                    val inHorizontalGoal = abs(puckX - 0.5f) < GOAL_HALF_SPAN
                    val inVerticalGoal = abs(puckY - 0.5f) < GOAL_HALF_SPAN
                    val topOwner = paddles.firstOrNull { it.side == RinkSide.TOP }
                    val botOwner = paddles.firstOrNull { it.side == RinkSide.BOTTOM }
                    val leftOwner = paddles.firstOrNull { it.side == RinkSide.LEFT }
                    val rightOwner = paddles.firstOrNull { it.side == RinkSide.RIGHT }

                    if (puckY < PUCK_RADIUS) {
                        if (topOwner != null && inHorizontalGoal) {
                            scoredGoalOn = RinkSide.TOP
                            break
                        } else {
                            puckY = PUCK_RADIUS
                            puckVy = abs(puckVy) * 0.90f
                            emitSparks(puckX, puckY, HockeyAccent, 5)
                            soundEngine.playPuckHit()
                        }
                    } else if (puckY > 1f - PUCK_RADIUS) {
                        if (botOwner != null && inHorizontalGoal) {
                            scoredGoalOn = RinkSide.BOTTOM
                            break
                        } else {
                            puckY = 1f - PUCK_RADIUS
                            puckVy = -abs(puckVy) * 0.90f
                            emitSparks(puckX, puckY, HockeyAccent, 5)
                            soundEngine.playPuckHit()
                        }
                    }

                    if (puckX < PUCK_RADIUS) {
                        if (leftOwner != null && inVerticalGoal) {
                            scoredGoalOn = RinkSide.LEFT
                            break
                        } else {
                            puckX = PUCK_RADIUS
                            puckVx = abs(puckVx) * 0.90f
                            emitSparks(puckX, puckY, HockeyAccent, 5)
                            soundEngine.playPuckHit()
                        }
                    } else if (puckX > 1f - PUCK_RADIUS) {
                        if (rightOwner != null && inVerticalGoal) {
                            scoredGoalOn = RinkSide.RIGHT
                            break
                        } else {
                            puckX = 1f - PUCK_RADIUS
                            puckVx = -abs(puckVx) * 0.90f
                            emitSparks(puckX, puckY, HockeyAccent, 5)
                            soundEngine.playPuckHit()
                        }
                    }
                }

                // Trail update
                puckTrail.addFirst(Offset(puckX, puckY))
                while (puckTrail.size > 10) puckTrail.removeLast()

                // Handle scored goal
                if (scoredGoalOn != null) {
                    val conceded = paddles.firstOrNull { it.side == scoredGoalOn }
                    val scorer = if (paddles.size == 2) {
                        paddles.firstOrNull { it.side != scoredGoalOn }
                    } else {
                        paddles.firstOrNull { it.id == lastHitter && it.side != scoredGoalOn }
                    }
                    if (scorer != null) {
                        scorer.score++
                        goalBannerColor = styleFor(scorer.id).color.color
                    } else if (conceded != null) {
                        paddles.filter { it.id != conceded.id }.forEach { it.score++ }
                        goalBannerColor = ArcadeGold
                    }
                    emitSparks(puckX, puckY, goalBannerColor ?: ArcadeGold, 22)
                    soundEngine.playGoal()
                    goalPause = 0.85f

                    if (paddles.any { it.score >= HOCKEY_TARGET_GOALS }) {
                        finished = true
                    }
                }

                if (timeLeft <= 0f) {
                    finished = true
                }

                for (i in sparks.lastIndex downTo 0) {
                    val sp = sparks[i]
                    val next = sp.life - dt * 2.5f
                    if (next <= 0f) sparks.removeAt(i)
                    else sparks[i] = sp.copy(x = sp.x + sp.vx * dt, y = sp.y + sp.vy * dt, life = next)
                }

                frameTick++
            }
        }

        if (disposed || !isActive) return@LaunchedEffect
        soundEngine.stopAll()
        delay(320)
        if (disposed || !isActive) return@LaunchedEffect

        val sorted = paddles.sortedByDescending { it.score }
        val topScore = sorted.firstOrNull()?.score ?: 0
        val winners = sorted.filter { it.score == topScore }.map { it.id }
        val entries = sorted.map { p ->
            PlayerScoreEntry(
                id = p.id,
                isBot = p.isBot,
                score = p.score,
                isWinner = p.id in winners,
                survived = p.id in winners,
                metricText = "${p.score} ⚽"
            )
        }
        onRoundFinished(RoundResult(GameType.TABLE_HOCKEY, winners, entries))
    }

    val readTick = frameTick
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

    val red = paddles.firstOrNull { it.id == PlayerId.RED && !it.isBot }
    val blue = paddles.firstOrNull { it.id == PlayerId.BLUE && !it.isBot }
    val green = paddles.firstOrNull { it.id == PlayerId.GREEN && !it.isBot }
    val yellow = paddles.firstOrNull { it.id == PlayerId.YELLOW && !it.isBot }

    Box(modifier = Modifier.fillMaxSize()) {
        ArcadeBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Compact landscape top HUD: utility bar + score chips + AI selector + timer
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                InGameUtilityBar(
                    soundEnabled = soundEnabled,
                    tabletopMode = tabletopMode,
                    showTabletopToggle = false,
                    onHome = safeHome,
                    onRestart = safeRestart,
                    onToggleSound = onToggleSound,
                    onToggleTabletop = onToggleTabletop
                )

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    paddles.forEach { p ->
                        val st = styleFor(p.id)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = st.color.darkColor.copy(alpha = 0.88f),
                            border = BorderStroke(1.3.dp, st.color.color),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(st.color.color)
                                )
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    text = "${s.playerDisplayName(p.id, customNames)}: ${p.score}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ArcadeTextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (playerCount == 1) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 6.dp)
                    ) {
                        listOf(1 to "1v1", 2 to "1v2", 3 to "1v3").forEach { (bots, label) ->
                            val selected = aiOpponentCount == bots
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) HockeyAccent else cs.surface,
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) Color.White.copy(alpha = 0.85f) else cs.outline
                                ),
                                onClick = {
                                    if (aiOpponentCount != bots) {
                                        soundEngine.playTap()
                                        aiOpponentCount = bots
                                    }
                                }
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) ArcadeBgDeep else cs.onSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (timeLeft <= 10f) ArcadeDanger.copy(alpha = 0.25f) else cs.surface,
                    border = BorderStroke(1.5.dp, if (timeLeft <= 10f) ArcadeDanger else HockeyAccent)
                ) {
                    Text(
                        text = "⏱ ${timeLeft.roundToInt()}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (timeLeft <= 10f) ArcadeDanger else cs.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            // Landscape Arena with Fixed Transparent Glass Joysticks on Left & Right Flanks
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                // Full-width Air Hockey Ice Rink behind the fixed glass joysticks
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (playerCount == 1) 12.dp else 8.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xFF9AC5E8))
                        .border(3.dp, Color(0xFF4F8CC9), RoundedCornerShape(24.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        if (readTick < 0L || size.minDimension <= 4f) return@Canvas
                        val w = size.width
                        val h = size.height
                        val sMin = size.minDimension

                        val topPad = paddles.firstOrNull { it.side == RinkSide.TOP }
                        val botPad = paddles.firstOrNull { it.side == RinkSide.BOTTOM }
                        val leftPad = paddles.firstOrNull { it.side == RinkSide.LEFT }
                        val rightPad = paddles.firstOrNull { it.side == RinkSide.RIGHT }
                        drawHockeyRink(
                            twoPlayerMode = paddles.size == 2,
                            goalHalfSpan = GOAL_HALF_SPAN,
                            hasTop = topPad != null,
                            hasBottom = botPad != null,
                            hasLeft = leftPad != null,
                            hasRight = rightPad != null,
                            topColor = topPad?.let { styleFor(it.id).color.color } ?: Color.Transparent,
                            bottomColor = botPad?.let { styleFor(it.id).color.color } ?: Color.Transparent,
                            leftColor = leftPad?.let { styleFor(it.id).color.color } ?: Color.Transparent,
                            rightColor = rightPad?.let { styleFor(it.id).color.color } ?: Color.Transparent
                        )

                        // Subtle dark slate puck motion trail
                        val puckR = (PUCK_RADIUS * sMin).coerceAtLeast(6f)
                        puckTrail.forEachIndexed { idx, pt ->
                            val frac = 1f - idx.toFloat() / puckTrail.size.coerceAtLeast(1)
                            drawCircle(
                                color = Color(0x33181B22).copy(alpha = frac * 0.22f),
                                radius = (puckR * frac * 0.88f).coerceAtLeast(1f),
                                center = Offset(pt.x * w, pt.y * h)
                            )
                        }

                        drawHockeyPuck(
                            center = Offset(puckX * w, puckY * h),
                            radius = puckR
                        )

                        val padR = (PADDLE_RADIUS * sMin).coerceAtLeast(12f)
                        for (p in paddles) {
                            val ox = p.x * w
                            val oy = p.y * h
                            val aimAngle = atan2((puckY - p.y) * h, (puckX - p.x) * w)
                            drawHockeyPlayer(
                                center = Offset(ox, oy),
                                radius = padR,
                                facingAngleRad = aimAngle,
                                style = styleFor(p.id)
                            )
                        }

                        for (sp in sparks) {
                            drawCircle(
                                color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                                radius = (5.dp.toPx() * sp.life).coerceAtLeast(1f),
                                center = Offset(sp.x * w, sp.y * h)
                            )
                        }
                    }

                    goalBannerColor?.let { banner ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ArcadeBgDeep.copy(alpha = 0.88f),
                            border = BorderStroke(3.dp, banner),
                            modifier = Modifier.align(Alignment.Center)
                        ) {
                            Text(
                                text = "⚽ ${s.hockeyGoalBanner}",
                                style = MaterialTheme.typography.displayMedium,
                                color = banner,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 28.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                // Fixed transparent glass joysticks anchored firmly on Left & Right edges (never move or float)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    // Left flank (P1 Red, plus P3 Green in 3P/4P)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxHeight()
                            .width(128.dp)
                            .padding(start = 10.dp, top = 8.dp, bottom = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = if (green != null) Arrangement.SpaceEvenly else Arrangement.Bottom
                    ) {
                        if (green != null) {
                            HockeyGlassJoystick(
                                label = green.id.shortLabel,
                                accent = styleFor(green.id).color.color,
                                padSize = 100.dp,
                                enabled = countdown < 0 && !finished,
                                modifier = Modifier.testTag("hockey_stick_p3"),
                                onVectorChange = { x, y -> green.inputX = x; green.inputY = y }
                            )
                        }
                        if (red != null) {
                            HockeyGlassJoystick(
                                label = red.id.shortLabel,
                                accent = styleFor(red.id).color.color,
                                padSize = if (green != null) 100.dp else 118.dp,
                                enabled = countdown < 0 && !finished,
                                modifier = Modifier.testTag("hockey_stick_p1"),
                                onVectorChange = { x, y -> red.inputX = x; red.inputY = y }
                            )
                        }
                    }

                    // Right flank (P2 Blue, plus P4 Yellow in 4P)
                    if (blue != null || yellow != null) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .fillMaxHeight()
                                .width(128.dp)
                                .padding(end = 10.dp, top = 8.dp, bottom = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = if (yellow != null) Arrangement.SpaceEvenly else Arrangement.Bottom
                        ) {
                            if (yellow != null) {
                                HockeyGlassJoystick(
                                    label = yellow.id.shortLabel,
                                    accent = styleFor(yellow.id).color.color,
                                    padSize = 100.dp,
                                    enabled = countdown < 0 && !finished,
                                    modifier = Modifier.testTag("hockey_stick_p4"),
                                    onVectorChange = { x, y -> yellow.inputX = x; yellow.inputY = y }
                                )
                            }
                            if (blue != null) {
                                HockeyGlassJoystick(
                                    label = blue.id.shortLabel,
                                    accent = styleFor(blue.id).color.color,
                                    padSize = if (yellow != null) 100.dp else 118.dp,
                                    enabled = countdown < 0 && !finished,
                                    modifier = Modifier.testTag("hockey_stick_p2"),
                                    onVectorChange = { x, y -> blue.inputX = x; blue.inputY = y }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (countdown >= 0) {
            CountdownOverlay(value = countdown, accentColor = HockeyAccent)
        }
    }
}

/**
 * Fixed translucent frosted-glass analog joystick modeled after Sumo's thumbstick.
 * Anchored in place so it never shifts or floats during gameplay.
 */
@Composable
private fun HockeyGlassJoystick(
    label: String,
    accent: Color,
    padSize: Dp,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onVectorChange: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(padSize)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f),
                            accent.copy(alpha = 0.14f),
                            Color(0xFF0A1426).copy(alpha = 0.24f)
                        )
                    )
                )
                .border(
                    width = 1.8.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.62f),
                            accent.copy(alpha = 0.55f),
                            Color.White.copy(alpha = 0.28f)
                        )
                    ),
                    shape = CircleShape
                )
                .pointerInput(enabled, accent) {
                    if (!enabled) {
                        knobOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                        return@pointerInput
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val maxRadius = size.width * 0.34f
                        val updateStick = { pos: Offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val rawX = pos.x - cx
                            val rawY = pos.y - cy
                            val dist = hypot(rawX, rawY)
                            val clampedDist = dist.coerceAtMost(maxRadius)
                            val nx = if (dist > 0.001f) rawX / dist else 0f
                            val ny = if (dist > 0.001f) rawY / dist else 0f
                            val strength = clampedDist / maxRadius
                            knobOffset = Offset(nx * clampedDist, ny * clampedDist)
                            onVectorChange(nx * strength, ny * strength)
                        }
                        updateStick(down.position)
                        var current = down
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == current.id } ?: break
                            if (!change.pressed) break
                            updateStick(change.position)
                            change.consume()
                            current = change
                        }
                        knobOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseR = size.minDimension * 0.44f
                // Subtle frosted inner ring + directional ticks
                drawCircle(
                    color = Color.White.copy(alpha = 0.18f),
                    radius = baseR * 0.62f,
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                // Glossy top glass arc reflection
                drawArc(
                    color = Color.White.copy(alpha = 0.35f),
                    startAngle = 205f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseR * 0.85f, center.y - baseR * 0.85f),
                    size = androidx.compose.ui.geometry.Size(baseR * 1.7f, baseR * 1.7f),
                    style = Stroke(width = 2.dp.toPx())
                )
                // Glass thumbstick knob
                val knobCenter = center + knobOffset
                val knobR = size.minDimension * 0.21f
                drawCircle(
                    color = accent.copy(alpha = 0.35f),
                    radius = knobR * 1.28f,
                    center = knobCenter
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            accent.copy(alpha = 0.58f)
                        ),
                        center = Offset(knobCenter.x - knobR * 0.25f, knobCenter.y - knobR * 0.25f),
                        radius = (knobR * 1.2f).coerceAtLeast(1f)
                    ),
                    radius = knobR,
                    center = knobCenter
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = knobR,
                    center = knobCenter,
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = Color(0x660B1328),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.92f),
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
            )
        }
    }
}
