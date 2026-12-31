package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil.compose.AsyncImage
import com.example.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue
import com.example.model.AiDifficulty
import com.example.model.GameType
import com.example.model.LocalStrings
import com.example.model.PartyUiState
import com.example.model.PlayerId
import com.example.model.TournamentFormat
import com.example.ui.components.ArcadeBackdrop
import com.example.ui.components.DriftingGameIconsBackdrop
import com.example.ui.theme.ArcadeBgDeep
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun MainMenuScreen(
    uiState: PartyUiState,
    onSelectPlayerCount: (Int) -> Unit,
    onSelectAiDifficulty: (AiDifficulty) -> Unit,
    onSelectTournamentFormat: (TournamentFormat) -> Unit,
    onStartGame: (GameType) -> Unit,
    onToggleTabletop: () -> Unit,
    onOpenAccessories: () -> Unit,
    onOpenCloudHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onResetWins: () -> Unit,
    cloudUserLabel: String? = null,
    isGuest: Boolean = false,
    showSignInAction: Boolean = isGuest
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    var pendingGameLaunch by remember { mutableStateOf<GameType?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        ArcadeBackdrop()
        DriftingGameIconsBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(scrollState)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header Row with Accessories & Settings buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val logoFallback = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.party_launcher_art_1798656251613)
                    } else null
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(8.dp, RoundedCornerShape(14.dp), spotColor = PlayerId.BLUE.color)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(PlayerId.RED.color, PlayerId.BLUE.color)
                                    )
                                )
                                .border(1.5.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(14.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SportsEsports,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                            AsyncImage(
                                model = R.drawable.party_launcher_art_1798656251613,
                                contentDescription = s.appName,
                                placeholder = logoFallback,
                                error = logoFallback,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.appName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = cs.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = s.appSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = cs.surface,
                            border = BorderStroke(1.2.dp, GameType.SUMO.accent.copy(alpha = 0.72f)),
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onOpenAccessories,
                                modifier = Modifier
                                    .testTag("menu_accessories_button")
                                    .semantics { contentDescription = s.cdAccessories }
                            ) {
                                Text(
                                    text = "🎭",
                                    fontSize = 20.sp
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = cs.surface,
                            border = BorderStroke(1.2.dp, cs.primary.copy(alpha = 0.65f)),
                            shadowElevation = 2.dp
                        ) {
                            IconButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("menu_settings_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = s.cdSettings,
                                    tint = cs.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // Cloud Sync & Match History Strip (or Guest Mode indicator)
                val stripColor = if (isGuest) ArcadeGold else Color(0xFF00E676)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surface,
                    border = BorderStroke(1.dp, stripColor.copy(alpha = 0.48f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .then(
                            if (!isGuest || showSignInAction) Modifier.clickable { onOpenCloudHistory() }
                            else Modifier
                        )
                        .testTag("menu_cloud_history_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = s.cdCloudHistory,
                                tint = stripColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (isGuest) s.guestModeLabel
                                else cloudUserLabel?.ifBlank { null } ?: s.cloudHistoryTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = cs.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (!isGuest || showSignInAction) {
                            Text(
                                text = if (isGuest) s.signInWithGoogle else s.cloudSyncedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = stripColor,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Swipeable Featured Games Carousel
                FeaturedGamesCarousel(
                    uiState = uiState,
                    onStartGame = { game -> pendingGameLaunch = game }
                )

                // Match Mode / Tournament Format Card (Single Round, 3 Rounds, 5 Rounds)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = cs.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, cs.outline),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = ArcadeGold,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = s.matchModeLabel,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = cs.onSurface
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = cs.surfaceVariant
                            ) {
                                Text(
                                    text = if (uiState.tabletopMode) "${s.tabletopMode} ✓" else s.tabletopMode,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (uiState.tabletopMode) cs.primary else cs.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable { onToggleTabletop() }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TournamentFormat.entries.forEach { fmt ->
                                val selected = uiState.tournamentFormat == fmt
                                val label = when (fmt) {
                                    TournamentFormat.SINGLE -> s.modeSingle
                                    TournamentFormat.BEST_OF_3 -> s.modeRounds3
                                    TournamentFormat.BEST_OF_5 -> s.modeRounds5
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) ArcadeGold else cs.surfaceVariant,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Color.White.copy(alpha = 0.85f) else cs.outline
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable { onSelectTournamentFormat(fmt) }
                                        .testTag("menu_mode_${fmt.storageKey}")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (fmt.totalRounds > 1) "🏆 $label" else label,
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
                }

                // Session Scoreboard Trophy Strip
                if (uiState.sessionWins.values.sum() > 0) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surface,
                        border = BorderStroke(1.dp, ArcadeGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = ArcadeGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                PlayerId.entries.forEach { p ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(p.color)
                                        )
                                        Text(
                                            text = "${s.playerDisplayName(p, uiState.customPlayerNames)}: ${uiState.sessionWins[p] ?: 0}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 66.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onResetWins,
                                modifier = Modifier.testTag("reset_wins_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = s.resetScores,
                                    tint = cs.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // 6 Game Cards arranged in 3 portrait rows of 2
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GameSelectionCard(
                            gameType = GameType.SNAKE,
                            bestScore = uiState.highScores[GameType.SNAKE] ?: 0,
                            showBest = true,
                            onClick = { pendingGameLaunch = GameType.SNAKE },
                            modifier = Modifier.weight(1f)
                        )
                        GameSelectionCard(
                            gameType = GameType.SUMO,
                            bestScore = uiState.highScores[GameType.SUMO] ?: 0,
                            showBest = true,
                            onClick = { pendingGameLaunch = GameType.SUMO },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GameSelectionCard(
                            gameType = GameType.TAP_RACE,
                            bestScore = uiState.highScores[GameType.TAP_RACE] ?: 0,
                            showBest = true,
                            onClick = { pendingGameLaunch = GameType.TAP_RACE },
                            modifier = Modifier.weight(1f)
                        )
                        GameSelectionCard(
                            gameType = GameType.TERRITORY_PAINT,
                            bestScore = uiState.highScores[GameType.TERRITORY_PAINT] ?: 0,
                            showBest = true,
                            onClick = { pendingGameLaunch = GameType.TERRITORY_PAINT },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GameSelectionCard(
                            gameType = GameType.TABLE_HOCKEY,
                            bestScore = uiState.highScores[GameType.TABLE_HOCKEY] ?: 0,
                            showBest = true,
                            onClick = { pendingGameLaunch = GameType.TABLE_HOCKEY },
                            modifier = Modifier.weight(1f)
                        )
                        GameSelectionCard(
                            gameType = GameType.CHICKEN_STEAL,
                            bestScore = uiState.highScores[GameType.CHICKEN_STEAL] ?: 0,
                            showBest = true,
                            onClick = { pendingGameLaunch = GameType.CHICKEN_STEAL },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    WideGameSelectionCard(
                        gameType = GameType.TIC_TAC_TOE,
                        bestScore = uiState.highScores[GameType.TIC_TAC_TOE] ?: 0,
                        modeBadge = "1P / 2P",
                        onClick = { pendingGameLaunch = GameType.TIC_TAC_TOE },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(10.dp))
            }
        }

        // Player count popup displayed before entering any selected game
        pendingGameLaunch?.let { game ->
            PlayerCountDialog(
                gameType = game,
                onDismiss = { pendingGameLaunch = null },
                onSelectCount = { count ->
                    pendingGameLaunch = null
                    onSelectPlayerCount(count)
                    onStartGame(game)
                }
            )
        }
    }
}

@Composable
private fun PlayerCountDialog(
    gameType: GameType,
    onDismiss: () -> Unit,
    onSelectCount: (Int) -> Unit
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val allOptions = listOf(
        1 to s.onePlayerOption,
        2 to s.twoPlayersOption,
        3 to s.threePlayersOption,
        4 to s.fourPlayersOption
    )
    val options = allOptions.filter { (count, _) -> count in gameType.supportedPlayerCounts }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cs.surface,
            border = BorderStroke(2.dp, gameType.accent.copy(alpha = 0.85f)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .testTag("player_count_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 86.dp, height = 50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(ArcadeBgDeep.copy(alpha = 0.88f))
                            .border(1.2.dp, gameType.accent.copy(alpha = 0.65f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        GameMiniArt(gameType = gameType)
                    }
                    Column {
                        Text(
                            text = s.gameTitles[gameType].orEmpty(),
                            style = MaterialTheme.typography.titleLarge,
                            color = cs.onSurface,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = s.selectPlayersTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                // Compact 2x2 grid so all 4 choices fit effortlessly in landscape
                options.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { (count, label) ->
                            val accent = PlayerId.fromIndex(count - 1).color
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cs.surfaceVariant,
                                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.72f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onSelectCount(count) }
                                    .testTag("popup_players_${count}p")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = cs.onSurface,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            repeat(count) { dotIdx ->
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(PlayerId.fromIndex(dotIdx).color)
                                                )
                                            }
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = label,
                                        tint = accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedGamesCarousel(
    uiState: PartyUiState,
    onStartGame: (GameType) -> Unit
) {
    val games = GameType.entries
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { games.size })
    val scope = rememberCoroutineScope()
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_party_hero_1798656251028)
    } else null
    val heroPanTransition = rememberInfiniteTransition(label = "hero_bg_pan")
    val heroPanFraction by heroPanTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_bg_pan_x"
    )

    // Gentle auto-scroll that pauses while the user is dragging/swiping
    LaunchedEffect(pagerState.settledPage, pagerState.isScrollInProgress) {
        if (!pagerState.isScrollInProgress) {
            delay(4200L)
            val nextPage = (pagerState.settledPage + 1) % games.size
            pagerState.animateScrollToPage(
                page = nextPage,
                animationSpec = tween(durationMillis = 520)
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("menu_hero_carousel"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 4.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
        ) { page ->
            val game = games[page]
            val bestScore = uiState.highScores[game] ?: 0
            val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
            val scale = lerp(start = 0.94f, stop = 1f, fraction = 1f - pageOffset.coerceIn(0f, 1f))
            val alpha = lerp(start = 0.72f, stop = 1f, fraction = 1f - pageOffset.coerceIn(0f, 1f))

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .shadow(12.dp, RoundedCornerShape(24.dp), spotColor = game.accent)
                    .clip(RoundedCornerShape(24.dp))
                    .border(
                        width = 1.6.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(game.accent.copy(alpha = 0.92f), Color.White.copy(alpha = 0.35f))
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .clickable { onStartGame(game) }
                    .testTag("carousel_slide_${game.storageKey}")
            ) {
                // Subtle hero artwork background slowly panning left <-> right while text/buttons stay fixed
                AsyncImage(
                    model = R.drawable.img_party_hero_1798656251028,
                    contentDescription = s.gameTitles[game].orEmpty(),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = 1.24f
                            scaleY = 1.24f
                            translationX = heroPanFraction * size.width * 0.085f
                        }
                        .alpha(0.36f)
                )

                // Rich game-accented gradient scrim
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xEE0C1026),
                                    Color(0xDD111738),
                                    game.accent.copy(alpha = 0.42f)
                                )
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Text info & CTA
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Player mode badge + optional best score
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PlayerId.entries.forEach { p ->
                                    val isActive = if (uiState.playerCount == 1) p == PlayerId.RED else p.index < uiState.playerCount
                                    Box(
                                        modifier = Modifier
                                            .size(if (isActive) 9.dp else 7.dp)
                                            .clip(CircleShape)
                                            .background(p.color.copy(alpha = if (isActive) 1f else 0.35f))
                                    )
                                }
                                Text(
                                    text = if (uiState.playerCount == 1) s.soloVsBots else s.multiplayerLocal,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (uiState.playerCount == 1 && bestScore > 0) {
                                    Text(
                                        text = "★ $bestScore",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArcadeGold,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }

                            Text(
                                text = s.gameTitles[game].orEmpty(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = s.gameDescs[game].orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = game.accent
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = s.actionPlay,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArcadeBgDeep,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = ArcadeBgDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    // Vivid mini-game visual preview card
                    Box(
                        modifier = Modifier
                            .size(width = 122.dp, height = 104.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xCC070A18))
                            .border(1.4.dp, game.accent.copy(alpha = 0.72f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        GameMiniArt(gameType = game)
                    }
                }
            }
        }

        // Interactive dot indicators that update smoothly when swiping
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            games.forEachIndexed { index, game ->
                val isSelected = pagerState.currentPage == index
                val dotWidth by animateDpAsState(
                    targetValue = if (isSelected) 24.dp else 8.dp,
                    animationSpec = tween(durationMillis = 280),
                    label = "carousel_dot_width"
                )
                val dotColor by animateColorAsState(
                    targetValue = if (isSelected) game.accent else cs.outline.copy(alpha = 0.65f),
                    animationSpec = tween(durationMillis = 280),
                    label = "carousel_dot_color"
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable {
                            scope.launch { pagerState.animateScrollToPage(index) }
                        }
                        .semantics { contentDescription = s.gameTitles[game].orEmpty() }
                        .testTag("carousel_dot_$index")
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = dotWidth, height = 8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                }
            }
        }
    }
}

@Composable
private fun GameSelectionCard(
    gameType: GameType,
    bestScore: Int,
    showBest: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surface,
        border = BorderStroke(1.5.dp, gameType.accent.copy(alpha = 0.6f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .clickable { onClick() }
            .testTag("game_card_${gameType.storageKey}")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(gameType.accent.copy(alpha = if (isDark) 0.16f else 0.12f), cs.surface)
                    )
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isDark) ArcadeBgDeep.copy(alpha = 0.72f) else Color(0xFF1A2044).copy(alpha = 0.90f)),
                contentAlignment = Alignment.Center
            ) {
                GameMiniArt(gameType = gameType)
            }

            Text(
                text = s.gameTitles[gameType].orEmpty(),
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = s.gameDescs[gameType].orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.height(38.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBest && bestScore > 0) {
                    Text(
                        text = "★ $bestScore",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArcadeGold,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Spacer(Modifier.width(4.dp))
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = gameType.accent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = s.actionPlay,
                            style = MaterialTheme.typography.labelLarge,
                            color = ArcadeBgDeep
                        )
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = ArcadeBgDeep,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WideGameSelectionCard(
    gameType: GameType,
    bestScore: Int,
    modeBadge: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalStrings.current
    val cs = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cs.surface,
        border = BorderStroke(1.6.dp, gameType.accent.copy(alpha = 0.72f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .clickable { onClick() }
            .testTag("game_card_${gameType.storageKey}")
    ) {
        Row(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            gameType.accent.copy(alpha = if (isDark) 0.22f else 0.14f),
                            cs.surface
                        )
                    )
                )
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(width = 104.dp, height = 84.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isDark) ArcadeBgDeep.copy(alpha = 0.80f) else Color(0xFF1A2044).copy(alpha = 0.92f))
                    .border(1.2.dp, gameType.accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                GameMiniArt(gameType = gameType)
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = s.gameTitles[gameType].orEmpty(),
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onSurface,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = gameType.accent.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, gameType.accent.copy(alpha = 0.65f))
                    ) {
                        Text(
                            text = modeBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = gameType.accent,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }

                Text(
                    text = s.gameDescs[gameType].orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (bestScore > 0) {
                        Text(
                            text = "★ $bestScore",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArcadeGold,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Spacer(Modifier.width(4.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = gameType.accent
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = s.actionPlay,
                                style = MaterialTheme.typography.labelLarge,
                                color = ArcadeBgDeep
                            )
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                tint = ArcadeBgDeep,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GameMiniArt(gameType: GameType) {
    Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        when (gameType) {
            GameType.SNAKE -> {
                val path = Path().apply {
                    moveTo(w * 0.14f, h * 0.72f)
                    lineTo(w * 0.36f, h * 0.72f)
                    lineTo(w * 0.36f, h * 0.32f)
                    lineTo(w * 0.68f, h * 0.32f)
                }
                drawPath(
                    path = path,
                    color = Color(0xFF00E676),
                    style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                )
                drawCircle(Color(0xFF00E676), radius = 7.dp.toPx(), center = Offset(w * 0.68f, h * 0.32f))
                drawCircle(Color(0xFF070914), radius = 2.dp.toPx(), center = Offset(w * 0.70f, h * 0.28f))
                drawCircle(Color(0xFFFF3B5C), radius = 5.dp.toPx(), center = Offset(w * 0.85f, h * 0.56f))
            }
            GameType.SUMO -> {
                val rr = h * 0.50f
                // Mini sandy dohyo floor
                drawCircle(Color(0xFFDFBE84), radius = rr, center = Offset(cx, cy))
                drawCircle(Color(0xFFF5DE9A), radius = rr, center = Offset(cx, cy), style = Stroke(width = 3.5.dp.toPx()))
                drawCircle(Color(0x88FFFFFF), radius = rr * 0.36f, center = Offset(cx, cy), style = Stroke(width = 1.5.dp.toPx()))
                // Two cute mini wrestlers facing off
                val r1 = Offset(cx - 14.dp.toPx(), cy + 1.dp.toPx())
                val r2 = Offset(cx + 14.dp.toPx(), cy - 1.dp.toPx())
                drawCircle(Color(0xFFF1B98F), radius = 10.dp.toPx(), center = r1)
                drawCircle(Color(0xFFFF3B5C), radius = 10.dp.toPx(), center = r1, style = Stroke(width = 2.5.dp.toPx()))
                drawCircle(Color(0xFF1F1A24), radius = 4.5.dp.toPx(), center = Offset(r1.x - 1.5.dp.toPx(), r1.y))
                drawCircle(Color(0xFFF1B98F), radius = 10.dp.toPx(), center = r2)
                drawCircle(Color(0xFF29B6F6), radius = 10.dp.toPx(), center = r2, style = Stroke(width = 2.5.dp.toPx()))
                drawCircle(Color(0xFF1F1A24), radius = 4.5.dp.toPx(), center = Offset(r2.x + 1.5.dp.toPx(), r2.y))
                // Clash spark
                drawCircle(Color(0xFFFFE57F), radius = 3.8.dp.toPx(), center = Offset(cx, cy))
            }
            GameType.TERRITORY_PAINT -> {
                val cols = 4
                val rows = 3
                val cw = (w * 0.72f) / cols
                val ch = (h * 0.78f) / rows
                val ox = w * 0.14f
                val oy = h * 0.11f
                val palette = listOf(
                    Color(0xFFFF3B5C), Color(0xFFFF3B5C), Color(0xFF29B6F6), Color(0xFF29B6F6),
                    Color(0xFFFF3B5C), Color(0xFF00E676), Color(0xFF00E676), Color(0xFF29B6F6),
                    Color(0xFFFFD54F), Color(0xFFFFD54F), Color(0xFF00E676), Color(0xFFFFD54F)
                )
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        drawRoundRect(
                            color = palette[r * cols + c].copy(alpha = 0.88f),
                            topLeft = Offset(ox + c * cw + 2.dp.toPx(), oy + r * ch + 2.dp.toPx()),
                            size = Size(cw - 4.dp.toPx(), ch - 4.dp.toPx()),
                            cornerRadius = CornerRadius(4.dp.toPx())
                        )
                    }
                }
                drawCircle(Color.White, radius = 6.dp.toPx(), center = Offset(cx, cy))
            }
            GameType.TAP_RACE -> {
                val barH = 9.dp.toPx()
                val startX = w * 0.12f
                val maxW = w * 0.68f
                val ys = listOf(h * 0.24f, h * 0.50f, h * 0.76f)
                val colors = listOf(Color(0xFFFF3B5C), Color(0xFF29B6F6), Color(0xFFFFD54F))
                val fracs = listOf(0.84f, 0.58f, 0.42f)
                ys.forEachIndexed { idx, y ->
                    drawRoundRect(
                        color = Color(0x22FFFFFF),
                        topLeft = Offset(startX, y - barH / 2f),
                        size = Size(maxW, barH),
                        cornerRadius = CornerRadius(barH / 2f)
                    )
                    drawRoundRect(
                        color = colors[idx],
                        topLeft = Offset(startX, y - barH / 2f),
                        size = Size(maxW * fracs[idx], barH),
                        cornerRadius = CornerRadius(barH / 2f)
                    )
                }
                drawLine(Color.White, Offset(startX + maxW + 6.dp.toPx(), h * 0.12f), Offset(startX + maxW + 6.dp.toPx(), h * 0.88f), 3.dp.toPx())
            }
            GameType.TABLE_HOCKEY -> {
                drawLine(Color(0x5500E5FF), Offset(cx, h * 0.08f), Offset(cx, h * 0.92f), 2.dp.toPx())
                drawCircle(Color(0x4400E5FF), radius = h * 0.30f, center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                drawCircle(Color(0xFFFF3B5C), radius = 10.dp.toPx(), center = Offset(w * 0.22f, cy))
                drawCircle(Color.White, radius = 4.5.dp.toPx(), center = Offset(w * 0.22f, cy))
                drawCircle(Color(0xFF29B6F6), radius = 10.dp.toPx(), center = Offset(w * 0.78f, cy))
                drawCircle(Color.White, radius = 4.5.dp.toPx(), center = Offset(w * 0.78f, cy))
                drawCircle(Color(0xFF00E5FF), radius = 6.dp.toPx(), center = Offset(cx + 4.dp.toPx(), cy - 6.dp.toPx()))
            }
            GameType.CHICKEN_STEAL -> {
                // Golden center pen
                drawCircle(Color(0x33FFB300), radius = h * 0.44f, center = Offset(cx, cy))
                drawCircle(Color(0xFFFFB300), radius = h * 0.44f, center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                // Cute golden chicks inside
                listOf(
                    Offset(cx - 7.dp.toPx(), cy - 4.dp.toPx()),
                    Offset(cx + 6.dp.toPx(), cy + 5.dp.toPx()),
                    Offset(cx + 4.dp.toPx(), cy - 7.dp.toPx())
                ).forEach { cPos ->
                    drawCircle(Color(0xFFFFE57F), radius = 5.5.dp.toPx(), center = cPos)
                    drawCircle(Color(0xFFFF6D3A), radius = 2.dp.toPx(), center = Offset(cPos.x + 4.dp.toPx(), cPos.y))
                }
                // Corner stashes
                drawCircle(Color(0xFFFF3B5C), radius = 7.dp.toPx(), center = Offset(w * 0.16f, h * 0.78f))
                drawCircle(Color(0xFF29B6F6), radius = 7.dp.toPx(), center = Offset(w * 0.84f, h * 0.22f))
            }
            GameType.TIC_TAC_TOE -> {
                val side = minOf(w, h) * 0.88f
                val ox = cx - side / 2f
                val oy = cy - side / 2f
                val cell = side / 3f
                val gridColor = Color(0x66FFFFFF)
                val gridStroke = 2.dp.toPx()
                for (i in 1..2) {
                    drawLine(gridColor, Offset(ox + cell * i, oy), Offset(ox + cell * i, oy + side), gridStroke, StrokeCap.Round)
                    drawLine(gridColor, Offset(ox, oy + cell * i), Offset(ox + side, oy + cell * i), gridStroke, StrokeCap.Round)
                }
                val xPad = cell * 0.26f
                val xColor = Color(0xFFFF5C8A)
                val oColor = Color(0xFF29B6F6)
                val markStroke = 3.dp.toPx()
                // Diagonal winning X's across (0,0), (1,1), (2,2)
                for (k in 0..2) {
                    val left = ox + k * cell + xPad
                    val top = oy + k * cell + xPad
                    val right = ox + (k + 1) * cell - xPad
                    val bottom = oy + (k + 1) * cell - xPad
                    drawLine(xColor, Offset(left, top), Offset(right, bottom), markStroke, StrokeCap.Round)
                    drawLine(xColor, Offset(right, top), Offset(left, bottom), markStroke, StrokeCap.Round)
                }
                // Two crisp O's
                listOf(1 to 0, 0 to 2).forEach { (col, row) ->
                    drawCircle(
                        color = oColor,
                        radius = cell * 0.26f,
                        center = Offset(ox + (col + 0.5f) * cell, oy + (row + 0.5f) * cell),
                        style = Stroke(width = markStroke)
                    )
                }
                // Glowing golden strike-through line
                drawLine(
                    color = ArcadeGold,
                    start = Offset(ox + cell * 0.15f, oy + cell * 0.15f),
                    end = Offset(ox + side - cell * 0.15f, oy + side - cell * 0.15f),
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
