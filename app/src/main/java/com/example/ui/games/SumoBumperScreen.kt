package com.example.ui.games

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.audio.SoundEngine
import com.example.model.AiDifficulty
import com.example.model.GameType
import com.example.model.LocalStrings
import com.example.model.PlayerId
import com.example.model.PlayerScoreEntry
import com.example.model.RoundResult
import com.example.model.SumoStyle
import com.example.model.buildParticipants
import com.example.model.defaultSumoStyles
import com.example.ui.components.ArcadeBackdrop
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.InGameUtilityBar
import com.example.ui.components.PlayerCornerJoystick
import com.example.ui.components.PowerUpType
import com.example.ui.components.drawPowerUpOrb
import com.example.ui.components.drawShieldRing
import com.example.ui.components.drawSpeedAura
import com.example.ui.components.drawSumoDohyo
import com.example.ui.components.drawSumoWrestler
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

private const val BALL_RADIUS = 0.12f
private const val INITIAL_ARENA_RADIUS = 0.98f
private const val MIN_ARENA_RADIUS = 0.68f
private const val DASH_COOLDOWN_SEC = 2.6f
private const val MAX_WRESTLER_SPEED = 1.35f

private class SumoBall(
    val id: PlayerId,
    val isBot: Boolean,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var inputX: Float = 0f,
    var inputY: Float = 0f,
    var facingAngle: Float = 0f,
    var dustTimer: Float = 0f,
    var alive: Boolean = true,
    var dashCooldown: Float = 0f,
    var dashActiveTime: Float = 0f,
    var knockouts: Int = 0,
    var lastHitBy: PlayerId? = null,
    var survivedTime: Float = 0f,
    var speedBoostTimer: Float = 0f,
    var shieldTimer: Float = 0f,
    var powerSurgeTimer: Float = 0f
)

private data class SumoPowerUp(
    val x: Float,
    val y: Float,
    val type: PowerUpType
)

private data class Spark(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val life: Float
)

@Composable
fun SumoBumperScreen(
    playerCount: Int,
    aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    sumoStyles: Map<PlayerId, SumoStyle> = defaultSumoStyles(),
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
    val defaultStyles = remember { defaultSumoStyles() }
    fun styleFor(id: PlayerId): SumoStyle = sumoStyles[id] ?: defaultStyles.getValue(id)

    val participants = remember(playerCount) { buildParticipants(playerCount) }
    val balls = remember(playerCount) {
        participants.mapIndexed { idx, p ->
            val angle = when (participants.size) {
                2 -> if (idx == 0) Math.PI / 2 else -Math.PI / 2
                3 -> Math.PI / 2 + idx * (2 * Math.PI / 3)
                else -> Math.PI / 4 + idx * (Math.PI / 2)
            }
            val sx = (cos(angle) * 0.44).toFloat()
            val sy = (sin(angle) * 0.44).toFloat()
            SumoBall(
                id = p.id,
                isBot = p.isBot,
                x = sx,
                y = sy,
                facingAngle = atan2(-sy, -sx)
            )
        }
    }

    val sparks = remember { mutableStateListOf<Spark>() }
    val powerUps = remember { mutableStateListOf<SumoPowerUp>() }
    val pairBumpCooldown = remember { mutableMapOf<Int, Float>() }
    var arenaRadius by remember { mutableFloatStateOf(INITIAL_ARENA_RADIUS) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var countdown by remember { mutableIntStateOf(3) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var finished by remember { mutableStateOf(false) }
    var disposed by remember { mutableStateOf(false) }

    // Immediately halt all audio and physics loop on exit/navigation
    DisposableEffect(Unit) {
        onDispose {
            disposed = true
            finished = true
            balls.forEach {
                it.inputX = 0f
                it.inputY = 0f
                it.vx = 0f
                it.vy = 0f
            }
            sparks.clear()
            soundEngine.stopAll()
        }
    }

    fun spawnSparks(x: Float, y: Float, color: Color, count: Int) {
        repeat(count) {
            val a = Random.nextFloat() * (Math.PI * 2.0)
            val spd = 0.5f + Random.nextFloat() * 1.4f
            sparks.add(
                Spark(x, y, (cos(a) * spd).toFloat(), (sin(a) * spd).toFloat(), color, 1f)
            )
        }
    }

    fun triggerDash(id: PlayerId) {
        if (disposed || finished || countdown >= 0) return
        val b = balls.firstOrNull { it.id == id } ?: return
        if (!b.alive || b.dashCooldown > 0f) return
        val len = hypot(b.inputX, b.inputY)
        val dx: Float
        val dy: Float
        if (len > 0.15f) {
            dx = b.inputX / len
            dy = b.inputY / len
        } else {
            val vLen = hypot(b.vx, b.vy)
            if (vLen > 0.05f) {
                dx = b.vx / vLen
                dy = b.vy / vLen
            } else {
                val cLen = hypot(b.x, b.y).coerceAtLeast(0.01f)
                dx = -b.x / cLen
                dy = -b.y / cLen
            }
        }
        b.vx += dx * 1.22f
        b.vy += dy * 1.22f
        b.facingAngle = atan2(dy, dx)
        b.dashCooldown = DASH_COOLDOWN_SEC
        b.dashActiveTime = 0.28f
        spawnSparks(b.x, b.y, styleFor(b.id).color.glowColor, 10)
        soundEngine.playDash()
    }

    LaunchedEffect(Unit) {
        frameTick++
        for (c in 3 downTo 1) {
            if (disposed || !isActive) return@LaunchedEffect
            countdown = c
            soundEngine.playCountdownTick()
            delay(650)
        }
        if (disposed || !isActive) return@LaunchedEffect
        countdown = 0
        soundEngine.playGo()
        delay(300)
        countdown = -1

        var elapsed = 0f
        var lastNanos = 0L
        var powerSpawnTimer = 5.0f

        while (!finished && !disposed && isActive) {
            withFrameNanos { nanos ->
                if (finished || disposed) return@withFrameNanos
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos
                elapsed += dt
                animTime = elapsed

                // Decrement per-pair collision sound cooldowns
                if (pairBumpCooldown.isNotEmpty()) {
                    val keys = pairBumpCooldown.keys.toList()
                    for (k in keys) {
                        val next = (pairBumpCooldown[k] ?: 0f) - dt
                        if (next <= 0f) pairBumpCooldown.remove(k)
                        else pairBumpCooldown[k] = next
                    }
                }

                // Very gentle shrinking ring (0.98 -> 0.68 over ~71s) for balanced tense duels
                arenaRadius = (INITIAL_ARENA_RADIUS - elapsed * 0.0042f).coerceAtLeast(MIN_ARENA_RADIUS)

                // Spawn glowing Power-Ups inside the safe dohyo area
                powerSpawnTimer -= dt
                if (powerSpawnTimer <= 0f) {
                    powerSpawnTimer = 6.8f + Random.nextFloat() * 3.0f
                    if (powerUps.size < 2) {
                        val a = Random.nextFloat() * PI * 2.0
                        val rad = Random.nextFloat() * (arenaRadius * 0.56f)
                        val px = (cos(a) * rad).toFloat()
                        val py = (sin(a) * rad).toFloat()
                        val kind = PowerUpType.entries[Random.nextInt(PowerUpType.entries.size)]
                        powerUps.add(SumoPowerUp(px, py, kind))
                    }
                }

                // AI bot steering + physics integration
                for (b in balls) {
                    if (!b.alive) continue
                    b.survivedTime = elapsed
                    if (b.dashCooldown > 0f) b.dashCooldown = (b.dashCooldown - dt).coerceAtLeast(0f)
                    if (b.dashActiveTime > 0f) b.dashActiveTime = (b.dashActiveTime - dt).coerceAtLeast(0f)
                    if (b.speedBoostTimer > 0f) b.speedBoostTimer = (b.speedBoostTimer - dt).coerceAtLeast(0f)
                    if (b.shieldTimer > 0f) b.shieldTimer = (b.shieldTimer - dt).coerceAtLeast(0f)
                    if (b.powerSurgeTimer > 0f) b.powerSurgeTimer = (b.powerSurgeTimer - dt).coerceAtLeast(0f)

                    if (b.isBot) {
                        val distCenter = hypot(b.x, b.y)
                        val target = balls.filter { it.alive && it.id != b.id }
                            .minByOrNull { hypot(it.x - b.x, it.y - b.y) }
                        val safeEdge = when (aiDifficulty) {
                            AiDifficulty.EASY -> 0.80f
                            AiDifficulty.MEDIUM -> 0.63f
                            AiDifficulty.HARD -> 0.54f
                        }
                        val powerScale = when (aiDifficulty) {
                            AiDifficulty.EASY -> 0.65f
                            AiDifficulty.MEDIUM -> 0.92f
                            AiDifficulty.HARD -> 1.12f
                        }
                        val dashChance = when (aiDifficulty) {
                            AiDifficulty.EASY -> 0.008f
                            AiDifficulty.MEDIUM -> 0.025f
                            AiDifficulty.HARD -> 0.065f
                        }
                        if (distCenter > arenaRadius * safeEdge) {
                            val inv = 1f / distCenter.coerceAtLeast(0.01f)
                            b.inputX = -b.x * inv * powerScale
                            b.inputY = -b.y * inv * powerScale
                        } else if (target != null) {
                            val dx = target.x - b.x
                            val dy = target.y - b.y
                            val d = hypot(dx, dy).coerceAtLeast(0.01f)
                            val wobble = if (aiDifficulty == AiDifficulty.EASY) (Random.nextFloat() - 0.5f) * 0.45f else 0f
                            b.inputX = (dx / d + wobble) * powerScale
                            b.inputY = (dy / d - wobble) * powerScale
                            if (d < 0.48f && b.dashCooldown <= 0f && Random.nextFloat() < dashChance) {
                                triggerDash(b.id)
                            }
                        }
                    }

                    val accel = if (b.speedBoostTimer > 0f) 2.75f else 1.95f
                    b.vx += b.inputX * accel * dt
                    b.vy += b.inputY * accel * dt

                    // Smooth frame-rate-independent damping for grounded sand friction
                    val damp = exp(-2.85f * dt)
                    b.vx *= damp
                    b.vy *= damp

                    // Edge grip & straw-rope bounce resistance near perimeter
                    val distCenter = hypot(b.x, b.y)
                    val gripStart = arenaRadius - BALL_RADIUS * 1.45f
                    if (distCenter > gripStart && distCenter > 0.001f) {
                        val edgeFactor = ((distCenter - gripStart) / (BALL_RADIUS * 1.5f)).coerceIn(0f, 1.35f)
                        val nx = b.x / distCenter
                        val ny = b.y / distCenter
                        val radialOut = b.vx * nx + b.vy * ny
                        // Softly push back & resist gentle outward drift (strong dash can still break through!)
                        if (radialOut > 0f && b.dashActiveTime <= 0f) {
                            val resistance = (0.65f + edgeFactor * 1.15f) * dt
                            b.vx -= nx * radialOut * resistance.coerceAtMost(0.42f)
                            b.vy -= ny * radialOut * resistance.coerceAtMost(0.42f)
                        }
                        val inwardBrace = 0.58f * edgeFactor * dt
                        b.vx -= nx * inwardBrace
                        b.vy -= ny * inwardBrace
                    }

                    // Soft speed clamp so hits feel weighty rather than chaotic
                    val spd = hypot(b.vx, b.vy)
                    if (spd > MAX_WRESTLER_SPEED) {
                        val scaleDown = MAX_WRESTLER_SPEED / spd
                        b.vx *= scaleDown
                        b.vy *= scaleDown
                    }

                    b.x += b.vx * dt
                    b.y += b.vy * dt

                    // Smoothly turn wrestler to face movement/input direction
                    val moveLen = hypot(b.inputX, b.inputY)
                    val desiredAngle = when {
                        moveLen > 0.16f -> atan2(b.inputY, b.inputX)
                        spd > 0.12f -> atan2(b.vy, b.vx)
                        else -> b.facingAngle
                    }
                    var angleDiff = desiredAngle - b.facingAngle
                    while (angleDiff > PI) angleDiff -= (2.0 * PI).toFloat()
                    while (angleDiff < -PI) angleDiff += (2.0 * PI).toFloat()
                    b.facingAngle += angleDiff * (10.5f * dt).coerceAtMost(1f)

                    // Subtle sandy footwork dust puffs when moving fast or bracing at the rope
                    b.dustTimer -= dt
                    if (b.dustTimer <= 0f && (spd > 0.42f || distCenter > gripStart)) {
                        b.dustTimer = if (b.dashActiveTime > 0f) 0.04f else 0.11f
                        sparks.add(
                            Spark(
                                x = b.x - cos(b.facingAngle) * BALL_RADIUS * 0.55f + (Random.nextFloat() - 0.5f) * 0.05f,
                                y = b.y - sin(b.facingAngle) * BALL_RADIUS * 0.55f + (Random.nextFloat() - 0.5f) * 0.05f,
                                vx = -b.vx * 0.25f + (Random.nextFloat() - 0.5f) * 0.12f,
                                vy = -b.vy * 0.25f + (Random.nextFloat() - 0.5f) * 0.12f,
                                color = Color(0xFFEBD2A1),
                                life = 0.65f
                            )
                        )
                    }
                    // Power-Up pickups inside the ring
                    for (i in powerUps.lastIndex downTo 0) {
                        val pu = powerUps[i]
                        if (hypot(b.x - pu.x, b.y - pu.y) <= BALL_RADIUS + 0.095f) {
                            powerUps.removeAt(i)
                            spawnSparks(pu.x, pu.y, pu.type.glowColor, 14)
                            soundEngine.playPowerUp()
                            when (pu.type) {
                                PowerUpType.SPEED -> {
                                    b.speedBoostTimer = 4.5f
                                    b.dashCooldown = 0f
                                }
                                PowerUpType.BONUS_POINTS -> {
                                    b.knockouts += 1
                                    b.powerSurgeTimer = 5.0f
                                }
                                PowerUpType.SHIELD -> {
                                    b.shieldTimer = 6.0f
                                }
                            }
                        }
                    }
                }

                // Elastic ball-to-ball collisions with strict sound threshold & cooldown
                for (i in 0 until balls.size) {
                    val a = balls[i]
                    if (!a.alive) continue
                    for (j in i + 1 until balls.size) {
                        val b = balls[j]
                        if (!b.alive) continue
                        val dx = b.x - a.x
                        val dy = b.y - a.y
                        val dist = hypot(dx, dy)
                        val minDist = BALL_RADIUS * 2f
                        if (dist in 0.0001f..minDist) {
                            val nx = dx / dist
                            val ny = dy / dist
                            val overlap = (minDist - dist) * 0.5f
                            a.x -= nx * overlap
                            a.y -= ny * overlap
                            b.x += nx * overlap
                            b.y += ny * overlap

                            val rvx = b.vx - a.vx
                            val rvy = b.vy - a.vy
                            val velAlongNormal = rvx * nx + rvy * ny
                            if (velAlongNormal < 0f) {
                                val impulse = -1.42f * velAlongNormal * 0.5f
                                val aBoost = (if (a.dashActiveTime > 0f) 1.38f else 1.0f) *
                                    (if (a.powerSurgeTimer > 0f) 1.35f else 1.0f)
                                val bBoost = (if (b.dashActiveTime > 0f) 1.38f else 1.0f) *
                                    (if (b.powerSurgeTimer > 0f) 1.35f else 1.0f)
                                val aResist = if (a.shieldTimer > 0f) 0.42f else 1.0f
                                val bResist = if (b.shieldTimer > 0f) 0.42f else 1.0f
                                a.vx -= nx * impulse * bBoost * aResist
                                a.vy -= ny * impulse * bBoost * aResist
                                b.vx += nx * impulse * aBoost * bResist
                                b.vy += ny * impulse * aBoost * bResist
                                a.lastHitBy = b.id
                                b.lastHitBy = a.id

                                val pairKey = i * 10 + j
                                if (velAlongNormal < -0.18f && pairKey !in pairBumpCooldown) {
                                    pairBumpCooldown[pairKey] = 0.22f
                                    spawnSparks((a.x + b.x) / 2f, (a.y + b.y) / 2f, Color(0xFFFFE57F), 8)
                                    soundEngine.playBump()
                                }
                            }
                        }
                    }
                }

                // Ring-out check (slightly forgiving past the straw rope so wrestlers teeter dramatically)
                for (b in balls) {
                    if (!b.alive) continue
                    if (hypot(b.x, b.y) > arenaRadius + BALL_RADIUS * 0.14f) {
                        b.alive = false
                        b.lastHitBy?.let { hitter ->
                            balls.firstOrNull { it.id == hitter }?.knockouts =
                                (balls.firstOrNull { it.id == hitter }?.knockouts ?: 0) + 1
                        }
                        spawnSparks(b.x, b.y, styleFor(b.id).color.color, 18)
                        soundEngine.playCrash()
                    }
                }

                // Update sparks
                for (i in sparks.lastIndex downTo 0) {
                    val sp = sparks[i]
                    val nextLife = sp.life - dt * 2.4f
                    if (nextLife <= 0f) sparks.removeAt(i)
                    else sparks[i] = sp.copy(x = sp.x + sp.vx * dt, y = sp.y + sp.vy * dt, life = nextLife)
                }

                frameTick++

                if (balls.count { it.alive } <= 1) {
                    finished = true
                }
            }
        }

        if (disposed || !isActive) return@LaunchedEffect
        // Immediately stop any queued collision/crash audio when the round ends
        soundEngine.stopAll()
        delay(360)
        if (disposed || !isActive) return@LaunchedEffect

        val sorted = balls.sortedWith(
            compareByDescending<SumoBall> { it.alive }
                .thenByDescending { it.survivedTime }
                .thenByDescending { it.knockouts }
        )
        val winners = if (balls.count { it.alive } == 1) {
            listOf(sorted.first().id)
        } else {
            val top = sorted.first()
            sorted.filter { it.survivedTime == top.survivedTime && it.knockouts == top.knockouts }.map { it.id }
        }
        val entries = sorted.map {
            val score = (it.survivedTime * 5).toInt() + it.knockouts * 100
            PlayerScoreEntry(
                id = it.id,
                isBot = it.isBot,
                score = score,
                isWinner = it.id in winners,
                survived = it.alive,
                metricText = "KO: ${it.knockouts} · ${it.survivedTime.toInt()}s"
            )
        }
        onRoundFinished(RoundResult(GameType.SUMO, winners, entries))
    }

    val readTick = frameTick
    val red = balls.firstOrNull { it.id == PlayerId.RED }
    val blue = balls.firstOrNull { it.id == PlayerId.BLUE }
    val green = balls.firstOrNull { it.id == PlayerId.GREEN }
    val yellow = balls.firstOrNull { it.id == PlayerId.YELLOW }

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
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top controls
            when (playerCount) {
                1 -> {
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
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.small,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "KO: ${red?.knockouts ?: 0}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                2 -> {
                    if (tabletopMode && blue != null) {
                        PlayerCornerJoystick(
                            player = blue.id,
                            alive = blue.alive,
                            dashReadyRatio = 1f - (blue.dashCooldown / DASH_COOLDOWN_SEC),
                            rotated180 = true,
                            padSize = 126.dp,
                            onVectorChange = { x, y -> blue.inputX = x; blue.inputY = y },
                            onDash = { triggerDash(blue.id) }
                        )
                    } else {
                        InGameUtilityBar(
                            soundEnabled = soundEnabled,
                            tabletopMode = tabletopMode,
                            showTabletopToggle = true,
                            musicPlaying = musicPlaying,
                            onHome = safeHome,
                            onRestart = safeRestart,
                            onToggleSound = onToggleSound,
                            onToggleTabletop = onToggleTabletop,
                            onOpenMusic = onOpenMusic
                        )
                    }
                }
                3 -> {
                    if (green != null) {
                        PlayerCornerJoystick(
                            player = green.id,
                            alive = green.alive,
                            dashReadyRatio = 1f - (green.dashCooldown / DASH_COOLDOWN_SEC),
                            rotated180 = tabletopMode,
                            padSize = 112.dp,
                            onVectorChange = { x, y -> green.inputX = x; green.inputY = y },
                            onDash = { triggerDash(green.id) }
                        )
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (green != null) {
                            PlayerCornerJoystick(
                                player = green.id,
                                alive = green.alive,
                                dashReadyRatio = 1f - (green.dashCooldown / DASH_COOLDOWN_SEC),
                                rotated180 = tabletopMode,
                                padSize = 104.dp,
                                onVectorChange = { x, y -> green.inputX = x; green.inputY = y },
                                onDash = { triggerDash(green.id) }
                            )
                        }
                        if (yellow != null) {
                            PlayerCornerJoystick(
                                player = yellow.id,
                                alive = yellow.alive,
                                dashReadyRatio = 1f - (yellow.dashCooldown / DASH_COOLDOWN_SEC),
                                rotated180 = tabletopMode,
                                padSize = 104.dp,
                                onVectorChange = { x, y -> yellow.inputX = x; yellow.inputY = y },
                                onDash = { triggerDash(yellow.id) }
                            )
                        }
                    }
                }
            }

            // Center utility bar + Sumo Arena
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (playerCount >= 3 || (playerCount == 2 && tabletopMode)) {
                    InGameUtilityBar(
                        soundEnabled = soundEnabled,
                        tabletopMode = tabletopMode,
                        showTabletopToggle = true,
                        musicPlaying = musicPlaying,
                        onHome = safeHome,
                        onRestart = safeRestart,
                        onToggleSound = onToggleSound,
                        onToggleTabletop = onToggleTabletop,
                        onOpenMusic = onOpenMusic
                    )
                }

                val sStrings = LocalStrings.current
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 396.dp)
                        .aspectRatio(1f)
                ) {
                    if (readTick < 0L || size.minDimension <= 2f) return@Canvas
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val scale = size.minDimension / 2f

                    // Authentic sandy clay dohyo arena with braided straw tawara rope
                    drawSumoDohyo(
                        center = center,
                        scale = scale,
                        arenaRadius = arenaRadius,
                        timeSec = animTime
                    )

                    // Sand dust & collision sparks
                    for (sp in sparks) {
                        drawCircle(
                            color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f) * 0.88f),
                            radius = (5.dp.toPx() * sp.life).coerceAtLeast(1.2f),
                            center = Offset(center.x + sp.x * scale, center.y + sp.y * scale)
                        )
                    }

                    // Glowing Power-Up orbs inside the dohyo
                    for (pu in powerUps) {
                        drawPowerUpOrb(
                            center = Offset(center.x + pu.x * scale, center.y + pu.y * scale),
                            radius = (scale * 0.09f).coerceAtLeast(11f),
                            type = pu.type,
                            timeSec = animTime
                        )
                    }

                    // Expressive top-down Sumo wrestler characters
                    val gripThreshold = arenaRadius - BALL_RADIUS * 1.45f
                    for (b in balls) {
                        if (!b.alive) continue
                        val pos = Offset(center.x + b.x * scale, center.y + b.y * scale)
                        val wr = (BALL_RADIUS * scale).coerceAtLeast(10f)
                        val spdRatio = (hypot(b.vx, b.vy) / MAX_WRESTLER_SPEED).coerceIn(0f, 1f)
                        if (b.speedBoostTimer > 0f) {
                            drawSpeedAura(pos, wr * 1.24f, animTime)
                        }
                        if (b.shieldTimer > 0f) {
                            drawShieldRing(pos, wr * 1.32f, animTime)
                        }
                        drawSumoWrestler(
                            center = pos,
                            radius = wr,
                            facingAngleRad = b.facingAngle,
                            speedRatio = spdRatio,
                            style = styleFor(b.id),
                            dashActive = b.dashActiveTime > 0f || b.powerSurgeTimer > 0f,
                            onEdge = hypot(b.x, b.y) > gripThreshold,
                            timeSec = animTime
                        )
                    }
                }
                if (playerCount == 1) {
                    Text(
                        text = sStrings.sumoHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Bottom controls
            when (playerCount) {
                1 -> {
                    if (red != null) {
                        PlayerCornerJoystick(
                            player = red.id,
                            alive = red.alive,
                            dashReadyRatio = 1f - (red.dashCooldown / DASH_COOLDOWN_SEC),
                            rotated180 = false,
                            padSize = 148.dp,
                            onVectorChange = { x, y -> red.inputX = x; red.inputY = y },
                            onDash = { triggerDash(red.id) }
                        )
                    }
                }
                2 -> {
                    if (tabletopMode) {
                        if (red != null) {
                            PlayerCornerJoystick(
                                player = red.id,
                                alive = red.alive,
                                dashReadyRatio = 1f - (red.dashCooldown / DASH_COOLDOWN_SEC),
                                rotated180 = false,
                                padSize = 126.dp,
                                onVectorChange = { x, y -> red.inputX = x; red.inputY = y },
                                onDash = { triggerDash(red.id) }
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (red != null) {
                                PlayerCornerJoystick(
                                    player = red.id,
                                    alive = red.alive,
                                    dashReadyRatio = 1f - (red.dashCooldown / DASH_COOLDOWN_SEC),
                                    rotated180 = false,
                                    padSize = 108.dp,
                                    onVectorChange = { x, y -> red.inputX = x; red.inputY = y },
                                    onDash = { triggerDash(red.id) }
                                )
                            }
                            if (blue != null) {
                                PlayerCornerJoystick(
                                    player = blue.id,
                                    alive = blue.alive,
                                    dashReadyRatio = 1f - (blue.dashCooldown / DASH_COOLDOWN_SEC),
                                    rotated180 = false,
                                    padSize = 108.dp,
                                    onVectorChange = { x, y -> blue.inputX = x; blue.inputY = y },
                                    onDash = { triggerDash(blue.id) }
                                )
                            }
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (red != null) {
                            PlayerCornerJoystick(
                                player = red.id,
                                alive = red.alive,
                                dashReadyRatio = 1f - (red.dashCooldown / DASH_COOLDOWN_SEC),
                                rotated180 = false,
                                padSize = 104.dp,
                                onVectorChange = { x, y -> red.inputX = x; red.inputY = y },
                                onDash = { triggerDash(red.id) }
                            )
                        }
                        if (blue != null) {
                            PlayerCornerJoystick(
                                player = blue.id,
                                alive = blue.alive,
                                dashReadyRatio = 1f - (blue.dashCooldown / DASH_COOLDOWN_SEC),
                                rotated180 = false,
                                padSize = 104.dp,
                                onVectorChange = { x, y -> blue.inputX = x; blue.inputY = y },
                                onDash = { triggerDash(blue.id) }
                            )
                        }
                    }
                }
            }
        }

        if (countdown >= 0) {
            CountdownOverlay(value = countdown, accentColor = GameType.SUMO.accent)
        }
    }
}
