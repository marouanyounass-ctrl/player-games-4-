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
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private const val CHICKEN_DURATION_SEC = 40f
private const val PEN_RADIUS = 0.165f
private const val NEST_RADIUS = 0.115f
private const val RUNNER_RADIUS = 0.044f
private const val INITIAL_CHICKS = 12

private const val CHICK_FLEE_RADIUS = 0.22f
private const val CHICK_MAX_FLEE_SPEED = 0.22f
private const val CHICK_WANDER_SPEED = 0.065f
private const val CHICK_BOUNDS_MIN = 0.16f
private const val CHICK_BOUNDS_MAX = 0.84f

private data class FreeChicken(
    var x: Float,
    var y: Float,
    val phase: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var wanderAngle: Float = Random.nextFloat() * 6.283f,
    var wanderTimer: Float = 0.6f + Random.nextFloat() * 1.4f,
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
    var botTargetX: Float = 0.5f,
    var botTargetY: Float = 0.5f,
    var botTimer: Float = 0.25f,
    var facingAngle: Float = 0f,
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
            val (nx, ny) = when (p.id) {
                PlayerId.RED -> 0.16f to 0.86f
                PlayerId.BLUE -> 0.84f to 0.14f
                PlayerId.GREEN -> 0.16f to 0.14f
                PlayerId.YELLOW -> 0.84f to 0.86f
            }
            ChickenRunner(
                id = p.id,
                isBot = p.isBot,
                nestX = nx,
                nestY = ny,
                x = nx,
                y = ny,
                facingAngle = atan2(0.5f - ny, 0.5f - nx)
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
        val r = Random.nextFloat() * (PEN_RADIUS * 0.78f)
        freeChicks.add(
            FreeChicken(
                x = (0.5 + cos(a) * r).toFloat(),
                y = (0.5 + sin(a) * r).toFloat(),
                phase = Random.nextFloat() * 6.28f
            )
        )
    }

    fun emitFeathers(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            val a = Random.nextFloat() * PI * 2.0
            val sp = 0.14f + Random.nextFloat() * 0.28f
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

    fun updateBotTarget(bot: ChickenRunner) {
        if (bot.carrying) {
            // Sprint back home to deposit!
            bot.botTargetX = bot.nestX
            bot.botTargetY = bot.nestY
            return
        }

        // On Hard (or opportunistically on Medium), try stealing from a nearby carrier
        val stealRange = when (aiDifficulty) {
            AiDifficulty.EASY -> 0.0f
            AiDifficulty.MEDIUM -> 0.24f
            AiDifficulty.HARD -> 0.45f
        }
        val carrier = if (stealRange > 0f) {
            runners.filter { it.id != bot.id && it.carrying && it.stealShield <= 0f }
                .minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
                ?.takeIf { hypot(it.x - bot.x, it.y - bot.y) < stealRange }
        } else null

        if (carrier != null && (aiDifficulty == AiDifficulty.HARD || Random.nextFloat() < 0.45f)) {
            bot.botTargetX = carrier.x
            bot.botTargetY = carrier.y
            return
        }

        // Otherwise grab closest free chick in center pen
        val nearestChick = freeChicks.minByOrNull { hypot(it.x - bot.x, it.y - bot.y) }
        if (nearestChick != null) {
            bot.botTargetX = nearestChick.x
            bot.botTargetY = nearestChick.y
            return
        }

        // If pen empty, raid richest rival nest!
        val richestNest = runners.filter { it.id != bot.id && it.stashCount > 0 }
            .maxByOrNull { it.stashCount }
        if (richestNest != null) {
            bot.botTargetX = richestNest.nestX
            bot.botTargetY = richestNest.nestY
        } else {
            bot.botTargetX = 0.5f
            bot.botTargetY = 0.5f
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
        var powerSpawnTimer = 5.5f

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

                // Periodically hatch bonus chicks so the pen stays lively
                respawnTimer -= dt
                if (respawnTimer <= 0f) {
                    respawnTimer = 4.2f
                    if (freeChicks.size < 6) {
                        repeat(2) { spawnCenterChick() }
                    }
                }

                // Natural interactive fleeing & wandering behavior for loose chickens
                for (c in freeChicks) {
                    var fleeX = 0f
                    var fleeY = 0f
                    var threatened = false
                    for (r in runners) {
                        val dx = c.x - r.x
                        val dy = c.y - r.y
                        val dist = hypot(dx, dy)
                        if (dist in 0.001f..CHICK_FLEE_RADIUS) {
                            threatened = true
                            val urgency = (1f - dist / CHICK_FLEE_RADIUS).coerceIn(0f, 1f)
                            val nx = dx / dist
                            val ny = dy / dist
                            // Subtle playful weave so chickens dodge organically rather than straight lines
                            val weave = sin(animTime * 6.5f + c.phase) * 0.28f
                            fleeX += (nx - ny * weave) * (0.45f + urgency * 0.95f)
                            fleeY += (ny + nx * weave) * (0.45f + urgency * 0.95f)
                        }
                    }

                    if (threatened) {
                        c.scaredTimer = 0.45f
                        val fLen = hypot(fleeX, fleeY).coerceAtLeast(0.001f)
                        val fx = fleeX / fLen
                        val fy = fleeY / fLen
                        c.vx += fx * 0.95f * dt
                        c.vy += fy * 0.95f * dt
                    } else {
                        if (c.scaredTimer > 0f) c.scaredTimer = (c.scaredTimer - dt).coerceAtLeast(0f)
                        c.wanderTimer -= dt
                        if (c.wanderTimer <= 0f) {
                            c.wanderTimer = 0.8f + Random.nextFloat() * 1.4f
                            // Bias gently back toward center pen when idle
                            val toCenterX = 0.5f - c.x
                            val toCenterY = 0.5f - c.y
                            c.wanderAngle = if (hypot(toCenterX, toCenterY) > PEN_RADIUS * 0.9f) {
                                atan2(toCenterY, toCenterX) + (Random.nextFloat() - 0.5f) * 1.1f
                            } else {
                                Random.nextFloat() * (2f * PI.toFloat())
                            }
                        }
                        c.vx += cos(c.wanderAngle) * CHICK_WANDER_SPEED * 2.2f * dt
                        c.vy += sin(c.wanderAngle) * CHICK_WANDER_SPEED * 2.2f * dt
                    }

                    // Gentle pull back toward center if pushed too far out into corner nests
                    val distCenter = hypot(c.x - 0.5f, c.y - 0.5f)
                    if (distCenter > 0.30f) {
                        val pull = ((distCenter - 0.30f) * 2.6f).coerceAtMost(1.0f)
                        c.vx += ((0.5f - c.x) / distCenter) * pull * dt
                        c.vy += ((0.5f - c.y) / distCenter) * pull * dt
                    }

                    // Balanced damping & speed cap so chasing feels playful and achievable
                    val cDamp = (1f - 3.8f * dt).coerceIn(0.6f, 0.98f)
                    c.vx *= cDamp
                    c.vy *= cDamp
                    val maxSpd = if (c.scaredTimer > 0f) CHICK_MAX_FLEE_SPEED else CHICK_WANDER_SPEED
                    val curSpd = hypot(c.vx, c.vy)
                    if (curSpd > maxSpd) {
                        val scale = maxSpd / curSpd
                        c.vx *= scale
                        c.vy *= scale
                    }

                    c.x += c.vx * dt
                    c.y += c.vy * dt
                    // Soft bounce off farmyard boundaries so chickens never get trapped
                    if (c.x < CHICK_BOUNDS_MIN) {
                        c.x = CHICK_BOUNDS_MIN
                        c.vx = kotlin.math.abs(c.vx) * 0.7f
                    } else if (c.x > CHICK_BOUNDS_MAX) {
                        c.x = CHICK_BOUNDS_MAX
                        c.vx = -kotlin.math.abs(c.vx) * 0.7f
                    }
                    if (c.y < CHICK_BOUNDS_MIN) {
                        c.y = CHICK_BOUNDS_MIN
                        c.vy = kotlin.math.abs(c.vy) * 0.7f
                    } else if (c.y > CHICK_BOUNDS_MAX) {
                        c.y = CHICK_BOUNDS_MAX
                        c.vy = -kotlin.math.abs(c.vy) * 0.7f
                    }
                }

                // Spawn glowing Power-Ups across the rural pasture
                powerSpawnTimer -= dt
                if (powerSpawnTimer <= 0f) {
                    powerSpawnTimer = 6.5f + Random.nextFloat() * 3.0f
                    if (powerUps.size < 2) {
                        val px = 0.20f + Random.nextFloat() * 0.60f
                        val py = 0.20f + Random.nextFloat() * 0.60f
                        val kind = PowerUpType.entries[Random.nextInt(PowerUpType.entries.size)]
                        powerUps.add(FarmPowerUp(px, py, kind))
                    }
                }

                // Update runners (AI + physics)
                for (r in runners) {
                    if (r.stealShield > 0f) r.stealShield = (r.stealShield - dt).coerceAtLeast(0f)
                    if (r.nestRaidCooldown > 0f) r.nestRaidCooldown = (r.nestRaidCooldown - dt).coerceAtLeast(0f)
                    if (r.speedBoostTimer > 0f) r.speedBoostTimer = (r.speedBoostTimer - dt).coerceAtLeast(0f)

                    if (r.isBot) {
                        r.botTimer -= dt
                        if (r.botTimer <= 0f) {
                            r.botTimer = when (aiDifficulty) {
                                AiDifficulty.EASY -> 0.55f + Random.nextFloat() * 0.35f
                                AiDifficulty.MEDIUM -> 0.25f + Random.nextFloat() * 0.15f
                                AiDifficulty.HARD -> 0.11f + Random.nextFloat() * 0.06f
                            }
                            updateBotTarget(r)
                        }
                        val dx = r.botTargetX - r.x
                        val dy = r.botTargetY - r.y
                        val d = hypot(dx, dy).coerceAtLeast(0.005f)
                        val spdScale = when (aiDifficulty) {
                            AiDifficulty.EASY -> 0.68f
                            AiDifficulty.MEDIUM -> 0.94f
                            AiDifficulty.HARD -> 1.15f
                        }
                        r.inputX = (dx / d) * spdScale
                        r.inputY = (dy / d) * spdScale
                    }

                    // Carrying slightly slows runner; Speed Power-Up grants +45% sprint!
                    val carryPenalty = if (r.carrying) 0.88f else 1.0f
                    val speedMult = if (r.speedBoostTimer > 0f) 1.45f else 1.0f
                    val accel = 2.65f * carryPenalty * speedMult
                    r.vx += r.inputX * accel * dt
                    r.vy += r.inputY * accel * dt
                    val damp = (1f - 5.2f * dt).coerceIn(0.6f, 0.99f)
                    r.vx *= damp
                    r.vy *= damp
                    r.x = (r.x + r.vx * dt).coerceIn(RUNNER_RADIUS, 1f - RUNNER_RADIUS)
                    r.y = (r.y + r.vy * dt).coerceIn(RUNNER_RADIUS, 1f - RUNNER_RADIUS)

                    val moveSpeed = hypot(r.vx, r.vy)
                    if (moveSpeed > 0.04f) {
                        val targetAngle = atan2(r.vy, r.vx)
                        var diff = targetAngle - r.facingAngle
                        while (diff > PI) diff -= (2.0 * PI).toFloat()
                        while (diff < -PI) diff += (2.0 * PI).toFloat()
                        r.facingAngle += diff * (dt * 12f).coerceAtMost(1f)
                    }

                    // Pick up free chick from center pen
                    if (!r.carrying) {
                        val hitIdx = freeChicks.indexOfFirst {
                            hypot(it.x - r.x, it.y - r.y) < RUNNER_RADIUS + 0.055f
                        }
                        if (hitIdx >= 0) {
                            val grabbed = freeChicks.removeAt(hitIdx)
                            r.carrying = true
                            r.stealShield = 0.5f
                            emitFeathers(grabbed.x, grabbed.y, Color(0xFFFFE57F), 7)
                            soundEngine.playCluck()
                            if (r.isBot) updateBotTarget(r)
                        }
                    }

                    // Power-Up pickups across the farmyard
                    for (i in powerUps.lastIndex downTo 0) {
                        val pu = powerUps[i]
                        if (hypot(r.x - pu.x, r.y - pu.y) <= RUNNER_RADIUS + 0.055f) {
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

                    // Deposit carried chick into own nest!
                    if (r.carrying && hypot(r.x - r.nestX, r.y - r.nestY) < NEST_RADIUS * 0.95f) {
                        r.carrying = false
                        r.stashCount++
                        emitFeathers(r.nestX, r.nestY, r.id.glowColor, 14)
                        soundEngine.playDeposit()
                        if (r.isBot) updateBotTarget(r)
                    }

                    // Raid rival nest if empty-handed & rival has chicks
                    if (!r.carrying && r.nestRaidCooldown <= 0f) {
                        for (rival in runners) {
                            if (rival.id == r.id || rival.stashCount <= 0) continue
                            if (hypot(r.x - rival.nestX, r.y - rival.nestY) < NEST_RADIUS * 0.85f) {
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

                // Player-to-player bump & live mid-field Chicken Steal!
                for (i in 0 until runners.size) {
                    val a = runners[i]
                    for (j in i + 1 until runners.size) {
                        val b = runners[j]
                        val dx = b.x - a.x
                        val dy = b.y - a.y
                        val dist = hypot(dx, dy)
                        val minDist = RUNNER_RADIUS * 2.05f
                        if (dist in 0.0001f..minDist) {
                            val nx = dx / dist
                            val ny = dy / dist
                            val overlap = (minDist - dist) * 0.5f
                            a.x -= nx * overlap
                            a.y -= ny * overlap
                            b.x += nx * overlap
                            b.y += ny * overlap
                            a.vx -= nx * 0.55f
                            a.vy -= ny * 0.55f
                            b.vx += nx * 0.55f
                            b.vy += ny * 0.55f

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

                // Update feathers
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
                                    val strength = (dist / 66f).coerceIn(0f, 1f)
                                    runner.inputX = (dx / dist) * strength
                                    runner.inputY = (dy / dist) * strength
                                    if (dist > 90f) {
                                        activeDrags[change.id] = ChickenDrag(
                                            owner = drag.owner,
                                            origin = Offset(
                                                change.position.x - (dx / dist) * 68f,
                                                change.position.y - (dy / dist) * 68f
                                            )
                                        )
                                    }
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
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Top bar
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
                    color = if (timeLeft <= 8f) ArcadeDanger.copy(alpha = 0.25f) else cs.surface,
                    border = BorderStroke(1.5.dp, if (timeLeft <= 8f) ArcadeDanger else ChickenAccent)
                ) {
                    Text(
                        text = "⏱ ${timeLeft.roundToInt()}s",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (timeLeft <= 8f) ArcadeDanger else cs.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            // Live Stash Counts with custom player names
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                runners.forEach { r ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = r.id.darkColor.copy(alpha = 0.85f),
                        border = BorderStroke(1.5.dp, r.id.color),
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
                                        .background(r.id.color)
                                )
                                Text(
                                    text = s.playerDisplayName(r.id, customNames),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArcadeTextPrimary.copy(alpha = 0.9f),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = "🐔 ${r.stashCount}",
                                style = MaterialTheme.typography.titleMedium,
                                color = ArcadeTextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Farmyard Arena
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF7B6D3D))
                    .border(3.dp, Color(0xFF9E6E42), RoundedCornerShape(24.dp))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (readTick < 0L || size.minDimension <= 4f) return@Canvas
                    val w = size.width
                    val h = size.height
                    val sMin = size.minDimension

                    // Warm rural countryside pasture (بادية ريفية) with woven-straw center nest
                    drawFarmArena(penRadiusNorm = PEN_RADIUS, timeSec = animTime)

                    // Subtle drag zone dividers
                    if (playerCount >= 2) {
                        drawLine(Color(0x285B4324), Offset(0f, h / 2f), Offset(w, h / 2f), 1.5.dp.toPx())
                    }
                    if (playerCount >= 3) {
                        val startY = if (playerCount == 3) h / 2f else 0f
                        drawLine(Color(0x285B4324), Offset(w / 2f, startY), Offset(w / 2f, h), 1.5.dp.toPx())
                    }

                    // Player Corner Hay Nests / Stashes
                    val nestR = (NEST_RADIUS * sMin).coerceAtLeast(18f)
                    for (r in runners) {
                        val nx = r.nestX * w
                        val ny = r.nestY * h
                        drawCornerHayNest(
                            center = Offset(nx, ny),
                            radius = nestR,
                            ownerColor = r.id.color
                        )
                        // Mini fluffy chickens sitting safely in stash (up to 6 drawn visually)
                        val showCount = r.stashCount.coerceAtMost(6)
                        for (k in 0 until showCount) {
                            val a = k * (PI * 2.0 / 6.0)
                            val cx = nx + (cos(a) * nestR * 0.48f).toFloat()
                            val cy = ny + (sin(a) * nestR * 0.48f).toFloat()
                            drawChicken(
                                center = Offset(cx, cy),
                                radius = (nestR * 0.22f).coerceAtLeast(6f),
                                bobOffset = sin(animTime * 4f + k) * 1.2.dp.toPx(),
                                goldenTint = false
                            )
                        }
                    }

                    // Free bouncing fluffy chickens inside the pasture (hop faster when fleeing!)
                    val chickR = (sMin * 0.025f).coerceAtLeast(7.5f)
                    for (c in freeChicks) {
                        val isScared = c.scaredTimer > 0f
                        val bobFreq = if (isScared) 14f else 5f
                        val bobAmp = if (isScared) 4.4.dp.toPx() else 2.8.dp.toPx()
                        val bob = sin(animTime * bobFreq + c.phase) * bobAmp
                        val center = Offset(c.x * w, c.y * h)
                        if (isScared) {
                            drawCircle(
                                color = Color(0x55FFF59D),
                                radius = chickR * 1.45f,
                                center = center
                            )
                        }
                        drawChicken(
                            center = center,
                            radius = chickR,
                            bobOffset = bob,
                            goldenTint = false
                        )
                    }

                    // Glowing Power-Up orbs across the farmyard pasture
                    for (pu in powerUps) {
                        drawPowerUpOrb(
                            center = Offset(pu.x * w, pu.y * h),
                            radius = (sMin * 0.044f).coerceAtLeast(11f),
                            type = pu.type,
                            timeSec = animTime
                        )
                    }

                    // Expressive top-down farmer characters with straw sun hats & carried golden chick
                    val runR = (RUNNER_RADIUS * sMin).coerceAtLeast(13f)
                    for (r in runners) {
                        val fc = Offset(r.x * w, r.y * h)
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
                            timeSec = animTime
                        )
                    }

                    // Feather bursts
                    for (f in feathers) {
                        drawCircle(
                            color = f.color.copy(alpha = f.life.coerceIn(0f, 1f)),
                            radius = (5.dp.toPx() * f.life).coerceAtLeast(1f),
                            center = Offset(f.x * w, f.y * h)
                        )
                    }
                }

                // Steal flash badge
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
                maxLines = 2
            )
        }

        if (countdown >= 0) {
            CountdownOverlay(value = countdown, accentColor = ChickenAccent)
        }
    }
}
