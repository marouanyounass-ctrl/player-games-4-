package com.example.ui.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import com.example.model.LocalPlayerNames
import com.example.model.LocalStrings
import com.example.model.PlayerId
import com.example.model.PlayerScoreEntry
import com.example.model.RoundResult
import com.example.model.buildParticipants
import com.example.ui.components.ArcadeBackdrop
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.InGameUtilityBar
import com.example.ui.components.PowerUpType
import com.example.ui.components.drawChicken
import com.example.ui.components.drawCornerHayNest
import com.example.ui.components.drawFarmArena
import com.example.ui.components.drawFarmerAvatar
import com.example.ui.components.drawPowerUpOrb
import com.example.ui.components.drawShieldRing
import com.example.ui.components.drawSpeedAura
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.ArcadeDanger
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeTextPrimary
import com.example.ui.theme.ChickenAccent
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

private const val CHICKEN_DURATION_SEC = 40f
// Enlarged circular arena centered at (0, 0) where 1.0 = half of Canvas side
private const val FARM_ARENA_RADIUS = 0.94f
private const val PEN_RADIUS = 0.30f
private const val NEST_ORBIT = 0.69f
private const val NEST_RADIUS = 0.185f
private const val RUNNER_RADIUS = 0.082f
private const val CHICK_RADIUS = 0.050f
private const val INITIAL_CHICKS = 11

private const val FARMER_WALK_SPEED = 0.56f
private const val FARMER_RUN_SPEED = 0.96f
private const val CHICK_FLEE_RADIUS = 0.42f
private const val CHICK_MAX_FLEE_SPEED = 0.54f
private const val CHICK_WALK_SPEED = 0.17f

private data class FreeChicken(
    var x: Float,
    var y: Float,
    val phase: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facingAngle: Float = Random.nextFloat() * 6.283f,
    var stridePhase: Float = Random.nextFloat() * 6.283f,
    var wanderAngle: Float = Random.nextFloat() * 6.283f,
    var wanderTimer: Float = 0.6f + Random.nextFloat() * 1.4f,
    var restTimer: Float = 0f,
    var scaredTimer: Float = 0f
)

private class ChickenRunner(
    val id: PlayerId,
    val isBot: Boolean,
    val nestX: Float,
    val nestY: Float,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var inputX: Float = 0f,
    var inputY: Float = 0f,
    var carrying: Boolean = false,
    var stashCount: Int = 0,
    var stealShield: Float = 0f,
    var nestRaidCooldown: Float = 0f,
    var botTargetX: Float = 0f,
    var botTargetY: Float = 0f,
    var botTimer: Float = 0.25f,
    var facingAngle: Float = 0f,
    var walkPhase: Float = 0f,
    var dustTimer: Float = 0f,
    var speedBoostTimer: Float = 0f
)

private data class FarmPowerUp(
    val x: Float,
    val y: Float,
    val type: PowerUpType
)

private data class FeatherBurst(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val life: Float
)

private data class ChickenDrag(
    val owner: PlayerId,
    val origin: Offset
)

@Composable
fun ChickenStealScreen(
    playerCount: Int,
    aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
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

    val participants = remember(playerCount) { buildParticipants(playerCount) }
    val runners = remember(playerCount) {
        participants.map { p ->
            val nestAngleDeg = when (p.id) {
                PlayerId.RED -> 135.0    // bottom-left
                PlayerId.BLUE -> -45.0   // top-right
                PlayerId.GREEN -> -135.0 // top-left
                PlayerId.YELLOW -> 45.0  // bottom-right
            }
            val rad = nestAngleDeg * PI / 180.0
            val nx = (cos(rad) * NEST_ORBIT).toFloat()
            val ny = (sin(rad) * NEST_ORBIT).toFloat()
            ChickenRunner(
                id = p.id,
                isBot = p.isBot,
                nestX = nx,
                nestY = ny,
                x = nx,
                y = ny,
                facingAngle = atan2(-ny, -nx)
            )
        }
    }

    val freeChicks = remember { mutableStateListOf<FreeChicken>() }
    val powerUps = remember { mutableStateListOf<FarmPowerUp>() }
    val feathers = remember { mutableStateListOf<FeatherBurst>() }

    var screenSize by remember { mutableStateOf(IntSize.Zero) }
    var countdown by remember { mutableIntStateOf(3) }
    var timeLeft by remember { mutableFloatStateOf(CHICKEN_DURATION_SEC) }
    var stealFlashTimer by remember { mutableFloatStateOf(0f) }
    var stealFlashColor by remember { mutableStateOf(ArcadeGold) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var finished by remember { mutableStateOf(false) }
    var disposed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            disposed = true
            finished = true
            feathers.clear()
            soundEngine.stopAll()
        }
    }

    fun spawnCenterChick() {
        val a = Random.nextFloat() * PI * 2.0
        val r = Random.nextFloat() * (PEN_RADIUS * 0.80f)
        freeChicks.add(
            FreeChicken(
                x = (cos(a) * r).toFloat(),
                y = (sin(a) * r).toFloat(),
                phase = Random.nextFloat() * 6.28f
            )
        )
    }

    fun emitFeathers(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            val a = Random.nextFloat() * PI * 2.0
            val sp = 0.25f + Random.nextFloat() * 0.45f
            feathers.add(
                FeatherBurst(x, y, (cos(a) * sp).toFloat(), (sin(a) * sp).toFloat(), color, 1f)
            )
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
                ny < 0.5f && nx < 0.5f -> PlayerId.GREEN
                ny >= 0.5f && nx < 0.5f -> PlayerId.RED
                else -> PlayerId.BLUE
            }
            else -> when {
                ny < 0.5f && nx < 0.5f -> PlayerId.GREEN
                ny < 0.5f && nx >= 0.5f -> PlayerId.BLUE
                ny >= 0.5f && nx < 0.5f -> PlayerId.RED
                else -> PlayerId.YELLOW
            }
        }
    }

    fun updateBotTarget(bot: ChickenRunner) {
        if (bot.carrying) {
            bot.botTargetX = bot.nestX
            bot.botTargetY = bot.nestY
            return
        }

        val stealRange = when (aiDifficulty) {
            AiDifficulty.EASY -> 0.0f
            AiDifficulty.MEDIUM -> 0.44f
            AiDifficulty.HARD -> 0.78f
        }
        val carrier = if (stealRange > 0f) {
            runners.filter { it.id != bot.id && it.carrying && it.stealShield <= 0f }
                .minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
                ?.takeIf { hypot(it.x - bot.x, it.y - bot.y) < stealRange }
        } else null

        if (carrier != null && (aiDifficulty == AiDifficulty.HARD || Random.nextFloat() < 0.42f)) {
            bot.botTargetX = carrier.x
            bot.botTargetY = carrier.y
            return
        }

        val nearestChick = freeChicks.minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
        if (nearestChick != null) {
            bot.botTargetX = nearestChick.x
            bot.botTargetY = nearestChick.y
            return
        }

        val richestNest = runners.filter { it.id != bot.id && it.stashCount > 0 }
            .maxByOrNull { it.stashCount }
        if (richestNest != null) {
            bot.botTargetX = richestNest.nestX
            bot.botTargetY = richestNest.nestY
        } else {
            bot.botTargetX = 0f
            bot.botTargetY = 0f
        }
    }

    LaunchedEffect(Unit) {
        freeChicks.clear()
        repeat(INITIAL_CHICKS) { spawnCenterChick() }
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
        var respawnTimer = 4.5f
        var powerSpawnTimer = 6.0f

        while (!finished && !disposed && isActive) {
            withFrameNanos { nanos ->
                if (finished || disposed) return@withFrameNanos
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.045f)
                lastNanos = nanos
                animTime += dt
                timeLeft = (timeLeft - dt).coerceAtLeast(0f)
                if (stealFlashTimer > 0f) stealFlashTimer = (stealFlashTimer - dt).coerceAtLeast(0f)

                respawnTimer -= dt
                if (respawnTimer <= 0f) {
                    respawnTimer = 4.2f
                    if (freeChicks.size < 6) {
                        repeat(2) { spawnCenterChick() }
                    }
                }

                // Natural interactive chickens: idle pecking pauses, gentle walking, startled darting flee
                val chickMaxDist = FARM_ARENA_RADIUS - CHICK_RADIUS * 1.45f
                for (c in freeChicks) {
                    var fleeX = 0f
                    var fleeY = 0f
                    var nearestDanger = 99f
                    var threatened = false
                    for (r in runners) {
                        val dx = c.x - r.x
                        val dy = c.y - r.y
                        val dist = hypot(dx, dy)
                        if (dist in 0.001f..CHICK_FLEE_RADIUS) {
                            threatened = true
                            if (dist < nearestDanger) nearestDanger = dist
                            val urgency = (1f - dist / CHICK_FLEE_RADIUS).coerceIn(0f, 1f)
                            val nx = dx / dist
                            val ny = dy / dist
                            val weave = sin(animTime * 5.8f + c.phase) * 0.34f
                            fleeX += (nx - ny * weave) * (0.4f + urgency * 1.15f)
                            fleeY += (ny + nx * weave) * (0.4f + urgency * 1.15f)
                        }
                    }

                    // Smooth curve away from the circular wooden fence so fleeing chickens never trap themselves
                    val distFromCenter = hypot(c.x, c.y)
                    if (distFromCenter > chickMaxDist * 0.72f && distFromCenter > 0.001f) {
                        val wallUrgency = ((distFromCenter - chickMaxDist * 0.72f) / (chickMaxDist * 0.28f)).coerceIn(0f, 1f)
                        val rx = -c.x / distFromCenter
                        val ry = -c.y / distFromCenter
                        // Add slight tangential curl so they scamper around the curve gracefully
                        fleeX += (rx - ry * 0.45f) * wallUrgency * 1.15f
                        fleeY += (ry + rx * 0.45f) * wallUrgency * 1.15f
                    }

                    var desiredVx = 0f
                    var desiredVy = 0f
                    if (threatened) {
                        c.scaredTimer = 0.55f
                        c.restTimer = 0f
                        val urgency = (1f - nearestDanger / CHICK_FLEE_RADIUS).coerceIn(0.25f, 1f)
                        val fLen = hypot(fleeX, fleeY).coerceAtLeast(0.001f)
                        val targetSpd = CHICK_WALK_SPEED + (CHICK_MAX_FLEE_SPEED - CHICK_WALK_SPEED) * urgency
                        desiredVx = (fleeX / fLen) * targetSpd
                        desiredVy = (fleeY / fLen) * targetSpd
                    } else {
                        if (c.scaredTimer > 0f) c.scaredTimer = (c.scaredTimer - dt).coerceAtLeast(0f)
                        if (c.restTimer > 0f) {
                            c.restTimer = (c.restTimer - dt).coerceAtLeast(0f)
                            desiredVx = 0f
                            desiredVy = 0f
                        } else {
                            c.wanderTimer -= dt
                            if (c.wanderTimer <= 0f) {
                                if (Random.nextFloat() < 0.34f) {
                                    // Brief cute pecking pause
                                    c.restTimer = 0.45f + Random.nextFloat() * 0.85f
                                    c.wanderTimer = 0.8f + Random.nextFloat() * 1.2f
                                } else {
                                    c.wanderTimer = 0.9f + Random.nextFloat() * 1.5f
                                    c.wanderAngle = if (distFromCenter > PEN_RADIUS * 1.25f) {
                                        atan2(-c.y, -c.x) + (Random.nextFloat() - 0.5f) * 1.2f
                                    } else {
                                        Random.nextFloat() * (2f * PI.toFloat())
                                    }
                                }
                            }
                            desiredVx = cos(c.wanderAngle) * CHICK_WALK_SPEED
                            desiredVy = sin(c.wanderAngle) * CHICK_WALK_SPEED
                        }
                    }

                    // Progressive natural acceleration & smooth glide-to-stop
                    val accelRate = if (threatened) 7.5f else 3.8f
                    val blend = (1f - exp(-accelRate * dt)).coerceIn(0f, 1f)
                    c.vx += (desiredVx - c.vx) * blend
                    c.vy += (desiredVy - c.vy) * blend

                    c.x += c.vx * dt
                    c.y += c.vy * dt

                    val curSpd = hypot(c.vx, c.vy)
                    if (curSpd > 0.025f) {
                        val targetAng = atan2(c.vy, c.vx)
                        var diff = targetAng - c.facingAngle
                        while (diff > PI) diff -= (2.0 * PI).toFloat()
                        while (diff < -PI) diff += (2.0 * PI).toFloat()
                        c.facingAngle += diff * (dt * 10f).coerceAtMost(1f)
                        c.stridePhase += curSpd * dt * (if (c.scaredTimer > 0f) 38f else 26f)
                    }

                    // Keep chickens cleanly inside the circular wooden fence with soft bounce
                    val dCenter = hypot(c.x, c.y)
                    if (dCenter > chickMaxDist && dCenter > 0.001f) {
                        val nx = c.x / dCenter
                        val ny = c.y / dCenter
                        c.x = nx * chickMaxDist
                        c.y = ny * chickMaxDist
                        val vn = c.vx * nx + c.vy * ny
                        if (vn > 0f) {
                            c.vx -= 1.6f * vn * nx
                            c.vy -= 1.6f * vn * ny
                        }
                    }
                }

                // Spawn glowing Power-Ups inside the circular farmyard
                powerSpawnTimer -= dt
                if (powerSpawnTimer <= 0f) {
                    powerSpawnTimer = 6.8f + Random.nextFloat() * 3.0f
                    if (powerUps.size < 2) {
                        val a = Random.nextFloat() * PI * 2.0
                        val r = Random.nextFloat() * (FARM_ARENA_RADIUS * 0.62f)
                        val kind = PowerUpType.entries[Random.nextInt(PowerUpType.entries.size)]
                        powerUps.add(FarmPowerUp((cos(a) * r).toFloat(), (sin(a) * r).toFloat(), kind))
                    }
                }

                // Update farmers with realistic walk/run velocity, progressive acceleration & smooth braking
                val runnerMaxDist = FARM_ARENA_RADIUS - RUNNER_RADIUS * 1.08f
                for (r in runners) {
                    if (r.stealShield > 0f) r.stealShield = (r.stealShield - dt).coerceAtLeast(0f)
                    if (r.nestRaidCooldown > 0f) r.nestRaidCooldown = (r.nestRaidCooldown - dt).coerceAtLeast(0f)
                    if (r.speedBoostTimer > 0f) r.speedBoostTimer = (r.speedBoostTimer - dt).coerceAtLeast(0f)

                    if (r.isBot) {
                        r.botTimer -= dt
                        if (r.botTimer <= 0f) {
                            r.botTimer = when (aiDifficulty) {
                                AiDifficulty.EASY -> 0.55f + Random.nextFloat() * 0.35f
                                AiDifficulty.MEDIUM -> 0.24f + Random.nextFloat() * 0.14f
                                AiDifficulty.HARD -> 0.11f + Random.nextFloat() * 0.06f
                            }
                            updateBotTarget(r)
                        }
                        val dx = r.botTargetX - r.x
                        val dy = r.botTargetY - r.y
                        val d = hypot(dx, dy).coerceAtLeast(0.005f)
                        val spdScale = when (aiDifficulty) {
                            AiDifficulty.EASY -> 0.62f
                            AiDifficulty.MEDIUM -> 0.86f
                            AiDifficulty.HARD -> 1.0f
                        }
                        // Slow down slightly as bot arrives at target (realistic deceleration)
                        val arrivalFactor = (d / 0.22f).coerceIn(0.32f, 1f)
                        r.inputX = (dx / d) * spdScale * arrivalFactor
                        r.inputY = (dy / d) * spdScale * arrivalFactor
                    }

                    val inputMag = hypot(r.inputX, r.inputY).coerceIn(0f, 1f)
                    val carryPenalty = if (r.carrying) 0.86f else 1.0f
                    val boostMult = if (r.speedBoostTimer > 0f) 1.38f else 1.0f
                    // Smooth walk -> run speed curve based on how far player drags
                    val targetSpeed = when {
                        inputMag <= 0.04f -> 0f
                        inputMag < 0.55f -> FARMER_WALK_SPEED * (inputMag / 0.55f)
                        else -> FARMER_WALK_SPEED + (FARMER_RUN_SPEED - FARMER_WALK_SPEED) * ((inputMag - 0.55f) / 0.45f)
                    } * carryPenalty * boostMult

                    val dirX = if (inputMag > 0.04f) r.inputX / inputMag else 0f
                    val dirY = if (inputMag > 0.04f) r.inputY / inputMag else 0f
                    val desiredVx = dirX * targetSpeed
                    val desiredVy = dirY * targetSpeed

                    // Realistic inertia: progressive ramp-up on acceleration, gradual grounded braking when stopping
                    val accelRate = if (inputMag > 0.04f) 5.8f else 7.2f
                    val blend = (1f - exp(-accelRate * dt)).coerceIn(0f, 1f)
                    r.vx += (desiredVx - r.vx) * blend
                    r.vy += (desiredVy - r.vy) * blend

                    r.x += r.vx * dt
                    r.y += r.vy * dt

                    // Circular wooden fence boundary clamping
                    val distCenter = hypot(r.x, r.y)
                    if (distCenter > runnerMaxDist && distCenter > 0.001f) {
                        val nx = r.x / distCenter
                        val ny = r.y / distCenter
                        r.x = nx * runnerMaxDist
                        r.y = ny * runnerMaxDist
                        val radialOut = r.vx * nx + r.vy * ny
                        if (radialOut > 0f) {
                            r.vx -= radialOut * nx * 1.15f
                            r.vy -= radialOut * ny * 1.15f
                        }
                    }

                    val moveSpeed = hypot(r.vx, r.vy)
                    if (moveSpeed > 0.03f) {
                        val targetAngle = atan2(r.vy, r.vx)
                        var diff = targetAngle - r.facingAngle
                        while (diff > PI) diff -= (2.0 * PI).toFloat()
                        while (diff < -PI) diff += (2.0 * PI).toFloat()
                        r.facingAngle += diff * (dt * 9.5f).coerceAtMost(1f)
                        r.walkPhase += moveSpeed * dt * 19f
                    }

                    // Subtle dust puffs when running fast or braking hard
                    r.dustTimer -= dt
                    if (r.dustTimer <= 0f && moveSpeed > FARMER_WALK_SPEED * 0.92f) {
                        r.dustTimer = 0.14f
                        feathers.add(
                            FeatherBurst(
                                x = r.x - cos(r.facingAngle) * RUNNER_RADIUS * 0.7f,
                                y = r.y - sin(r.facingAngle) * RUNNER_RADIUS * 0.7f,
                                vx = -r.vx * 0.18f + (Random.nextFloat() - 0.5f) * 0.08f,
                                vy = -r.vy * 0.18f + (Random.nextFloat() - 0.5f) * 0.08f,
                                color = Color(0xFFE7D3A7),
                                life = 0.6f
                            )
                        )
                    }

                    // Pick up free chick
                    if (!r.carrying) {
                        val hitIdx = freeChicks.indexOfFirst {
                            hypot(it.x - r.x, it.y - r.y) < RUNNER_RADIUS + CHICK_RADIUS * 1.35f
                        }
                        if (hitIdx >= 0) {
                            val grabbed = freeChicks.removeAt(hitIdx)
                            r.carrying = true
                            r.stealShield = 0.55f
                            emitFeathers(grabbed.x, grabbed.y, Color(0xFFFFE57F), 8)
                            soundEngine.playCluck()
                            if (r.isBot) updateBotTarget(r)
                        }
                    }

                    // Power-Up pickups
                    for (i in powerUps.lastIndex downTo 0) {
                        val pu = powerUps[i]
                        if (hypot(r.x - pu.x, r.y - pu.y) <= RUNNER_RADIUS + 0.085f) {
                            powerUps.removeAt(i)
                            emitFeathers(pu.x, pu.y, pu.type.glowColor, 14)
                            soundEngine.playPowerUp()
                            when (pu.type) {
                                PowerUpType.SPEED -> r.speedBoostTimer = 4.5f
                                PowerUpType.BONUS_POINTS -> {
                                    r.stashCount += 2
                                    emitFeathers(r.nestX, r.nestY, ArcadeGold, 12)
                                }
                                PowerUpType.SHIELD -> r.stealShield = 6.0f
                            }
                        }
                    }

                    // Deposit carried chick into own nest
                    if (r.carrying && hypot(r.x - r.nestX, r.y - r.nestY) < NEST_RADIUS * 1.05f) {
                        r.carrying = false
                        r.stashCount++
                        emitFeathers(r.nestX, r.nestY, r.id.glowColor, 14)
                        soundEngine.playDeposit()
                        if (r.isBot) updateBotTarget(r)
                    }

                    // Raid rival nest if empty-handed
                    if (!r.carrying && r.nestRaidCooldown <= 0f) {
                        for (rival in runners) {
                            if (rival.id == r.id || rival.stashCount <= 0) continue
                            if (hypot(r.x - rival.nestX, r.y - rival.nestY) < NEST_RADIUS * 0.90f) {
                                rival.stashCount--
                                r.carrying = true
                                r.stealShield = 0.9f
                                r.nestRaidCooldown = 1.4f
                                stealFlashColor = r.id.color
                                stealFlashTimer = 0.65f
                                emitFeathers(rival.nestX, rival.nestY, ChickenAccent, 12)
                                soundEngine.playSteal()
                                if (r.isBot) updateBotTarget(r)
                                break
                            }
                        }
                    }
                }

                // Player-to-player bump & steal
                for (i in 0 until runners.size) {
                    val a = runners[i]
                    for (j in i + 1 until runners.size) {
                        val b = runners[j]
                        val dx = b.x - a.x
                        val dy = b.y - a.y
                        val dist = hypot(dx, dy)
                        val minDist = RUNNER_RADIUS * 2.02f
                        if (dist in 0.0001f..minDist) {
                            val nx = dx / dist
                            val ny = dy / dist
                            val overlap = (minDist - dist) * 0.5f
                            a.x -= nx * overlap
                            a.y -= ny * overlap
                            b.x += nx * overlap
                            b.y += ny * overlap
                            a.vx -= nx * 0.42f
                            a.vy -= ny * 0.42f
                            b.vx += nx * 0.42f
                            b.vy += ny * 0.42f

                            if (a.carrying && !b.carrying && a.stealShield <= 0f) {
                                a.carrying = false
                                b.carrying = true
                                b.stealShield = 1.0f
                                a.stealShield = 0.7f
                                stealFlashColor = b.id.color
                                stealFlashTimer = 0.65f
                                emitFeathers((a.x + b.x) / 2f, (a.y + b.y) / 2f, Color(0xFFFFE57F), 12)
                                soundEngine.playSteal()
                            } else if (b.carrying && !a.carrying && b.stealShield <= 0f) {
                                b.carrying = false
                                a.carrying = true
                                a.stealShield = 1.0f
                                b.stealShield = 0.7f
                                stealFlashColor = a.id.color
                                stealFlashTimer = 0.65f
                                emitFeathers((a.x + b.x) / 2f, (a.y + b.y) / 2f, Color(0xFFFFE57F), 12)
                                soundEngine.playSteal()
                            } else {
                                soundEngine.playBump()
                            }
                        }
                    }
                }

                // Update feathers & footstep dust
                for (i in feathers.lastIndex downTo 0) {
                    val f = feathers[i]
                    val next = f.life - dt * 2.2f
                    if (next <= 0f) feathers.removeAt(i)
                    else feathers[i] = f.copy(x = f.x + f.vx * dt, y = f.y + f.vy * dt, life = next)
                }

                if (timeLeft <= 0f) {
                    finished = true
                }
                frameTick++
            }
        }

        if (disposed || !isActive) return@LaunchedEffect
        soundEngine.stopAll()
        delay(280)
        if (disposed || !isActive) return@LaunchedEffect

        val sorted = runners.sortedByDescending { it.stashCount }
        val topCount = sorted.firstOrNull()?.stashCount ?: 0
        val winners = sorted.filter { it.stashCount == topCount }.map { it.id }
        val entries = sorted.map { r ->
            PlayerScoreEntry(
                id = r.id,
                isBot = r.isBot,
                score = r.stashCount,
                isWinner = r.id in winners,
                survived = r.id in winners,
                metricText = "${r.stashCount} 🐔"
            )
        }
        onRoundFinished(RoundResult(GameType.CHICKEN_STEAL, winners, entries))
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { screenSize = it }
            .pointerInput(playerCount, countdown, finished) {
                if (countdown >= 0 || finished) return@pointerInput
                val activeDrags = mutableMapOf<PointerId, ChickenDrag>()
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { change ->
                            if (change.pressed && !change.previousPressed) {
                                val owner = resolveDragOwner(change.position)
                                activeDrags[change.id] = ChickenDrag(owner, change.position)
                            } else if (change.pressed) {
                                val drag = activeDrags[change.id] ?: return@forEach
                                val dx = change.position.x - drag.origin.x
                                val dy = change.position.y - drag.origin.y
                                val dist = hypot(dx, dy)
                                val runner = runners.firstOrNull { it.id == drag.owner }
                                if (runner != null && dist > 6f) {
                                    val strength = (dist / 64f).coerceIn(0f, 1f)
                                    runner.inputX = (dx / dist) * strength
                                    runner.inputY = (dy / dist) * strength
                                    if (dist > 88f) {
                                        activeDrags[change.id] = ChickenDrag(
                                            owner = drag.owner,
                                            origin = Offset(
                                                change.position.x - (dx / dist) * 66f,
                                                change.position.y - (dy / dist) * 66f
                                            )
                                        )
                                    }
                                } else if (runner != null) {
                                    runner.inputX = 0f
                                    runner.inputY = 0f
                                }
                                change.consume()
                            } else {
                                val drag = activeDrags.remove(change.id)
                                if (drag != null) {
                                    runners.firstOrNull { it.id == drag.owner }?.let {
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
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Portrait HUD Row 1: utility bar + timer pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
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
                    color = if (timeLeft <= 8f) ArcadeDanger.copy(alpha = 0.25f) else cs.surface,
                    border = BorderStroke(1.5.dp, if (timeLeft <= 8f) ArcadeDanger else ChickenAccent)
                ) {
                    Text(
                        text = "⏱ ${timeLeft.roundToInt()}s",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (timeLeft <= 8f) ArcadeDanger else cs.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            // Portrait HUD Row 2: player score chips cleanly across full width
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                runners.forEach { r ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = r.id.darkColor.copy(alpha = 0.88f),
                        border = BorderStroke(1.3.dp, r.id.color),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(r.id.color)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text(
                                text = "${s.playerDisplayName(r.id, customNames)} 🐔 ${r.stashCount}",
                                style = MaterialTheme.typography.labelMedium,
                                color = ArcadeTextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Enlarged circular farmyard arena: fills maximum available square with zero clipping or overlap
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val arenaSide = minOf(maxWidth, maxHeight)
                Canvas(
                    modifier = Modifier
                        .size(arenaSide)
                        .padding(4.dp)
                ) {
                    if (readTick < 0L || size.minDimension <= 4f) return@Canvas
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val scale = size.minDimension / 2f

                    drawFarmArena(
                        arenaRadius = FARM_ARENA_RADIUS,
                        penRadius = PEN_RADIUS,
                        timeSec = animTime
                    )

                    // Corner Hay Nests seated along the inner perimeter of the circular farmyard
                    val nestR = (NEST_RADIUS * scale).coerceAtLeast(16f)
                    for (r in runners) {
                        val nc = Offset(center.x + r.nestX * scale, center.y + r.nestY * scale)
                        drawCornerHayNest(
                            center = nc,
                            radius = nestR,
                            ownerColor = r.id.color
                        )
                        val showCount = r.stashCount.coerceAtMost(6)
                        for (k in 0 until showCount) {
                            val a = k * (PI * 2.0 / 6.0)
                            val cx = nc.x + (cos(a) * nestR * 0.46f).toFloat()
                            val cy = nc.y + (sin(a) * nestR * 0.46f).toFloat()
                            drawChicken(
                                center = Offset(cx, cy),
                                radius = (nestR * 0.23f).coerceAtLeast(5.5f),
                                bobOffset = sin(animTime * 4f + k) * 1.1.dp.toPx(),
                                goldenTint = false
                            )
                        }
                    }

                    // Free bouncing fluffy chickens facing their movement direction
                    val chickR = (CHICK_RADIUS * scale).coerceAtLeast(7f)
                    for (c in freeChicks) {
                        val isScared = c.scaredTimer > 0f
                        val spd = hypot(c.vx, c.vy)
                        val bobFreq = if (isScared) 15f else if (spd > 0.04f) 7f else 2.2f
                        val bobAmp = if (isScared) 3.8.dp.toPx() else if (spd > 0.04f) 2.2.dp.toPx() else 0.8.dp.toPx()
                        val bob = sin(animTime * bobFreq + c.phase) * bobAmp
                        val pos = Offset(center.x + c.x * scale, center.y + c.y * scale)
                        if (isScared) {
                            drawCircle(
                                color = Color(0x50FFF59D),
                                radius = chickR * 1.45f,
                                center = pos
                            )
                        }
                        drawChicken(
                            center = pos,
                            radius = chickR,
                            bobOffset = bob,
                            goldenTint = false,
                            facingAngleRad = c.facingAngle,
                            scared = isScared,
                            stridePhase = c.stridePhase
                        )
                    }

                    // Power-Up orbs inside the circle
                    for (pu in powerUps) {
                        drawPowerUpOrb(
                            center = Offset(center.x + pu.x * scale, center.y + pu.y * scale),
                            radius = (scale * 0.082f).coerceAtLeast(10f),
                            type = pu.type,
                            timeSec = animTime
                        )
                    }

                    // Farmers with realistic walk/run stride cycle
                    val runR = (RUNNER_RADIUS * scale).coerceAtLeast(12f)
                    for (r in runners) {
                        val fc = Offset(center.x + r.x * scale, center.y + r.y * scale)
                        val spdRatio = (hypot(r.vx, r.vy) / FARMER_RUN_SPEED).coerceIn(0f, 1.3f)
                        if (r.speedBoostTimer > 0f) {
                            drawSpeedAura(fc, runR * 1.32f, animTime)
                        }
                        if (r.stealShield > 1.2f) {
                            drawShieldRing(fc, runR * 1.38f, animTime)
                        }
                        drawFarmerAvatar(
                            center = fc,
                            radius = runR,
                            facingAngleRad = r.facingAngle,
                            playerId = r.id,
                            carrying = r.carrying,
                            timeSec = animTime,
                            walkPhase = r.walkPhase,
                            speedRatio = spdRatio
                        )
                    }

                    // Feather bursts & sprint dust
                    for (f in feathers) {
                        drawCircle(
                            color = f.color.copy(alpha = f.life.coerceIn(0f, 1f)),
                            radius = (4.5.dp.toPx() * f.life).coerceAtLeast(1f),
                            center = Offset(center.x + f.x * scale, center.y + f.y * scale)
                        )
                    }
                }

                if (stealFlashTimer > 0f) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = ArcadeBgDeep.copy(alpha = 0.85f),
                        border = BorderStroke(2.dp, stealFlashColor),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        Text(
                            text = "⚡ ${s.chickenStealBanner}",
                            style = MaterialTheme.typography.titleMedium,
                            color = stealFlashColor,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Text(
                text = s.chickenHint,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
                maxLines = 1
            )
        }

        if (countdown >= 0) {
            CountdownOverlay(value = countdown, accentColor = ChickenAccent)
        }
    }
}
