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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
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
import com.example.ui.components.PowerUpType
import com.example.ui.components.drawHockeyPlayer
import com.example.ui.components.drawHockeyPuck
import com.example.ui.components.drawHockeyRink
import com.example.ui.components.drawPowerUpOrb
import com.example.ui.components.drawShieldRing
import com.example.ui.components.drawSpeedAura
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
private const val PUCK_RADIUS = 0.036f
private const val PADDLE_RADIUS = 0.068f
private const val GOAL_HALF_SPAN = 0.19f
private const val MAX_PUCK_SPEED = 1.65f

private enum class RinkSide { BOTTOM, TOP, LEFT, RIGHT }

private class HockeyPaddle(
    val id: PlayerId,
    val isBot: Boolean,
    val side: RinkSide,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var targetX: Float = x,
    var targetY: Float = y,
    var score: Int = 0,
    var powerShotTimer: Float = 0f,
    var goalShieldTimer: Float = 0f
)

private data class HockeyPowerUp(
    val x: Float,
    val y: Float,
    val type: PowerUpType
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
    val powerUps = remember { mutableStateListOf<HockeyPowerUp>() }
    val puckTrail = remember { ArrayDeque<Offset>() }

    var puckX by remember { mutableFloatStateOf(0.5f) }
    var puckY by remember { mutableFloatStateOf(0.5f) }
    var puckVx by remember { mutableFloatStateOf(0f) }
    var puckVy by remember { mutableFloatStateOf(0f) }
    var lastHitter by remember { mutableStateOf<PlayerId?>(null) }

    var rinkSize by remember { mutableStateOf(IntSize.Zero) }
    var countdown by remember { mutableIntStateOf(3) }
    var timeLeft by remember { mutableFloatStateOf(HOCKEY_DURATION_SEC) }
    var animTime by remember { mutableFloatStateOf(0f) }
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
            val sp = 0.25f + Random.nextFloat() * 0.55f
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
        val startSpeed = 0.42f
        puckVx = (cos(angle) * startSpeed).toFloat()
        puckVy = (sin(angle) * startSpeed).toFloat()
        puckTrail.clear()
        lastHitter = null
        paddles.forEach { p ->
            val st = initialPaddlePos(p.side)
            p.x = st.x
            p.y = st.y
            p.targetX = st.x
            p.targetY = st.y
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

    fun findOwnerForTouch(nx: Float, ny: Float): HockeyPaddle? {
        val humans = paddles.filter { !it.isBot }
        if (humans.isEmpty()) return null
        if (humans.size == 1) return humans.first()
        return when (paddles.size) {
            2 -> if (ny >= 0.5f) paddles.firstOrNull { it.side == RinkSide.BOTTOM }
            else paddles.firstOrNull { it.side == RinkSide.TOP }
            3 -> when {
                ny >= 0.58f -> paddles.firstOrNull { it.side == RinkSide.BOTTOM }
                nx < 0.5f -> paddles.firstOrNull { it.side == RinkSide.LEFT }
                else -> paddles.firstOrNull { it.side == RinkSide.RIGHT }
            }
            else -> {
                // Closest edge owner by normalized distance to each side's edge midpoint
                humans.minByOrNull { p ->
                    val edge = initialPaddlePos(p.side)
                    hypot(nx - edge.x, ny - edge.y)
                }
            }
        }
    }

    LaunchedEffect(playerCount, aiOpponentCount) {
        timeLeft = HOCKEY_DURATION_SEC
        finished = false
        goalPause = 0f
        goalBannerColor = null
        sparks.clear()
        powerUps.clear()
        paddles.forEach { p -> p.score = 0; p.powerShotTimer = 0f; p.goalShieldTimer = 0f }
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
        var powerSpawnTimer = 6.5f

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

                if (goalPause > 0f) {
                    goalPause = (goalPause - dt).coerceAtLeast(0f)
                    if (goalPause <= 0f) {
                        goalBannerColor = null
                        resetPuck(null)
                    }
                    // Keep sparks drifting during celebration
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
                powerSpawnTimer -= dt
                if (powerSpawnTimer <= 0f) {
                    powerSpawnTimer = 7.5f + Random.nextFloat() * 3.5f
                    if (powerUps.size < 2) {
                        val px = 0.24f + Random.nextFloat() * 0.52f
                        val py = 0.28f + Random.nextFloat() * 0.44f
                        val kind = PowerUpType.entries[Random.nextInt(PowerUpType.entries.size)]
                        powerUps.add(HockeyPowerUp(px, py, kind))
                    }
                }
                for (p in paddles) {
                    if (p.powerShotTimer > 0f) p.powerShotTimer = (p.powerShotTimer - dt).coerceAtLeast(0f)
                    if (p.goalShieldTimer > 0f) p.goalShieldTimer = (p.goalShieldTimer - dt).coerceAtLeast(0f)
                }

                // AI bot update (genuine difficulty impact on speed, prediction & error!)
                botRefreshTimer -= dt
                val refreshRate = when (aiDifficulty) {
                    AiDifficulty.EASY -> 0.28f
                    AiDifficulty.MEDIUM -> 0.12f
                    AiDifficulty.HARD -> 0.04f
                }
                if (botRefreshTimer <= 0f) {
                    botRefreshTimer = refreshRate
                    val errMag = when (aiDifficulty) {
                        AiDifficulty.EASY -> 0.11f
                        AiDifficulty.MEDIUM -> 0.04f
                        AiDifficulty.HARD -> 0.008f
                    }
                    botAimOffset = (Random.nextFloat() - 0.5f) * 2f * errMag
                }

                for (p in paddles) {
                    if (p.isBot) {
                        val trackSpeed = when (aiDifficulty) {
                            AiDifficulty.EASY -> 0.62f
                            AiDifficulty.MEDIUM -> 1.15f
                            AiDifficulty.HARD -> 1.80f
                        }
                        val predict = when (aiDifficulty) {
                            AiDifficulty.EASY -> 0.0f
                            AiDifficulty.MEDIUM -> 0.10f
                            AiDifficulty.HARD -> 0.22f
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
                        // Smooth follow for human touch target
                        val clamped = clampPaddleToZone(p, p.targetX, p.targetY)
                        val prevX = p.x
                        val prevY = p.y
                        val follow = (dt * 24f).coerceAtMost(1f)
                        p.x += (clamped.x - p.x) * follow
                        p.y += (clamped.y - p.y) * follow
                        p.vx = ((p.x - prevX) / dt).coerceIn(-2.2f, 2.2f)
                        p.vy = ((p.y - prevY) / dt).coerceIn(-2.2f, 2.2f)
                    }
                }

                // Sub-stepped puck physics so it never tunnels through paddles or walls
                val subSteps = 3
                val subDt = dt / subSteps
                var scoredGoalOn: RinkSide? = null

                for (step in 0 until subSteps) {
                    puckX += puckVx * subDt
                    puckY += puckVy * subDt

                    // Gentle air-table friction
                    val drag = (1f - 0.18f * subDt).coerceIn(0.95f, 1f)
                    puckVx *= drag
                    puckVy *= drag

                    // Ensure puck never stalls in dead zone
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
                                val shotBoost = if (p.powerShotTimer > 0f) 1.38f else 1.0f
                                val bounce = -1.78f * vn * shotBoost
                                puckVx += nx * bounce + p.vx * 0.42f * shotBoost
                                puckVy += ny * bounce + p.vy * 0.42f * shotBoost
                            } else {
                                puckVx += p.vx * 0.45f + nx * 0.35f
                                puckVy += p.vy * 0.45f + ny * 0.35f
                            }
                            lastHitter = p.id
                            emitSparks(puckX - nx * PUCK_RADIUS, puckY - ny * PUCK_RADIUS, styleFor(p.id).color.glowColor, 7)
                            soundEngine.playPuckHit()
                        }
                    }

                    // Power-Up pickups (triggered by striker touch OR puck passing through for lastHitter)
                    for (i in powerUps.lastIndex downTo 0) {
                        val pu = powerUps[i]
                        val strikerHit = paddles.firstOrNull { hypot(it.x - pu.x, it.y - pu.y) <= PADDLE_RADIUS + 0.055f }
                        val puckHit = if (strikerHit == null && hypot(puckX - pu.x, puckY - pu.y) <= PUCK_RADIUS + 0.055f) {
                            lastHitter?.let { id -> paddles.firstOrNull { it.id == id } }
                        } else null
                        val collector = strikerHit ?: puckHit
                        if (collector != null) {
                            powerUps.removeAt(i)
                            emitSparks(pu.x, pu.y, pu.type.glowColor, 16)
                            soundEngine.playPowerUp()
                            when (pu.type) {
                                PowerUpType.SPEED -> collector.powerShotTimer = 5.0f
                                PowerUpType.BONUS_POINTS -> {
                                    collector.score++
                                    goalBannerColor = styleFor(collector.id).color.color
                                    goalPause = 0.55f
                                    if (collector.score >= HOCKEY_TARGET_GOALS) finished = true
                                }
                                PowerUpType.SHIELD -> collector.goalShieldTimer = 6.0f
                            }
                        }
                    }

                    // Wall & Goal checks (Goal Shield blocks once!)
                    val inHorizontalGoal = abs(puckX - 0.5f) < GOAL_HALF_SPAN
                    val inVerticalGoal = abs(puckY - 0.5f) < GOAL_HALF_SPAN
                    val topOwner = paddles.firstOrNull { it.side == RinkSide.TOP }
                    val botOwner = paddles.firstOrNull { it.side == RinkSide.BOTTOM }
                    val leftOwner = paddles.firstOrNull { it.side == RinkSide.LEFT }
                    val rightOwner = paddles.firstOrNull { it.side == RinkSide.RIGHT }

                    if (puckY < PUCK_RADIUS) {
                        if (topOwner != null && inHorizontalGoal) {
                            if (topOwner.goalShieldTimer > 0f) {
                                topOwner.goalShieldTimer = 0f
                                puckY = PUCK_RADIUS
                                puckVy = abs(puckVy).coerceAtLeast(0.45f)
                                emitSparks(puckX, puckY, PowerUpType.SHIELD.glowColor, 14)
                                soundEngine.playShieldBlock()
                            } else {
                                scoredGoalOn = RinkSide.TOP
                                break
                            }
                        } else {
                            puckY = PUCK_RADIUS
                            puckVy = abs(puckVy) * 0.92f
                            emitSparks(puckX, puckY, HockeyAccent, 5)
                            soundEngine.playPuckHit()
                        }
                    } else if (puckY > 1f - PUCK_RADIUS) {
                        if (botOwner != null && inHorizontalGoal) {
                            if (botOwner.goalShieldTimer > 0f) {
                                botOwner.goalShieldTimer = 0f
                                puckY = 1f - PUCK_RADIUS
                                puckVy = -abs(puckVy).coerceAtLeast(0.45f)
                                emitSparks(puckX, puckY, PowerUpType.SHIELD.glowColor, 14)
                                soundEngine.playShieldBlock()
                            } else {
                                scoredGoalOn = RinkSide.BOTTOM
                                break
                            }
                        } else {
                            puckY = 1f - PUCK_RADIUS
                            puckVy = -abs(puckVy) * 0.92f
                            emitSparks(puckX, puckY, HockeyAccent, 5)
                            soundEngine.playPuckHit()
                        }
                    }

                    if (puckX < PUCK_RADIUS) {
                        if (leftOwner != null && inVerticalGoal) {
                            if (leftOwner.goalShieldTimer > 0f) {
                                leftOwner.goalShieldTimer = 0f
                                puckX = PUCK_RADIUS
                                puckVx = abs(puckVx).coerceAtLeast(0.45f)
                                emitSparks(puckX, puckY, PowerUpType.SHIELD.glowColor, 14)
                                soundEngine.playShieldBlock()
                            } else {
                                scoredGoalOn = RinkSide.LEFT
                                break
                            }
                        } else {
                            puckX = PUCK_RADIUS
                            puckVx = abs(puckVx) * 0.92f
                            emitSparks(puckX, puckY, HockeyAccent, 5)
                            soundEngine.playPuckHit()
                        }
                    } else if (puckX > 1f - PUCK_RADIUS) {
                        if (rightOwner != null && inVerticalGoal) {
                            if (rightOwner.goalShieldTimer > 0f) {
                                rightOwner.goalShieldTimer = 0f
                                puckX = 1f - PUCK_RADIUS
                                puckVx = -abs(puckVx).coerceAtLeast(0.45f)
                                emitSparks(puckX, puckY, PowerUpType.SHIELD.glowColor, 14)
                                soundEngine.playShieldBlock()
                            } else {
                                scoredGoalOn = RinkSide.RIGHT
                                break
                            }
                        } else {
                            puckX = 1f - PUCK_RADIUS
                            puckVx = -abs(puckVx) * 0.92f
                            emitSparks(puckX, puckY, HockeyAccent, 5)
                            soundEngine.playPuckHit()
                        }
                    }
                }

                // Trail update
                puckTrail.addFirst(Offset(puckX, puckY))
                while (puckTrail.size > 12) puckTrail.removeLast()

                // Handle scored goal
                if (scoredGoalOn != null) {
                    val conceded = paddles.firstOrNull { it.side == scoredGoalOn }
                    val scorer = if (paddles.size == 2) {
                        paddles.firstOrNull { it.side != scoredGoalOn }
                    } else {
                        val hitter = paddles.firstOrNull { it.id == lastHitter && it.side != scoredGoalOn }
                        hitter
                    }
                    if (scorer != null) {
                        scorer.score++
                        goalBannerColor = styleFor(scorer.id).color.color
                    } else if (conceded != null) {
                        // Own goal in 3P/4P rewards all other players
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

                // Sparks update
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

    Box(modifier = Modifier.fillMaxSize()) {
        ArcadeBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Utility Bar + Timer pill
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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (timeLeft <= 10f) ArcadeDanger.copy(alpha = 0.25f) else cs.surface,
                    border = BorderStroke(1.5.dp, if (timeLeft <= 10f) ArcadeDanger else HockeyAccent)
                ) {
                    Text(
                        text = "⏱ ${timeLeft.roundToInt()}s",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (timeLeft <= 10f) ArcadeDanger else cs.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Quick AI opponent count selector when playing 1P vs AI (1v1, 1v2, or 1v3!)
            if (playerCount == 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(1 to "1 vs 1 AI", 2 to "1 vs 2 AI", 3 to "1 vs 3 AI").forEach { (bots, label) ->
                        val selected = aiOpponentCount == bots
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) HockeyAccent else cs.surface,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) Color.White.copy(alpha = 0.85f) else cs.outline
                            ),
                            onClick = {
                                if (aiOpponentCount != bots) {
                                    soundEngine.playTap()
                                    aiOpponentCount = bots
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) ArcadeBgDeep else cs.onSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Live Scoreboard with custom player names
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                paddles.forEach { p ->
                    val st = styleFor(p.id)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = st.color.darkColor.copy(alpha = 0.88f),
                        border = BorderStroke(1.5.dp, st.color.color),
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
                                        .background(st.color.color)
                                )
                                Text(
                                    text = s.playerDisplayName(p.id, customNames),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeTextPrimary.copy(alpha = 0.9f),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "${p.score}",
                                style = MaterialTheme.typography.titleLarge,
                                color = ArcadeTextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Interactive Air Hockey Rink
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xFF9AC5E8))
                    .border(3.dp, Color(0xFF4F8CC9), RoundedCornerShape(26.dp))
                    .onSizeChanged { rinkSize = it }
                    .pointerInput(playerCount, aiOpponentCount, countdown, finished) {
                        if (countdown >= 0 || finished) return@pointerInput
                        val activeTouches = mutableMapOf<PointerId, HockeyPaddle>()
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                val w = rinkSize.width.coerceAtLeast(1).toFloat()
                                val h = rinkSize.height.coerceAtLeast(1).toFloat()
                                event.changes.forEach { change ->
                                    val nx = (change.position.x / w).coerceIn(0f, 1f)
                                    val ny = (change.position.y / h).coerceIn(0f, 1f)
                                    if (change.pressed && !change.previousPressed) {
                                        val owner = findOwnerForTouch(nx, ny)
                                        if (owner != null) {
                                            activeTouches[change.id] = owner
                                            val c = clampPaddleToZone(owner, nx, ny)
                                            owner.targetX = c.x
                                            owner.targetY = c.y
                                        }
                                    } else if (change.pressed) {
                                        val owner = activeTouches[change.id]
                                        if (owner != null) {
                                            val c = clampPaddleToZone(owner, nx, ny)
                                            owner.targetX = c.x
                                            owner.targetY = c.y
                                        }
                                        change.consume()
                                    } else {
                                        activeTouches.remove(change.id)
                                    }
                                }
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (readTick < 0L || size.minDimension <= 4f) return@Canvas
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h / 2f
                    val sMin = size.minDimension

                    // Realistic glossy ice-hockey rink surface, markings, creases & goals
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

                    // Active emerald goal shield barriers across shielded goals
                    for (p in paddles) {
                        if (p.goalShieldTimer <= 0f) continue
                        val shieldW = 8.dp.toPx()
                        when (p.side) {
                            RinkSide.TOP -> drawLine(PowerUpType.SHIELD.color, Offset(w * (0.5f - GOAL_HALF_SPAN), 12.dp.toPx()), Offset(w * (0.5f + GOAL_HALF_SPAN), 12.dp.toPx()), shieldW, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            RinkSide.BOTTOM -> drawLine(PowerUpType.SHIELD.color, Offset(w * (0.5f - GOAL_HALF_SPAN), h - 12.dp.toPx()), Offset(w * (0.5f + GOAL_HALF_SPAN), h - 12.dp.toPx()), shieldW, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            RinkSide.LEFT -> drawLine(PowerUpType.SHIELD.color, Offset(12.dp.toPx(), h * (0.5f - GOAL_HALF_SPAN)), Offset(12.dp.toPx(), h * (0.5f + GOAL_HALF_SPAN)), shieldW, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                            RinkSide.RIGHT -> drawLine(PowerUpType.SHIELD.color, Offset(w - 12.dp.toPx(), h * (0.5f - GOAL_HALF_SPAN)), Offset(w - 12.dp.toPx(), h * (0.5f + GOAL_HALF_SPAN)), shieldW, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                    }

                    // Midfield collectible Power-Up orbs
                    for (pu in powerUps) {
                        drawPowerUpOrb(
                            center = Offset(pu.x * w, pu.y * h),
                            radius = (sMin * 0.048f).coerceAtLeast(11f),
                            type = pu.type,
                            timeSec = animTime
                        )
                    }

                    // Subtle dark slate puck motion trail on bright ice
                    val puckR = (PUCK_RADIUS * sMin).coerceAtLeast(6f)
                    puckTrail.forEachIndexed { idx, pt ->
                        val frac = 1f - idx.toFloat() / puckTrail.size.coerceAtLeast(1)
                        drawCircle(
                            color = Color(0x33181B22).copy(alpha = frac * 0.22f),
                            radius = (puckR * frac * 0.88f).coerceAtLeast(1f),
                            center = Offset(pt.x * w, pt.y * h)
                        )
                    }

                    // Realistic matte-black vulcanized rubber hockey puck
                    drawHockeyPuck(
                        center = Offset(puckX * w, puckY * h),
                        radius = puckR
                    )

                    // Detailed top-down ice-hockey striker players facing the puck
                    val padR = (PADDLE_RADIUS * sMin).coerceAtLeast(12f)
                    for (p in paddles) {
                        val ox = p.x * w
                        val oy = p.y * h
                        if (p.powerShotTimer > 0f) {
                            drawSpeedAura(Offset(ox, oy), padR * 1.24f, animTime)
                        }
                        if (p.goalShieldTimer > 0f) {
                            drawShieldRing(Offset(ox, oy), padR * 1.32f, animTime)
                        }
                        val aimAngle = atan2((puckY - p.y) * h, (puckX - p.x) * w)
                        drawHockeyPlayer(
                            center = Offset(ox, oy),
                            radius = padR,
                            facingAngleRad = aimAngle,
                            style = styleFor(p.id)
                        )
                    }

                    // Impact & Goal Sparks
                    for (sp in sparks) {
                        drawCircle(
                            color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                            radius = (5.dp.toPx() * sp.life).coerceAtLeast(1f),
                            center = Offset(sp.x * w, sp.y * h)
                        )
                    }
                }

                // Goal Celebration Banner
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

            // Hint
            Text(
                text = "${s.hockeyHint} • ${s.hockeyFirstTo}",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
                maxLines = 1
            )
        }

        if (countdown >= 0) {
            CountdownOverlay(value = countdown, accentColor = HockeyAccent)
        }
    }
}
