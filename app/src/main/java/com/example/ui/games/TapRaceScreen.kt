package com.example.ui.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundEngine
import com.example.model.AiDifficulty
import com.example.model.GameType
import com.example.model.LocalPlayerNames
import com.example.model.LocalStrings
import com.example.model.PlayerId
import com.example.model.PlayerScoreEntry
import com.example.model.RaceStyle
import com.example.model.RoundResult
import com.example.model.buildParticipants
import com.example.model.defaultRaceStyles
import com.example.ui.components.ArcadeBackdrop
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.InGameUtilityBar
import com.example.ui.components.PowerUpType
import com.example.ui.components.drawPowerUpOrb
import com.example.ui.components.drawRaceTrack
import com.example.ui.components.drawRaceVehicle
import com.example.ui.components.drawShieldRing
import com.example.ui.components.drawSpeedAura
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeTextPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.random.Random

private const val TARGET_TAPS = 45

private class RaceParticipant(
    val id: PlayerId,
    val isBot: Boolean,
    var taps: Int = 0,
    var visualProgress: Float = 0f,
    var botTimer: Float = 0.25f,
    val botPace: Float = 0.20f, // seconds per tap
    var pulse: Float = 0f,
    var finishTime: Float = 0f,
    var speedBoostTimer: Float = 0f,
    var shieldTimer: Float = 0f,
    var shieldTapCounter: Int = 0
)

private data class RacePowerUp(
    val laneIdx: Int,
    val progressPos: Float,
    val type: PowerUpType,
    var collected: Boolean = false
)

private data class RaceSpark(
    val laneIdx: Int,
    val xFrac: Float,
    val vy: Float,
    val vx: Float,
    val color: Color,
    val life: Float
)

@Composable
fun TapRaceScreen(
    playerCount: Int,
    aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    raceStyles: Map<PlayerId, RaceStyle> = defaultRaceStyles(),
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
    val defaultStyles = remember { defaultRaceStyles() }
    fun styleFor(id: PlayerId): RaceStyle = raceStyles[id] ?: defaultStyles.getValue(id)

    val participants = remember(playerCount) { buildParticipants(playerCount) }
    val racers = remember(playerCount, aiDifficulty) {
        val basePace = when (aiDifficulty) {
            AiDifficulty.EASY -> 0.28f
            AiDifficulty.MEDIUM -> 0.20f
            AiDifficulty.HARD -> 0.14f
        }
        participants.mapIndexed { idx, p ->
            val pace = basePace + (idx - 1).coerceAtLeast(0) * 0.025f
            RaceParticipant(
                id = p.id,
                isBot = p.isBot,
                botTimer = pace + Random.nextFloat() * 0.12f,
                botPace = pace
            )
        }
    }

    val sparks = remember { mutableStateListOf<RaceSpark>() }
    val trackPowerUps = remember(playerCount) {
        mutableStateListOf<RacePowerUp>().apply {
            val kinds = PowerUpType.entries
            racers.indices.forEach { lane ->
                add(RacePowerUp(lane, 0.27f + (lane % 2) * 0.04f, kinds[Random.nextInt(kinds.size)]))
                add(RacePowerUp(lane, 0.64f - (lane % 2) * 0.04f, kinds[Random.nextInt(kinds.size)]))
            }
        }
    }
    var countdown by remember { mutableIntStateOf(3) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }
    var roadScroll by remember { mutableFloatStateOf(0f) }
    var finished by remember { mutableStateOf(false) }
    var disposed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            disposed = true
            finished = true
            soundEngine.stopAll()
        }
    }

    fun emitLaneSparks(laneIdx: Int, progress: Float, color: Color, count: Int) {
        repeat(count) {
            sparks.add(
                RaceSpark(
                    laneIdx = laneIdx,
                    xFrac = progress,
                    vx = -0.06f - Random.nextFloat() * 0.14f,
                    vy = (Random.nextFloat() - 0.5f) * 1.8f,
                    color = color,
                    life = 1f
                )
            )
        }
    }

    fun registerTap(id: PlayerId, fromHuman: Boolean) {
        if (disposed || finished || countdown >= 0) return
        val idx = racers.indexOfFirst { it.id == id }
        if (idx < 0) return
        val r = racers[idx]
        if (r.taps >= TARGET_TAPS) return

        // Speed power-up grants double-tap nitro; Shield grants +1 extra every 3 taps!
        var step = if (r.speedBoostTimer > 0f) 2 else 1
        if (r.shieldTimer > 0f) {
            r.shieldTapCounter++
            if (r.shieldTapCounter % 3 == 0) step += 1
        }
        r.taps = (r.taps + step).coerceAtMost(TARGET_TAPS)
        r.pulse = 1f
        val progress = (r.taps.toFloat() / TARGET_TAPS).coerceIn(0f, 1f)

        // Check on-track Power-Up pickups along this racer's lane
        for (pu in trackPowerUps) {
            if (pu.laneIdx == idx && !pu.collected && progress >= pu.progressPos) {
                pu.collected = true
                emitLaneSparks(idx, pu.progressPos, pu.type.glowColor, 14)
                if (fromHuman) soundEngine.playPowerUp()
                when (pu.type) {
                    PowerUpType.SPEED -> r.speedBoostTimer = 4.0f
                    PowerUpType.BONUS_POINTS -> r.taps = (r.taps + 4).coerceAtMost(TARGET_TAPS)
                    PowerUpType.SHIELD -> r.shieldTimer = 5.0f
                }
            }
        }

        val updatedProg = (r.taps.toFloat() / TARGET_TAPS).coerceIn(0f, 1f)
        emitLaneSparks(idx, updatedProg, styleFor(r.id).color.glowColor, if (fromHuman) 6 else 3)
        if (fromHuman) {
            soundEngine.playRaceTap(updatedProg)
        }
        if (r.taps >= TARGET_TAPS) {
            r.finishTime = elapsedSec
            finished = true
        }
    }

    LaunchedEffect(Unit) {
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
        while (!finished && !disposed && isActive) {
            withFrameNanos { nanos ->
                if (finished || disposed) return@withFrameNanos
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                elapsedSec += dt
                val leadProgress = racers.maxOfOrNull { it.visualProgress } ?: 0f
                roadScroll += dt * (1.25f + leadProgress * 3.1f)

                for (r in racers) {
                    val target = (r.taps.toFloat() / TARGET_TAPS).coerceIn(0f, 1f)
                    r.visualProgress += (target - r.visualProgress) * (dt * 16f).coerceAtMost(1f)
                    if (r.pulse > 0f) r.pulse = (r.pulse - dt * 5f).coerceAtLeast(0f)
                    if (r.speedBoostTimer > 0f) r.speedBoostTimer = (r.speedBoostTimer - dt).coerceAtLeast(0f)
                    if (r.shieldTimer > 0f) r.shieldTimer = (r.shieldTimer - dt).coerceAtLeast(0f)

                    if (r.isBot && !finished) {
                        r.botTimer -= dt
                        if (r.botTimer <= 0f) {
                            r.botTimer = r.botPace * (0.75f + Random.nextFloat() * 0.55f)
                            registerTap(r.id, fromHuman = false)
                        }
                    }
                }

                for (i in sparks.lastIndex downTo 0) {
                    val sp = sparks[i]
                    val nextLife = sp.life - dt * 2.5f
                    if (nextLife <= 0f) sparks.removeAt(i)
                    else sparks[i] = sp.copy(xFrac = sp.xFrac + sp.vx * dt, life = nextLife)
                }

                frameTick++
            }
        }

        if (disposed || !isActive) return@LaunchedEffect
        soundEngine.stopAll()
        delay(320)
        if (disposed || !isActive) return@LaunchedEffect

        val sorted = racers.sortedWith(
            compareByDescending<RaceParticipant> { it.taps }
                .thenBy { if (it.finishTime > 0f) it.finishTime else Float.MAX_VALUE }
        )
        val topTaps = sorted.firstOrNull()?.taps ?: 0
        val winners = sorted.filter { it.taps == topTaps }.map { it.id }
        val entries = sorted.map { r ->
            val pct = ((r.taps.toFloat() / TARGET_TAPS) * 100).toInt()
            PlayerScoreEntry(
                id = r.id,
                isBot = r.isBot,
                score = r.taps,
                isWinner = r.id in winners,
                survived = r.taps >= TARGET_TAPS,
                metricText = "${r.taps}/$TARGET_TAPS ($pct%)"
            )
        }
        onRoundFinished(RoundResult(GameType.TAP_RACE, winners, entries))
    }

    val readTick = frameTick
    val red = racers.firstOrNull { it.id == PlayerId.RED }
    val blue = racers.firstOrNull { it.id == PlayerId.BLUE }
    val green = racers.firstOrNull { it.id == PlayerId.GREEN }
    val yellow = racers.firstOrNull { it.id == PlayerId.YELLOW }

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
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top player tap zone(s) for tabletop / 3P / 4P
            when (playerCount) {
                1 -> {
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
                }
                2 -> {
                    if (tabletopMode && blue != null) {
                        BigTapPad(
                            racer = blue,
                            style = styleFor(blue.id),
                            rotated180 = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            onTap = { registerTap(blue.id, fromHuman = true) }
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
                        BigTapPad(
                            racer = green,
                            style = styleFor(green.id),
                            rotated180 = tabletopMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            onTap = { registerTap(green.id, fromHuman = true) }
                        )
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (green != null) {
                            BigTapPad(
                                racer = green,
                                style = styleFor(green.id),
                                rotated180 = tabletopMode,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onTap = { registerTap(green.id, fromHuman = true) }
                            )
                        }
                        if (yellow != null) {
                            BigTapPad(
                                racer = yellow,
                                style = styleFor(yellow.id),
                                rotated180 = tabletopMode,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onTap = { registerTap(yellow.id, fromHuman = true) }
                            )
                        }
                    }
                }
            }

            // Center utility bar (for 2P-tabletop / 3P / 4P) + Race Tracks Board
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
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

                // Realistic long multi-lane asphalt racing circuit
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ArcadeBgDeep,
                    border = BorderStroke(2.5.dp, ArcadeBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((racers.size * 58 + 38).dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            if (readTick < 0L || size.width <= 4f || size.height <= 4f) return@Canvas
                            val w = size.width
                            val h = size.height
                            val laneCount = racers.size
                            val shoulderH = (h * 0.085f).coerceIn(6f, 16f)
                            val curbH = (h * 0.042f).coerceIn(4f, 8f)
                            val roadTop = shoulderH + curbH
                            val roadBottom = h - shoulderH - curbH
                            val laneH = (roadBottom - roadTop).coerceAtLeast(20f) / laneCount
                            val startX = 36.dp.toPx()
                            val finishX = w - 28.dp.toPx()
                            val trackLen = (finishX - startX).coerceAtLeast(10f)

                            drawRaceTrack(
                                laneCount = laneCount,
                                scrollOffset = roadScroll,
                                startX = startX,
                                finishX = finishX
                            )

                            val vehicleLen = (laneH * 0.96f).coerceIn(32.dp.toPx(), 48.dp.toPx())
                            racers.forEachIndexed { idx, r ->
                                val cy = roadTop + idx * laneH + laneH / 2f
                                val style = styleFor(r.id)
                                val vx = startX + (r.visualProgress * trackLen).coerceIn(0f, trackLen)

                                // Tire smoke / speed sparks behind vehicle
                                for (sp in sparks) {
                                    if (sp.laneIdx != idx) continue
                                    val sx = startX + sp.xFrac * trackLen - vehicleLen * 0.35f
                                    val sy = cy + sp.vy * 8.dp.toPx() * (1f - sp.life)
                                    drawCircle(
                                        color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                                        radius = (4.dp.toPx() * sp.life).coerceAtLeast(1f),
                                        center = Offset(sx, sy)
                                    )
                                }

                                // Glowing collectible on-track Power-Up orbs
                                for (pu in trackPowerUps) {
                                    if (pu.laneIdx != idx || pu.collected) continue
                                    val px = startX + pu.progressPos * trackLen
                                    drawPowerUpOrb(
                                        center = Offset(px, cy),
                                        radius = (laneH * 0.25f).coerceIn(9f, 14f),
                                        type = pu.type,
                                        timeSec = elapsedSec
                                    )
                                }

                                // Player lane start badge
                                drawCircle(
                                    color = style.color.color,
                                    radius = 5.5.dp.toPx(),
                                    center = Offset(12.dp.toPx(), cy)
                                )

                                // Active Power-Up aura behind vehicle
                                if (r.speedBoostTimer > 0f) {
                                    drawSpeedAura(Offset(vx, cy), vehicleLen * 0.62f, elapsedSec)
                                }
                                if (r.shieldTimer > 0f) {
                                    drawShieldRing(Offset(vx, cy), vehicleLen * 0.66f, elapsedSec)
                                }

                                // Detailed car or motorcycle with exhaust flame!
                                drawRaceVehicle(
                                    center = Offset(vx, cy),
                                    length = vehicleLen,
                                    style = style,
                                    boostPulse = r.pulse.coerceAtLeast(if (r.speedBoostTimer > 0f) 0.7f else 0f)
                                )
                            }
                        }

                        // Target finish flag badge
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = ArcadeGold,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                                .align(Alignment.TopEnd)
                        )
                    }
                }
            }

            // Bottom giant tap button(s)
            when (playerCount) {
                1 -> {
                    if (red != null) {
                        BigTapPad(
                            racer = red,
                            style = styleFor(red.id),
                            rotated180 = false,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            onTap = { registerTap(red.id, fromHuman = true) }
                        )
                    }
                }
                2 -> {
                    if (tabletopMode) {
                        if (red != null) {
                            BigTapPad(
                                racer = red,
                                style = styleFor(red.id),
                                rotated180 = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                onTap = { registerTap(red.id, fromHuman = true) }
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (red != null) {
                                BigTapPad(
                                    racer = red,
                                    style = styleFor(red.id),
                                    rotated180 = false,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    onTap = { registerTap(red.id, fromHuman = true) }
                                )
                            }
                            if (blue != null) {
                                BigTapPad(
                                    racer = blue,
                                    style = styleFor(blue.id),
                                    rotated180 = false,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    onTap = { registerTap(blue.id, fromHuman = true) }
                                )
                            }
                        }
                    }
                }
                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (red != null) {
                            BigTapPad(
                                racer = red,
                                style = styleFor(red.id),
                                rotated180 = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onTap = { registerTap(red.id, fromHuman = true) }
                            )
                        }
                        if (blue != null) {
                            BigTapPad(
                                racer = blue,
                                style = styleFor(blue.id),
                                rotated180 = false,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                onTap = { registerTap(blue.id, fromHuman = true) }
                            )
                        }
                    }
                }
            }
        }

        if (countdown >= 0) {
            CountdownOverlay(value = countdown, accentColor = GameType.TAP_RACE.accent)
        }
    }
}

@Composable
private fun BigTapPad(
    racer: RaceParticipant,
    style: RaceStyle,
    rotated180: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit
) {
    val s = LocalStrings.current
    val customNames = LocalPlayerNames.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "tap_scale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                rotationZ = if (rotated180) 180f else 0f
                scaleX = scale
                scaleY = scale
            }
            .shadow(12.dp, RoundedCornerShape(28.dp), spotColor = style.color.color.copy(alpha = 0.6f))
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    colors = if (pressed) listOf(style.color.glowColor, style.color.color)
                    else listOf(style.color.color.copy(alpha = 0.9f), style.color.darkColor)
                )
            )
            .border(
                width = if (pressed) 4.dp else 2.5.dp,
                color = Color.White.copy(alpha = if (pressed) 0.95f else 0.65f),
                shape = RoundedCornerShape(28.dp)
            )
            .testTag("tap_race_pad_${racer.id.shortLabel.lowercase()}")
            .pointerInput(racer.id) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        var anyDown = false
                        event.changes.forEach { change ->
                            if (change.changedToDown()) {
                                onTap()
                                change.consume()
                            }
                            if (change.pressed) anyDown = true
                        }
                        pressed = anyDown
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = s.actionTapFast,
                tint = Color.White,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = s.actionTapFast,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(50),
                color = ArcadeBgDeep.copy(alpha = 0.45f)
            ) {
                Text(
                    text = "${s.playerDisplayName(racer.id, customNames)} · ${racer.taps} / $TARGET_TAPS",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArcadeTextPrimary,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                )
            }
        }
    }
}
