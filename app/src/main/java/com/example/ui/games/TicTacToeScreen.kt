package com.example.ui.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.HapticEngine
import com.example.audio.SoundEngine
import com.example.model.AiDifficulty
import com.example.model.GameType
import com.example.model.LocalPlayerNames
import com.example.model.LocalStrings
import com.example.model.PlayerId
import com.example.model.PlayerScoreEntry
import com.example.model.RoundResult
import com.example.ui.components.ArcadeBackdrop
import com.example.ui.components.InGameUtilityBar
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PlayerBlue
import com.example.ui.theme.XoAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private const val CELL_EMPTY = 0
private const val CELL_X = 1 // Red / P1
private const val CELL_O = 2 // Blue / P2 or AI

private val WIN_LINES: List<IntArray> = listOf(
    intArrayOf(0, 1, 2),
    intArrayOf(3, 4, 5),
    intArrayOf(6, 7, 8),
    intArrayOf(0, 3, 6),
    intArrayOf(1, 4, 7),
    intArrayOf(2, 5, 8),
    intArrayOf(0, 4, 8),
    intArrayOf(2, 4, 6)
)

private data class XoSpark(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val life: Float
)

private fun findWinningLine(board: IntArray): Pair<Int, IntArray>? {
    for (line in WIN_LINES) {
        val a = board[line[0]]
        if (a != CELL_EMPTY && a == board[line[1]] && a == board[line[2]]) {
            return a to line
        }
    }
    return null
}

private fun isBoardFull(board: IntArray): Boolean = board.all { it != CELL_EMPTY }

private fun findImmediateWinningMove(board: IntArray, mark: Int): Int? {
    for (i in 0..8) {
        if (board[i] == CELL_EMPTY) {
            board[i] = mark
            val wins = findWinningLine(board)?.first == mark
            board[i] = CELL_EMPTY
            if (wins) return i
        }
    }
    return null
}

private fun minimaxScore(board: IntArray, isAiTurn: Boolean, depth: Int): Int {
    val win = findWinningLine(board)
    if (win != null) {
        return if (win.first == CELL_O) 10 - depth else depth - 10
    }
    if (isBoardFull(board)) return 0

    return if (isAiTurn) {
        var best = Int.MIN_VALUE
        for (i in 0..8) {
            if (board[i] == CELL_EMPTY) {
                board[i] = CELL_O
                val score = minimaxScore(board, isAiTurn = false, depth = depth + 1)
                board[i] = CELL_EMPTY
                if (score > best) best = score
            }
        }
        best
    } else {
        var best = Int.MAX_VALUE
        for (i in 0..8) {
            if (board[i] == CELL_EMPTY) {
                board[i] = CELL_X
                val score = minimaxScore(board, isAiTurn = true, depth = depth + 1)
                board[i] = CELL_EMPTY
                if (score < best) best = score
            }
        }
        best
    }
}

/**
 * Smart yet beatable Tic-Tac-Toe AI tuned to the selected difficulty level:
 * - EASY: Plays sensibly ~50% of the time with generous openings.
 * - MEDIUM: Usually wins/blocks, plays optimal Minimax ~68% of neutral turns so clever forks can beat it.
 * - HARD: Always takes immediate win and almost always blocks, with slight opening variety so players can still beat it occasionally.
 */
private fun chooseSmartAiMove(board: IntArray, difficulty: AiDifficulty): Int {
    val empty = (0..8).filter { board[it] == CELL_EMPTY }
    if (empty.isEmpty()) return -1
    if (empty.size == 1) return empty.first()

    val copy = board.copyOf()
    val winNow = findImmediateWinningMove(copy, CELL_O)
    val blockNow = findImmediateWinningMove(copy, CELL_X)

    val winChance = when (difficulty) {
        AiDifficulty.EASY -> 0.70f
        AiDifficulty.MEDIUM -> 0.90f
        AiDifficulty.HARD -> 1.0f
    }
    val blockChance = when (difficulty) {
        AiDifficulty.EASY -> 0.55f
        AiDifficulty.MEDIUM -> 0.84f
        AiDifficulty.HARD -> 0.95f
    }
    val optimalChance = when (difficulty) {
        AiDifficulty.EASY -> 0.45f
        AiDifficulty.MEDIUM -> 0.68f
        AiDifficulty.HARD -> 0.86f
    }

    if (winNow != null && Random.nextFloat() < winChance) return winNow
    if (blockNow != null && Random.nextFloat() < blockChance) return blockNow

    val scored = empty.map { idx ->
        copy[idx] = CELL_O
        val score = minimaxScore(copy, isAiTurn = false, depth = 1)
        copy[idx] = CELL_EMPTY
        idx to score
    }.shuffled()

    val sorted = scored.sortedByDescending { it.second }
    return if (Random.nextFloat() < optimalChance || sorted.size == 1) {
        sorted.first().first
    } else {
        // Pick a second-tier or playful non-trivial move so the player has real chances to outsmart the AI
        val candidates = sorted.drop(1).take(3)
        candidates.random().first
    }
}

@Composable
fun TicTacToeScreen(
    playerCount: Int,
    aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    tabletopMode: Boolean,
    soundEnabled: Boolean,
    soundEngine: SoundEngine,
    hapticEngine: HapticEngine,
    onHome: () -> Unit,
    onRestart: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleTabletop: () -> Unit,
    onRoundFinished: (RoundResult) -> Unit
) {
    // Strictly 1P (vs AI) or 2P local only
    val effectivePlayers = if (playerCount >= 2) 2 else 1
    val isVsAi = effectivePlayers == 1

    val s = LocalStrings.current
    val customNames = LocalPlayerNames.current
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current

    val xColor = XoAccent
    val oColor = PlayerBlue

    val board = remember { mutableStateListOf(*Array(9) { CELL_EMPTY }) }
    val markAnims = remember { List(9) { Animatable(0f) } }
    val winLineAnim = remember { Animatable(0f) }
    val sparks = remember { mutableStateListOf<XoSpark>() }
    var sparkTick by remember { mutableLongStateOf(0L) }

    var currentTurn by remember { mutableIntStateOf(CELL_X) }
    var winnerMark by remember { mutableIntStateOf(CELL_EMPTY) }
    var winningLine by remember { mutableStateOf<IntArray?>(null) }
    var isDraw by remember { mutableStateOf(false) }
    var isAiThinking by remember { mutableStateOf(false) }
    var xWins by remember { mutableIntStateOf(0) }
    var oWins by remember { mutableIntStateOf(0) }
    var matchToken by remember { mutableIntStateOf(0) }
    var movesPlayed by remember { mutableIntStateOf(0) }
    var pendingMarkIndex by remember { mutableIntStateOf(-1) }
    var disposed by remember { mutableStateOf(false) }

    val gameEnded = winnerMark != CELL_EMPTY || isDraw

    DisposableEffect(Unit) {
        onDispose {
            disposed = true
            sparks.clear()
            soundEngine.stopAll()
        }
    }

    fun emitCellBurst(cellIndex: Int, color: Color, count: Int) {
        val col = cellIndex % 3
        val row = cellIndex / 3
        val cx = (col + 0.5f) / 3f
        val cy = (row + 0.5f) / 3f
        repeat(count) {
            val angle = Random.nextFloat() * PI * 2.0
            val speed = 0.22f + Random.nextFloat() * 0.48f
            sparks.add(
                XoSpark(
                    x = cx,
                    y = cy,
                    vx = (cos(angle) * speed).toFloat(),
                    vy = (sin(angle) * speed).toFloat(),
                    color = color,
                    life = 1f
                )
            )
        }
    }

    // Smooth particle animation loop whenever sparks are active
    LaunchedEffect(sparks.isNotEmpty()) {
        var lastNanos = 0L
        while (sparks.isNotEmpty() && !disposed && isActive) {
            withFrameNanos { nanos ->
                if (lastNanos == 0L) {
                    lastNanos = nanos
                    return@withFrameNanos
                }
                val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = nanos
                for (i in sparks.lastIndex downTo 0) {
                    val sp = sparks[i]
                    val nextLife = sp.life - dt * 1.9f
                    if (nextLife <= 0f) {
                        sparks.removeAt(i)
                    } else {
                        sparks[i] = sp.copy(
                            x = sp.x + sp.vx * dt,
                            y = sp.y + sp.vy * dt,
                            life = nextLife
                        )
                    }
                }
                sparkTick++
            }
        }
    }

    // Animate newly placed X or O mark smoothly
    LaunchedEffect(pendingMarkIndex, matchToken) {
        val idx = pendingMarkIndex
        if (idx in 0..8) {
            markAnims[idx].snapTo(0f)
            markAnims[idx].animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
            )
        }
    }

    // Animate winning strike-through line & trigger round-end integration after short reveal
    LaunchedEffect(winnerMark, isDraw, matchToken) {
        if (!gameEnded) return@LaunchedEffect
        val thisMatch = matchToken
        if (winnerMark != CELL_EMPTY && winningLine != null) {
            winLineAnim.snapTo(0f)
            val lineColor = if (winnerMark == CELL_X) xColor else oColor
            winningLine?.forEach { emitCellBurst(it, ArcadeGold, 8) }
            winningLine?.forEach { emitCellBurst(it, lineColor, 6) }
            winLineAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        // Let players clearly admire the winning line / draw message before opening RoundResultOverlay
        delay(1350L)
        if (disposed || !isActive || matchToken != thisMatch) return@LaunchedEffect

        val winners = when (winnerMark) {
            CELL_X -> listOf(PlayerId.RED)
            CELL_O -> listOf(PlayerId.BLUE)
            else -> emptyList()
        }
        val redWon = winnerMark == CELL_X
        val blueWon = winnerMark == CELL_O
        val redScore = when {
            redWon -> 100 + (9 - movesPlayed).coerceAtLeast(0) * 15
            isDraw -> 40
            else -> 0
        }
        val blueScore = when {
            blueWon -> 100 + (9 - movesPlayed).coerceAtLeast(0) * 15
            isDraw -> 40
            else -> 0
        }
        val entries = listOf(
            PlayerScoreEntry(
                id = PlayerId.RED,
                isBot = false,
                score = if (isVsAi) redScore else xWins,
                isWinner = redWon,
                survived = redWon,
                metricText = "X • ${if (redWon) "✓" else if (isDraw) "=" else "—"}"
            ),
            PlayerScoreEntry(
                id = PlayerId.BLUE,
                isBot = isVsAi,
                score = if (isVsAi) blueScore else oWins,
                isWinner = blueWon,
                survived = blueWon,
                metricText = "O • ${if (blueWon) "✓" else if (isDraw) "=" else "—"}"
            )
        ).sortedByDescending { if (it.isWinner) 1 else 0 }

        onRoundFinished(RoundResult(GameType.TIC_TAC_TOE, winners, entries))
    }

    fun placeMark(index: Int) {
        if (gameEnded || index !in 0..8 || board[index] != CELL_EMPTY) return
        val mark = currentTurn
        board[index] = mark
        pendingMarkIndex = index
        movesPlayed++

        val markColor = if (mark == CELL_X) xColor else oColor
        emitCellBurst(index, markColor, 10)
        soundEngine.playXoMark(isX = mark == CELL_X)
        hapticEngine.vibrateTap()

        val result = findWinningLine(board.toIntArray())
        if (result != null) {
            winnerMark = result.first
            winningLine = result.second
            if (result.first == CELL_X) xWins++ else oWins++
        } else if (board.all { it != CELL_EMPTY }) {
            isDraw = true
        } else {
            currentTurn = if (mark == CELL_X) CELL_O else CELL_X
        }
    }

    // AI turn handler for 1P mode
    LaunchedEffect(currentTurn, gameEnded, matchToken) {
        if (!isVsAi || currentTurn != CELL_O || gameEnded) {
            isAiThinking = false
            return@LaunchedEffect
        }
        val thisMatch = matchToken
        isAiThinking = true
        delay(480L)
        if (disposed || !isActive || matchToken != thisMatch || gameEnded || currentTurn != CELL_O) {
            isAiThinking = false
            return@LaunchedEffect
        }
        val move = chooseSmartAiMove(board.toIntArray(), aiDifficulty)
        isAiThinking = false
        if (move in 0..8) {
            placeMark(move)
        }
    }

    fun resetBoard() {
        soundEngine.stopAll()
        soundEngine.playTap()
        hapticEngine.vibrateTap()
        for (i in 0..8) {
            board[i] = CELL_EMPTY
        }
        sparks.clear()
        pendingMarkIndex = -1
        winnerMark = CELL_EMPTY
        winningLine = null
        isDraw = false
        isAiThinking = false
        movesPlayed = 0
        currentTurn = CELL_X
        matchToken++
    }

    val safeHome: () -> Unit = {
        disposed = true
        soundEngine.stopAll()
        onHome()
    }
    val safeRestart: () -> Unit = {
        resetBoard()
    }

    val redName = s.playerDisplayName(PlayerId.RED, customNames)
    val blueName = if (isVsAi) {
        "${s.playerDisplayName(PlayerId.BLUE, customNames)} (${s.botTag})"
    } else {
        s.playerDisplayName(PlayerId.BLUE, customNames)
    }

    val statusColor by animateColorAsState(
        targetValue = when {
            winnerMark == CELL_X -> xColor
            winnerMark == CELL_O -> oColor
            isDraw -> ArcadeGold
            currentTurn == CELL_X -> xColor
            else -> oColor
        },
        animationSpec = tween(260),
        label = "xo_status_color"
    )

    val statusText = when {
        winnerMark == CELL_X -> "🎉 ${s.xoWinLabel}: $redName (X)"
        winnerMark == CELL_O -> "🎉 ${s.xoWinLabel}: $blueName (O)"
        isDraw -> "🤝 ${s.xoDrawMsg}"
        isAiThinking -> "${s.xoThinking} (O)"
        currentTurn == CELL_X -> "${s.xoTurnLabel}: $redName (X)"
        else -> "${s.xoTurnLabel}: $blueName (O)"
    }

    val xCardScale by animateFloatAsState(
        targetValue = if (!gameEnded && currentTurn == CELL_X) 1.04f else 0.96f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "xo_x_scale"
    )
    val oCardScale by animateFloatAsState(
        targetValue = if (!gameEnded && currentTurn == CELL_O) 1.04f else 0.96f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "xo_o_scale"
    )

    val readSparkTick = sparkTick

    Box(modifier = Modifier.fillMaxSize()) {
        ArcadeBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top HUD Row: Utility bar + Mode pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                InGameUtilityBar(
                    soundEnabled = soundEnabled,
                    tabletopMode = tabletopMode,
                    showTabletopToggle = !isVsAi,
                    onHome = safeHome,
                    onRestart = safeRestart,
                    onToggleSound = onToggleSound,
                    onToggleTabletop = onToggleTabletop
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = cs.surface.copy(alpha = 0.92f),
                    border = BorderStroke(1.4.dp, XoAccent.copy(alpha = 0.65f))
                ) {
                    Text(
                        text = if (isVsAi) s.xoVsAiLabel else s.xoTwoPlayersLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        maxLines = 1
                    )
                }
            }

            // Score Cards (X vs O)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                XoPlayerCard(
                    symbol = "X",
                    name = redName,
                    wins = xWins,
                    accent = xColor,
                    active = !gameEnded && currentTurn == CELL_X,
                    won = winnerMark == CELL_X,
                    rotated = false,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = xCardScale
                            scaleY = xCardScale
                        }
                )
                XoPlayerCard(
                    symbol = "O",
                    name = blueName,
                    wins = oWins,
                    accent = oColor,
                    active = !gameEnded && currentTurn == CELL_O,
                    won = winnerMark == CELL_O,
                    rotated = !isVsAi && tabletopMode,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = oCardScale
                            scaleY = oCardScale
                        }
                )
            }

            // Animated Turn / Winner / Draw Banner
            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = if (isDark) 0.22f else 0.14f),
                border = BorderStroke(2.dp, statusColor),
                modifier = Modifier.testTag("xo_status_banner")
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDark) Color.White else cs.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                )
            }

            // Centerpiece 3x3 Animated Board
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                val boardSide = minOf(maxWidth, maxHeight, 390.dp)
                val boardShape = RoundedCornerShape(28.dp)

                Box(
                    modifier = Modifier
                        .size(boardSide)
                        .shadow(16.dp, boardShape, spotColor = statusColor)
                        .clip(boardShape)
                        .background(
                            if (isDark) {
                                Brush.verticalGradient(listOf(Color(0xFF171D3D), Color(0xFF0E1228)))
                            } else {
                                Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFEEF2FF)))
                            }
                        )
                        .border(2.5.dp, statusColor.copy(alpha = 0.85f), boardShape)
                        .padding(14.dp)
                ) {
                    // Base Grid & Winning Highlights & Animated Winning Line & Particles
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val cellW = w / 3f
                        val cellH = h / 3f

                        // Soft glowing highlight under the 3 winning cells
                        val line = winningLine
                        if (line != null) {
                            val winColor = if (winnerMark == CELL_X) xColor else oColor
                            for (idx in line) {
                                val r = idx / 3
                                val c = idx % 3
                                drawRoundRect(
                                    color = winColor.copy(alpha = if (isDark) 0.24f else 0.16f),
                                    topLeft = Offset(c * cellW + 5.dp.toPx(), r * cellH + 5.dp.toPx()),
                                    size = Size(cellW - 10.dp.toPx(), cellH - 10.dp.toPx()),
                                    cornerRadius = CornerRadius(18.dp.toPx())
                                )
                            }
                        } else if (isDraw) {
                            for (idx in 0..8) {
                                val r = idx / 3
                                val c = idx % 3
                                drawRoundRect(
                                    color = ArcadeGold.copy(alpha = 0.10f),
                                    topLeft = Offset(c * cellW + 5.dp.toPx(), r * cellH + 5.dp.toPx()),
                                    size = Size(cellW - 10.dp.toPx(), cellH - 10.dp.toPx()),
                                    cornerRadius = CornerRadius(18.dp.toPx())
                                )
                            }
                        }

                        // Clean beveled grid divider lines
                        val dividerColor = if (isDark) Color(0x558DA0FF) else Color(0x443B4C99)
                        val dividerStroke = 5.dp.toPx()
                        val pad = 8.dp.toPx()
                        for (i in 1..2) {
                            drawLine(
                                color = dividerColor,
                                start = Offset(i * cellW, pad),
                                end = Offset(i * cellW, h - pad),
                                strokeWidth = dividerStroke,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = dividerColor,
                                start = Offset(pad, i * cellH),
                                end = Offset(w - pad, i * cellH),
                                strokeWidth = dividerStroke,
                                cap = StrokeCap.Round
                            )
                        }

                        // Keep spark redraws reactive
                        if (readSparkTick >= 0L) {
                            for (sp in sparks) {
                                drawCircle(
                                    color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                                    radius = (5.dp.toPx() * sp.life).coerceAtLeast(1f),
                                    center = Offset(sp.x * w, sp.y * h)
                                )
                            }
                        }
                    }

                    // 3x3 Interactive Touch Cells with Animated Canvas X / O Marks
                    Column(modifier = Modifier.fillMaxSize()) {
                        for (row in 0..2) {
                            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                for (col in 0..2) {
                                    val idx = row * 3 + col
                                    val mark = board[idx]
                                    val progress = markAnims[idx].value
                                    val canTap = !gameEnded && !isAiThinking && mark == CELL_EMPTY

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(16.dp))
                                            .semantics {
                                                contentDescription = "Cell ${idx + 1}"
                                            }
                                            .clickable(
                                                enabled = canTap,
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) {
                                                placeMark(idx)
                                            }
                                            .testTag("xo_cell_$idx"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (mark != CELL_EMPTY) {
                                            Canvas(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(14.dp)
                                            ) {
                                                val sw = size.minDimension * 0.16f
                                                val p = progress.coerceIn(0f, 1f)
                                                if (mark == CELL_X) {
                                                    val s1 = (p * 2f).coerceIn(0f, 1f)
                                                    val s2 = ((p - 0.5f) * 2f).coerceIn(0f, 1f)
                                                    val pad = size.minDimension * 0.10f
                                                    val ex = size.width - pad
                                                    val ey = size.height - pad
                                                    // Subtle neon glow behind X
                                                    if (s1 > 0f) {
                                                        val x1 = pad + (ex - pad) * s1
                                                        val y1 = pad + (ey - pad) * s1
                                                        drawLine(xColor.copy(alpha = 0.28f), Offset(pad, pad), Offset(x1, y1), sw * 1.75f, StrokeCap.Round)
                                                        drawLine(xColor, Offset(pad, pad), Offset(x1, y1), sw, StrokeCap.Round)
                                                    }
                                                    if (s2 > 0f) {
                                                        val x2 = ex - (ex - pad) * s2
                                                        val y2 = pad + (ey - pad) * s2
                                                        drawLine(xColor.copy(alpha = 0.28f), Offset(ex, pad), Offset(x2, y2), sw * 1.75f, StrokeCap.Round)
                                                        drawLine(xColor, Offset(ex, pad), Offset(x2, y2), sw, StrokeCap.Round)
                                                    }
                                                } else {
                                                    val sweep = 360f * p
                                                    val pad = size.minDimension * 0.10f
                                                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                                                    val topLeft = Offset(pad, pad)
                                                    drawArc(
                                                        color = oColor.copy(alpha = 0.28f),
                                                        startAngle = -90f,
                                                        sweepAngle = sweep,
                                                        useCenter = false,
                                                        topLeft = topLeft,
                                                        size = arcSize,
                                                        style = Stroke(width = sw * 1.75f, cap = StrokeCap.Round)
                                                    )
                                                    drawArc(
                                                        color = oColor,
                                                        startAngle = -90f,
                                                        sweepAngle = sweep,
                                                        useCenter = false,
                                                        topLeft = topLeft,
                                                        size = arcSize,
                                                        style = Stroke(width = sw, cap = StrokeCap.Round)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Overlay Animated Strike-Through Line across the 3 winning marks
                    val line = winningLine
                    if (line != null) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cellW = size.width / 3f
                            val cellH = size.height / 3f
                            val startIdx = line.first()
                            val endIdx = line.last()
                            val start = Offset(
                                x = ((startIdx % 3) + 0.5f) * cellW,
                                y = ((startIdx / 3) + 0.5f) * cellH
                            )
                            val end = Offset(
                                x = ((endIdx % 3) + 0.5f) * cellW,
                                y = ((endIdx / 3) + 0.5f) * cellH
                            )
                            val frac = winLineAnim.value.coerceIn(0f, 1f)
                            val curEnd = Offset(
                                x = start.x + (end.x - start.x) * frac,
                                y = start.y + (end.y - start.y) * frac
                            )
                            val lineColor = ArcadeGold
                            drawLine(
                                color = lineColor.copy(alpha = 0.40f),
                                start = start,
                                end = curEnd,
                                strokeWidth = 18.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = lineColor,
                                start = start,
                                end = curEnd,
                                strokeWidth = 9.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = Color.White.copy(alpha = 0.85f),
                                start = start,
                                end = curEnd,
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }

            // Always-accessible Replay Button & Short Hint
            Button(
                onClick = { resetBoard() },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = XoAccent,
                    contentColor = ArcadeBgDeep
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 320.dp)
                    .height(52.dp)
                    .testTag("xo_replay_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = s.actionReplay,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = s.actionReplay,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            Text(
                text = s.xoHint,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun XoPlayerCard(
    symbol: String,
    name: String,
    wins: Int,
    accent: Color,
    active: Boolean,
    won: Boolean,
    rotated: Boolean,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val borderColor = when {
        won -> ArcadeGold
        active -> accent
        else -> cs.outline.copy(alpha = 0.5f)
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (active || won) accent.copy(alpha = 0.16f) else cs.surface.copy(alpha = 0.88f),
        border = BorderStroke(if (active || won) 2.2.dp else 1.2.dp, borderColor),
        modifier = modifier.rotate(if (rotated) 180f else 0f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.24f))
                        .border(2.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = symbol,
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = cs.surfaceVariant.copy(alpha = 0.9f)
            ) {
                Text(
                    text = wins.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (won) ArcadeGold else cs.onSurface,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}
