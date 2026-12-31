package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LocalPlayerNames
import com.example.model.LocalStrings
import com.example.model.LocalTournamentState
import com.example.model.PlayerId
import com.example.model.RoundResult
import com.example.model.TournamentState
import com.example.ui.theme.ArcadeBg
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceHigh
import com.example.ui.theme.ArcadeTextPrimary
import com.example.ui.theme.ArcadeTextSecondary
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.abs
import kotlin.math.hypot

@Composable
fun ArcadeBackdrop(modifier: Modifier = Modifier) {
    val isDark = LocalIsDarkTheme.current
    Canvas(modifier = modifier.fillMaxSize()) {
        val bgStops = if (isDark) {
            listOf(Color(0xFF131836), ArcadeBg, ArcadeBgDeep)
        } else {
            listOf(Color(0xFFFFFFFF), Color(0xFFF1F4FF), Color(0xFFE4EAFF))
        }
        drawRect(brush = Brush.verticalGradient(colors = bgStops))
        val glowAlpha = if (isDark) 0x26 else 0x1A
        val redGlow = Color((glowAlpha shl 24) or 0xFF3B5C)
        val blueGlow = Color((glowAlpha shl 24) or 0x29B6F6)
        val greenGlow = Color(((glowAlpha - 6).coerceAtLeast(10) shl 24) or 0x00E676)
        val yellowGlow = Color(((glowAlpha - 6).coerceAtLeast(10) shl 24) or 0xFFD54F)
        val rad = (size.minDimension * 0.7f).coerceAtLeast(1f)
        drawCircle(Brush.radialGradient(listOf(redGlow, Color.Transparent), Offset(0f, size.height), rad), rad, Offset(0f, size.height))
        drawCircle(Brush.radialGradient(listOf(blueGlow, Color.Transparent), Offset(size.width, size.height), rad), rad, Offset(size.width, size.height))
        drawCircle(Brush.radialGradient(listOf(greenGlow, Color.Transparent), Offset(0f, 0f), rad), rad, Offset(0f, 0f))
        drawCircle(Brush.radialGradient(listOf(yellowGlow, Color.Transparent), Offset(size.width, 0f), rad), rad, Offset(size.width, 0f))

        val gridColor = if (isDark) Color(0x0DFFFFFF) else Color(0x11141936)
        val step = 42.dp.toPx()
        var x = step
        while (x < size.width) {
            drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), 1f)
            x += step
        }
        var y = step
        while (y < size.height) {
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), 1f)
            y += step
        }
    }
}

enum class GridDir(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    fun invert(): GridDir = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
    }
}

/**
 * Multi-touch corner 4-way D-Pad tailored for Snake Battle.
 * Supports simultaneous multi-player input and 180-degree tabletop rotation.
 */
@Composable
fun PlayerCornerDPad(
    player: PlayerId,
    score: Int,
    alive: Boolean,
    rotated180: Boolean,
    modifier: Modifier = Modifier,
    padSize: Dp = 144.dp,
    onDirection: (GridDir) -> Unit
) {
    var activeDir by remember { mutableStateOf<GridDir?>(null) }
    val alpha = if (alive) 1f else 0.38f

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column(
            modifier = modifier
                .graphicsLayer {
                    rotationZ = if (rotated180) 180f else 0f
                    this.alpha = alpha
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Player badge chip
            Surface(
                color = player.darkColor.copy(alpha = 0.85f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .border(1.5.dp, player.color.copy(alpha = 0.8f), RoundedCornerShape(50))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(player.color)
                    )
                    Text(
                        text = if (alive) "${player.shortLabel} · $score" else "${player.shortLabel} · ✕",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ArcadeTextPrimary
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            // Responsive continuous touch D-Pad disk
            Box(
                modifier = Modifier
                    .size(padSize)
                    .clip(CircleShape)
                    .background(player.darkColor.copy(alpha = 0.38f))
                    .border(2.dp, player.color.copy(alpha = if (alive) 0.72f else 0.3f), CircleShape)
                    .pointerInput(player, rotated180, alive) {
                        if (!alive) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val dispatch = { pos: Offset ->
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                val dx = pos.x - cx
                                val dy = pos.y - cy
                                if (hypot(dx, dy) > size.width * 0.10f) {
                                    val localDir = if (abs(dx) > abs(dy)) {
                                        if (dx > 0f) GridDir.RIGHT else GridDir.LEFT
                                    } else {
                                        if (dy > 0f) GridDir.DOWN else GridDir.UP
                                    }
                                    activeDir = localDir
                                    onDirection(if (rotated180) localDir.invert() else localDir)
                                }
                            }
                            dispatch(down.position)
                            var current = down
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == current.id } ?: break
                                if (!change.pressed) break
                                dispatch(change.position)
                                change.consume()
                                current = change
                            }
                            activeDir = null
                        }
                    }
            ) {
                val iconSize = (padSize.value * 0.24f).dp
                // Up
                DPadArrowCell(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    cd = stringResource(R.string.cd_up),
                    active = activeDir == GridDir.UP,
                    color = player.color,
                    iconSize = iconSize,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                )
                // Down
                DPadArrowCell(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    cd = stringResource(R.string.cd_down),
                    active = activeDir == GridDir.DOWN,
                    color = player.color,
                    iconSize = iconSize,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 6.dp)
                )
                // Left
                DPadArrowCell(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    cd = stringResource(R.string.cd_left),
                    active = activeDir == GridDir.LEFT,
                    color = player.color,
                    iconSize = iconSize,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 6.dp)
                )
                // Right
                DPadArrowCell(
                    icon = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    cd = stringResource(R.string.cd_right),
                    active = activeDir == GridDir.RIGHT,
                    color = player.color,
                    iconSize = iconSize,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                )
                // Center dot
                Box(
                    modifier = Modifier
                        .size(padSize * 0.2f)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(player.color.copy(alpha = 0.28f))
                )
            }
        }
    }
}

@Composable
private fun DPadArrowCell(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    cd: String,
    active: Boolean,
    color: Color,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(iconSize + 12.dp)
            .clip(CircleShape)
            .background(if (active) color else color.copy(alpha = 0.20f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = cd,
            tint = if (active) ArcadeBgDeep else ArcadeTextPrimary,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Multi-touch analog thumbstick + Dash trigger for Sumo Bumper.
 */
@Composable
fun PlayerCornerJoystick(
    player: PlayerId,
    alive: Boolean,
    dashReadyRatio: Float,
    rotated180: Boolean,
    modifier: Modifier = Modifier,
    padSize: Dp = 128.dp,
    onVectorChange: (Float, Float) -> Unit,
    onDash: () -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val alpha = if (alive) 1f else 0.35f

    Row(
        modifier = modifier
            .graphicsLayer {
                rotationZ = if (rotated180) 180f else 0f
                this.alpha = alpha
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Virtual analog stick
        Box(
            modifier = Modifier
                .size(padSize)
                .clip(CircleShape)
                .background(player.darkColor.copy(alpha = 0.36f))
                .border(2.dp, player.color.copy(alpha = if (alive) 0.78f else 0.3f), CircleShape)
                .pointerInput(player, rotated180, alive) {
                    if (!alive) {
                        knobOffset = Offset.Zero
                        onVectorChange(0f, 0f)
                        return@pointerInput
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val maxRadius = size.width * 0.36f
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
                            val sign = if (rotated180) -1f else 1f
                            onVectorChange(nx * strength * sign, ny * strength * sign)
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
                drawCircle(
                    color = player.color.copy(alpha = 0.16f),
                    radius = size.minDimension * 0.30f,
                    center = center
                )
                val knobCenter = center + knobOffset
                drawCircle(
                    color = player.glowColor.copy(alpha = 0.35f),
                    radius = size.minDimension * 0.24f,
                    center = knobCenter
                )
                drawCircle(
                    color = player.color,
                    radius = size.minDimension * 0.19f,
                    center = knobCenter
                )
            }
        }

        // Dash boost button (48.dp+ touch target)
        val ready = dashReadyRatio >= 0.99f && alive
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(if (ready) player.color else player.darkColor.copy(alpha = 0.45f))
                .border(2.dp, if (ready) Color.White else player.color.copy(alpha = 0.5f), CircleShape)
                .clickable(enabled = ready) { onDash() }
                .testTag("dash_btn_${player.shortLabel.lowercase()}"),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (!ready && alive) {
                    drawArc(
                        color = player.color,
                        startAngle = -90f,
                        sweepAngle = 360f * dashReadyRatio.coerceIn(0f, 1f),
                        useCenter = false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 4.dp.toPx())
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = stringResource(R.string.action_dash),
                tint = if (ready) ArcadeBgDeep else ArcadeTextSecondary,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/**
 * Compact floating utility pill for returning home, restarting, and toggling sound/rotation.
 */
@Composable
fun InGameUtilityBar(
    soundEnabled: Boolean,
    tabletopMode: Boolean,
    showTabletopToggle: Boolean,
    onHome: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleTabletop: () -> Unit,
    modifier: Modifier = Modifier,
    musicPlaying: Boolean = false,
    onOpenMusic: (() -> Unit)? = null,
    centerContent: (@Composable () -> Unit)? = null
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = cs.surface.copy(alpha = 0.94f),
        border = androidx.compose.foundation.BorderStroke(1.2.dp, cs.outline),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Prominent Main Menu exit button
            Surface(
                shape = RoundedCornerShape(50),
                color = cs.primary.copy(alpha = 0.16f),
                border = androidx.compose.foundation.BorderStroke(1.dp, cs.primary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable { onHome() }
                    .testTag("game_home_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Home,
                        contentDescription = s.cdHome,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = s.homeShort,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.primary
                    )
                }
            }
            IconButton(
                onClick = onRestart,
                modifier = Modifier.testTag("game_restart_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = s.cdRestart,
                    tint = cs.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            val activeTournament = LocalTournamentState.current
            if (activeTournament != null && activeTournament.isTournament) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = ArcadeGold.copy(alpha = 0.22f),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, ArcadeGold)
                ) {
                    Text(
                        text = "🏆 ${activeTournament.currentRound}/${activeTournament.format.totalRounds}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcadeGold,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (centerContent != null) {
                centerContent()
            }
            if (showTabletopToggle) {
                IconButton(
                    onClick = onToggleTabletop,
                    modifier = Modifier.testTag("game_tabletop_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ScreenRotation,
                        contentDescription = s.cdTabletop,
                        tint = if (tabletopMode) ArcadeGold else cs.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            if (onOpenMusic != null) {
                IconButton(
                    onClick = onOpenMusic,
                    modifier = Modifier.testTag("game_music_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = s.cdMusic,
                        tint = if (musicPlaying) ArcadeGold else cs.onSurfaceVariant,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            IconButton(
                onClick = onToggleSound,
                modifier = Modifier.testTag("game_sound_button")
            ) {
                Icon(
                    imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    contentDescription = s.cdSound,
                    tint = if (soundEnabled) cs.onSurface else cs.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

/**
 * Animated 3-2-1-Go countdown overlay.
 */
@Composable
fun CountdownOverlay(
    value: Int,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val scale = remember { Animatable(0.4f) }
    LaunchedEffect(value) {
        scale.snapTo(1.55f)
        scale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    val label = if (value > 0) value.toString() else s.actionGo

    AnimatedVisibility(
        visible = value >= 0,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x66070914)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = cs.surfaceVariant.copy(alpha = 0.96f),
                border = androidx.compose.foundation.BorderStroke(4.dp, accentColor),
                modifier = Modifier
                    .size(136.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                    .shadow(18.dp, CircleShape, ambientColor = accentColor, spotColor = accentColor)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = if (value > 0) {
                            MaterialTheme.typography.displayLarge.copy(fontSize = 56.sp)
                        } else {
                            MaterialTheme.typography.headlineMedium
                        },
                        color = if (value > 0) cs.onSurface else accentColor,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Shared celebratory round-end winner card with scores, cumulative wins, Replay & Home buttons.
 */
@Composable
fun RoundResultOverlay(
    result: RoundResult,
    sessionWins: Map<PlayerId, Int>,
    tournamentState: TournamentState? = null,
    onReplay: () -> Unit,
    onNextGame: () -> Unit,
    onHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val customNames = LocalPlayerNames.current
    val cs = MaterialTheme.colorScheme
    val isTournament = tournamentState?.isTournament == true
    val isTournamentDone = isTournament && tournamentState?.isComplete == true
    val winner = if (isTournamentDone) {
        tournamentState?.champions?.singleOrNull()
    } else {
        result.winners.singleOrNull()
    }
    val bannerColor = when {
        isTournamentDone -> winner?.color ?: ArcadeGold
        else -> winner?.color ?: ArcadeGold
    }

    val activeIds = result.entries.map { it.id }
    val botMap = result.entries.associate { it.id to it.isBot }
    val rankedStandings = if (isTournament && tournamentState != null) {
        activeIds.sortedWith(
            compareByDescending<PlayerId> { tournamentState.scores[it] ?: 0 }
                .thenByDescending { tournamentState.roundWins[it] ?: 0 }
        )
    } else {
        emptyList()
    }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn() + scaleIn(initialScale = 0.85f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xB8070914))
                .navigationBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = cs.surface,
                border = androidx.compose.foundation.BorderStroke(if (isTournamentDone) 3.5.dp else 2.5.dp, bannerColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 430.dp)
                    .shadow(28.dp, RoundedCornerShape(28.dp), spotColor = bannerColor)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (isTournament && tournamentState != null) {
                        Surface(
                            color = ArcadeGold.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, ArcadeGold)
                        ) {
                            Text(
                                text = "🏆 ${s.tournamentRoundBadge} ${tournamentState.currentRound}/${tournamentState.format.totalRounds}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArcadeGold,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(if (isTournamentDone) 78.dp else 64.dp)
                            .clip(CircleShape)
                            .background(bannerColor.copy(alpha = 0.22f))
                            .border(2.5.dp, bannerColor, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = if (isTournamentDone) s.tournamentChampionTitle else s.winnerTitle,
                            tint = bannerColor,
                            modifier = Modifier.size(if (isTournamentDone) 46.dp else 36.dp)
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    val headerText = when {
                        isTournamentDone && winner != null ->
                            "👑 ${s.tournamentChampionTitle}: ${s.playerDisplayName(winner, customNames)}"
                        isTournamentDone -> s.tournamentDrawTitle
                        winner != null -> "${s.winnerTitle}: ${s.playerDisplayName(winner, customNames)}"
                        else -> s.drawTitle
                    }
                    Text(
                        text = headerText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = bannerColor,
                        textAlign = TextAlign.Center
                    )

                    if (result.newHighScore) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = ArcadeGold.copy(alpha = 0.2f),
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.dp, ArcadeGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = ArcadeGold,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = s.bestScore,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ArcadeGold,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Tournament cumulative standings (when inside a 3 or 5 round tournament)
                    if (isTournament && tournamentState != null) {
                        Text(
                            text = s.tournamentStandingsTitle,
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            textAlign = TextAlign.Start
                        )
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            rankedStandings.forEachIndexed { idx, pid ->
                                val pts = tournamentState.scores[pid] ?: 0
                                val rWins = tournamentState.roundWins[pid] ?: 0
                                val isChamp = isTournamentDone && pid in tournamentState.champions
                                val isRoundWinner = result.entries.firstOrNull { it.id == pid }?.isWinner == true
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isChamp || idx == 0) pid.color.copy(alpha = 0.20f)
                                            else cs.surfaceVariant
                                        )
                                        .border(
                                            width = if (isChamp) 2.dp else if (idx == 0) 1.5.dp else 1.dp,
                                            color = if (isChamp) ArcadeGold else if (idx == 0) pid.color else cs.outline,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isChamp) "👑" else "#${idx + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (idx == 0) ArcadeGold else cs.onSurfaceVariant,
                                        modifier = Modifier.width(30.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(13.dp)
                                            .clip(CircleShape)
                                            .background(pid.color)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = buildString {
                                            append(s.playerDisplayName(pid, customNames))
                                            if (botMap[pid] == true) {
                                                append(" (")
                                                append(s.botTag)
                                                append(")")
                                            }
                                            if (!isTournamentDone && isRoundWinner) {
                                                append(" ★")
                                            }
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "$pts ${s.pointsLabel}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ArcadeGold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = cs.background.copy(alpha = 0.85f)
                                    ) {
                                        Text(
                                            text = "🏆 $rWins",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cs.onSurface,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // Standard single-round results table
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            result.entries.forEachIndexed { idx, entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (entry.isWinner) entry.id.color.copy(alpha = 0.18f)
                                            else cs.surfaceVariant
                                        )
                                        .border(
                                            width = if (entry.isWinner) 1.5.dp else 1.dp,
                                            color = if (entry.isWinner) entry.id.color else cs.outline,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (entry.isWinner) bannerColor else cs.onSurfaceVariant,
                                        modifier = Modifier.width(28.dp)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(entry.id.color)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = buildString {
                                            append(s.playerDisplayName(entry.id, customNames))
                                            if (entry.isBot) {
                                                append(" (")
                                                append(s.botTag)
                                                append(")")
                                            }
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = cs.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = entry.metricText.ifEmpty { "${entry.score} ${s.pointsLabel}" },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = cs.onSurface
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = cs.background.copy(alpha = 0.85f)
                                    ) {
                                        Text(
                                            text = "🏆 ${sessionWins[entry.id] ?: 0}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ArcadeGold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Primary button adapts cleanly to tournament state
                    val primaryLabel = when {
                        isTournament && !isTournamentDone && tournamentState != null ->
                            "${s.actionNextRound} (${tournamentState.currentRound + 1}/${tournamentState.format.totalRounds})"
                        isTournamentDone -> s.actionNewTournament
                        else -> s.actionReplay
                    }
                    val primaryAction = when {
                        isTournament && !isTournamentDone -> onNextGame
                        else -> onReplay
                    }

                    Button(
                        onClick = primaryAction,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = bannerColor,
                            contentColor = ArcadeBgDeep
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("result_primary_button")
                    ) {
                        Icon(
                            imageVector = if (isTournament && !isTournamentDone) Icons.Rounded.SkipNext else Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = primaryLabel,
                            style = MaterialTheme.typography.titleLarge
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onHome,
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.5.dp, cs.outline),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("result_home_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = cs.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = s.actionHome,
                                color = cs.onSurface,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (!isTournament || isTournamentDone) {
                            OutlinedButton(
                                onClick = onNextGame,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("result_next_game_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SkipNext,
                                    contentDescription = null,
                                    tint = ArcadeGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = s.actionNextGame,
                                    color = ArcadeGold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = onReplay,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, ArcadeGold.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("result_replay_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = ArcadeGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = s.actionReplay,
                                    color = ArcadeGold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
