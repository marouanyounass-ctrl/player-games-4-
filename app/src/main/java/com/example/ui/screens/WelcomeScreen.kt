package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.LocalStrings
import com.example.model.PlayerId
import com.example.ui.components.ArcadeBackdrop
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.ArcadeGold
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WelcomeScreen(
    onEnter: () -> Unit,
    autoAdvance: Boolean = true,
    autoAdvanceMs: Long = 2200L
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    var revealed by remember { mutableStateOf(false) }
    var splashStarted by remember { mutableStateOf(false) }
    var exited by remember { mutableStateOf(false) }

    val triggerExit: () -> Unit = {
        if (!exited) {
            exited = true
            onEnter()
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (splashStarted) 1f else 0f,
        animationSpec = tween(durationMillis = autoAdvanceMs.toInt(), easing = FastOutSlowInEasing),
        label = "splash_progress"
    )

    LaunchedEffect(Unit) {
        delay(60)
        revealed = true
        splashStarted = true
        if (autoAdvance) {
            delay(autoAdvanceMs)
            triggerExit()
        }
    }

    val infinite = rememberInfiniteTransition(label = "welcome_anim")
    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rot"
    )
    val emblemPulse by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emblem_pulse"
    )
    val driftPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_drift"
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.party_launcher_art_1798656251613)
    } else null

    Box(modifier = Modifier.fillMaxSize()) {
        ArcadeBackdrop()

        // Animated floating neon orbs drifting gently in background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val orbs = listOf(
                Triple(PlayerId.RED.color, Offset(w * 0.16f + cos(driftPhase) * 32f, h * 0.20f + sin(driftPhase) * 26f), 42.dp.toPx()),
                Triple(PlayerId.BLUE.color, Offset(w * 0.84f + sin(driftPhase) * 28f, h * 0.25f + cos(driftPhase) * 30f), 48.dp.toPx()),
                Triple(PlayerId.GREEN.color, Offset(w * 0.20f + sin(driftPhase + 1.5f) * 30f, h * 0.78f + cos(driftPhase) * 24f), 44.dp.toPx()),
                Triple(PlayerId.YELLOW.color, Offset(w * 0.82f + cos(driftPhase + 2.0f) * 26f, h * 0.74f + sin(driftPhase) * 32f), 40.dp.toPx())
            )
            orbs.forEach { (color, pos, r) ->
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = 0.28f), Color.Transparent),
                        center = pos,
                        radius = r.coerceAtLeast(1f)
                    ),
                    radius = r,
                    center = pos
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 32.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(36.dp, Alignment.CenterHorizontally)
        ) {
            // Left: Animated glowing 4-player emblem
            Box(
                modifier = Modifier.size(184.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { rotationZ = ringRotation }
                ) {
                    val r = (size.minDimension / 2f - 6.dp.toPx()).coerceAtLeast(1f)
                    drawCircle(
                        brush = Brush.sweepGradient(
                            colors = listOf(
                                PlayerId.RED.color,
                                PlayerId.BLUE.color,
                                PlayerId.GREEN.color,
                                PlayerId.YELLOW.color,
                                PlayerId.RED.color
                            )
                        ),
                        radius = r,
                        style = Stroke(width = 6.dp.toPx())
                    )
                }

                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .graphicsLayer {
                            scaleX = emblemPulse
                            scaleY = emblemPulse
                        }
                        .shadow(22.dp, CircleShape, spotColor = PlayerId.BLUE.color)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                colors = listOf(
                                    PlayerId.RED.color,
                                    PlayerId.BLUE.color,
                                    PlayerId.GREEN.color,
                                    PlayerId.YELLOW.color,
                                    PlayerId.RED.color
                                )
                            )
                        )
                        .border(2.5.dp, Color.White.copy(alpha = 0.8f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "4",
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold
                    )
                    AsyncImage(
                        model = R.drawable.party_launcher_art_1798656251613,
                        contentDescription = s.appName,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            // Right: Welcome title, player pills, progress bar, and Start button
            Column(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically)
            ) {
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(550)) + slideInVertically(spring(dampingRatio = 0.7f)) { it / 2 }
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = s.welcomeHeading,
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.primary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = s.appName,
                            style = MaterialTheme.typography.displayMedium,
                            color = cs.onBackground,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = s.welcomeSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(700, delayMillis = 150))
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PlayerId.entries.forEachIndexed { idx, p ->
                            val bob = sin(driftPhase + idx * 1.2f).toFloat() * 4f
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = p.color.copy(alpha = 0.90f),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.8f)),
                                modifier = Modifier.graphicsLayer { translationY = bob }
                            ) {
                                Text(
                                    text = p.shortLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArcadeBgDeep,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(650, delayMillis = 250)) + slideInVertically { it / 2 }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 320.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (autoAdvance) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(cs.outline.copy(alpha = 0.35f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    PlayerId.RED.color,
                                                    ArcadeGold,
                                                    PlayerId.BLUE.color
                                                )
                                            )
                                        )
                                )
                            }
                        }

                        Button(
                            onClick = triggerExit,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArcadeGold,
                                contentColor = ArcadeBgDeep
                            ),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .shadow(16.dp, RoundedCornerShape(18.dp), spotColor = ArcadeGold)
                                .testTag("welcome_start_button")
                        ) {
                            Text(
                                text = s.welcomeCta,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
