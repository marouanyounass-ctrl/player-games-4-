package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.BackgroundMusicEngine
import com.example.data.HighScoreStore
import com.example.firebase.authStateFlow
import com.example.firebase.isFirebaseConfigured
import com.example.firebase.signOutFromFirebase
import com.example.model.AppLanguage
import com.example.model.AppScreen
import com.example.model.GameType
import com.example.model.LocalPlayerNames
import com.example.model.LocalStrings
import com.example.model.LocalTournamentState
import com.example.model.stringsFor
import com.example.ui.PartyViewModel
import com.example.ui.components.AccessoriesDialog
import com.example.ui.components.CloudHistoryDialog
import com.example.ui.components.RoundResultOverlay
import com.example.ui.components.SettingsDialog
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.games.ChickenStealScreen
import com.example.ui.games.SnakeBattleScreen
import com.example.ui.games.SumoBumperScreen
import com.example.ui.games.TableHockeyScreen
import com.example.ui.games.TapRaceScreen
import com.example.ui.games.TerritoryPaintScreen
import com.example.ui.games.TicTacToeScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.PartyBattleTheme
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private lateinit var musicEngine: BackgroundMusicEngine

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        val store = HighScoreStore(applicationContext)
        musicEngine = BackgroundMusicEngine(initialEnabled = store.loadMusicEnabled())
        enableEdgeToEdge()
        setContent {
            val firebaseAvailable = remember { isFirebaseConfigured(applicationContext) }
            var showSplash by rememberSaveable { mutableStateOf(true) }
            var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }
            var updateDismissed by rememberSaveable { mutableStateOf(false) }

            LaunchedEffect(Unit) {
                availableUpdate = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_CODE)
            }

            AnimatedContent(
                targetState = showSplash,
                transitionSpec = {
                    (fadeIn(tween(480)) + scaleIn(tween(480), initialScale = 0.96f)) togetherWith
                        (fadeOut(tween(380)) + scaleOut(tween(380), targetScale = 1.05f))
                },
                label = "splash_transition"
            ) { isSplash ->
                if (isSplash) {
                    SplashShell(onEnter = { showSplash = false })
                } else if (!firebaseAvailable) {
                    key("guest_offline") {
                        AuthenticatedAppShell(
                            user = null,
                            firebaseAvailable = false,
                            onMusicEnabledChanged = { enabled -> musicEngine.setEnabled(enabled) },
                            onRequestSignIn = {}
                        )
                    }
                } else {
                    FirebaseAwareRoot(
                        onMusicEnabledChanged = { enabled -> musicEngine.setEnabled(enabled) }
                    )
                }
            }

            val pendingUpdate = availableUpdate
            if (!showSplash && pendingUpdate != null && !updateDismissed) {
                val savedLang = remember(showSplash) { AppLanguage.fromCode(store.loadLanguageCode()) }
                val savedDark = remember(showSplash) { store.loadDarkTheme() }
                val layoutDir = if (savedLang == AppLanguage.EN) LayoutDirection.Ltr else LayoutDirection.Rtl
                PartyBattleTheme(darkTheme = savedDark) {
                    CompositionLocalProvider(
                        LocalStrings provides stringsFor(savedLang),
                        LocalLayoutDirection provides layoutDir
                    ) {
                        UpdateAvailableDialog(
                            updateInfo = pendingUpdate,
                            onUpdate = {
                                updateDismissed = true
                                AppUpdateChecker.openUpdateInBrowser(
                                    context = this@MainActivity,
                                    downloadUrl = pendingUpdate.downloadUrl
                                )
                            },
                            onLater = { updateDismissed = true }
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::musicEngine.isInitialized) {
            musicEngine.resume()
        }
    }

    override fun onPause() {
        if (::musicEngine.isInitialized) {
            musicEngine.pause()
        }
        super.onPause()
    }

    override fun onStop() {
        if (::musicEngine.isInitialized) {
            musicEngine.pause()
        }
        super.onStop()
    }

    override fun onDestroy() {
        if (::musicEngine.isInitialized) {
            musicEngine.release()
        }
        super.onDestroy()
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun SplashShell(onEnter: () -> Unit) {
    val context = LocalContext.current
    val store = remember(context) { HighScoreStore(context.applicationContext) }
    val language = remember { AppLanguage.fromCode(store.loadLanguageCode()) }
    val isDarkTheme = remember { store.loadDarkTheme() }
    val layoutDir = if (language == AppLanguage.EN) LayoutDirection.Ltr else LayoutDirection.Rtl

    PartyBattleTheme(darkTheme = isDarkTheme) {
        CompositionLocalProvider(
            LocalStrings provides stringsFor(language),
            LocalLayoutDirection provides layoutDir
        ) {
            WelcomeScreen(
                onEnter = onEnter,
                autoAdvance = true,
                autoAdvanceMs = 2100L
            )
        }
    }
}

@Composable
private fun FirebaseAwareRoot(
    onMusicEnabledChanged: (Boolean) -> Unit
) {
    val auth = remember {
        runCatching { Firebase.auth }.getOrNull()
    }
    if (auth == null) {
        key("guest_fallback") {
            AuthenticatedAppShell(
                user = null,
                firebaseAvailable = false,
                onMusicEnabledChanged = onMusicEnabledChanged,
                onRequestSignIn = {}
            )
        }
        return
    }

    var activeUser by remember(auth) { mutableStateOf(auth.currentUser) }
    var guestMode by remember { mutableStateOf(false) }

    LaunchedEffect(auth) {
        auth.authStateFlow().collect { firebaseUser ->
            activeUser = firebaseUser
            if (firebaseUser != null) {
                guestMode = false
            }
        }
    }

    val user = activeUser
    if (user == null && !guestMode) {
        UnauthenticatedShell(
            onAuthSuccess = { signedInUser ->
                activeUser = signedInUser
                guestMode = false
            },
            onPlayAsGuest = { guestMode = true }
        )
    } else {
        val scopeKey = user?.uid ?: "guest_local"
        key(scopeKey) {
            AuthenticatedAppShell(
                user = user,
                firebaseAvailable = true,
                onMusicEnabledChanged = onMusicEnabledChanged,
                onRequestSignIn = { guestMode = false },
                onSignedOut = { activeUser = null }
            )
        }
    }
}

@Composable
private fun UnauthenticatedShell(
    onAuthSuccess: (FirebaseUser) -> Unit,
    onPlayAsGuest: () -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) { HighScoreStore(context.applicationContext) }
    var language by remember { mutableStateOf(AppLanguage.fromCode(store.loadLanguageCode())) }
    val isDarkTheme = remember { store.loadDarkTheme() }
    val layoutDir = if (language == AppLanguage.EN) LayoutDirection.Ltr else LayoutDirection.Rtl

    PartyBattleTheme(darkTheme = isDarkTheme) {
        CompositionLocalProvider(
            LocalStrings provides stringsFor(language),
            LocalLayoutDirection provides layoutDir
        ) {
            AuthScreen(
                language = language,
                onToggleLanguage = {
                    val next = if (language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
                    language = next
                    store.saveLanguageCode(next.code)
                },
                onAuthSuccess = onAuthSuccess,
                onPlayAsGuest = onPlayAsGuest
            )
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    user: FirebaseUser?,
    firebaseAvailable: Boolean,
    onMusicEnabledChanged: (Boolean) -> Unit,
    onRequestSignIn: () -> Unit,
    onSignedOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val store = remember(context) { HighScoreStore(context.applicationContext) }
    val isGuest = user == null || !firebaseAvailable
    val databaseId = remember(context, isGuest) {
        if (isGuest) null
        else {
            val resId = context.applicationContext.resources.getIdentifier(
                "firestore_database_id",
                "string",
                context.applicationContext.packageName
            )
            if (resId != 0) context.applicationContext.getString(resId) else null
        }
    }
    val scopeKey = user?.uid ?: "guest_local"
    val viewModel: PartyViewModel = viewModel(
        key = scopeKey,
        factory = PartyViewModel.factory(
            databaseId = databaseId,
            userId = user?.uid,
            userDisplayName = user?.displayName.orEmpty().ifBlank {
                user?.email?.substringBefore("@").orEmpty().ifBlank { "Player" }
            },
            userEmail = user?.email.orEmpty(),
            userPhotoUrl = user?.photoUrl?.toString().orEmpty()
        )
    )
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Guarantee all local player data is flushed synchronously whenever the app goes to background
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_PAUSE) {
                viewModel.flushLocalStateSync()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cloudProfileState by viewModel.cloudProfileState.collectAsStateWithLifecycle()
    val cloudHighScoresState by viewModel.cloudHighScoresState.collectAsStateWithLifecycle()
    val matchHistoryState by viewModel.matchHistoryState.collectAsStateWithLifecycle()

    // Keep the entire app strictly locked to portrait orientation
    LaunchedEffect(activity) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    val layoutDir = if (uiState.language == AppLanguage.EN) {
        LayoutDirection.Ltr
    } else {
        LayoutDirection.Rtl
    }

    val performSignOut: () -> Unit = {
        viewModel.flushLocalStateSync()
        viewModel.closeSettingsDialog()
        viewModel.closeCloudHistoryDialog()
        signOutFromFirebase(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = {
                store.clearLinkedAccount()
                onSignedOut()
            }
        )
    }

    PartyBattleTheme(darkTheme = uiState.isDarkTheme) {
        CompositionLocalProvider(
            LocalStrings provides stringsFor(uiState.language),
            LocalPlayerNames provides uiState.customPlayerNames,
            LocalTournamentState provides uiState.tournamentState,
            LocalLayoutDirection provides layoutDir
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = uiState.screen,
                    transitionSpec = {
                        (fadeIn(tween(360)) + scaleIn(tween(360), initialScale = 0.96f)) togetherWith
                            (fadeOut(tween(260)))
                    },
                    label = "screen_transition"
                ) { screen ->
                    when (screen) {
                        is AppScreen.Welcome -> {
                            WelcomeScreen(
                                onEnter = viewModel::enterMenuFromWelcome,
                                autoAdvance = false
                            )
                        }

                        is AppScreen.Menu -> {
                            MainMenuScreen(
                                uiState = uiState,
                                onSelectPlayerCount = viewModel::setPlayerCount,
                                onSelectAiDifficulty = viewModel::setAiDifficulty,
                                onSelectTournamentFormat = viewModel::setTournamentFormat,
                                onStartGame = viewModel::startGame,
                                onToggleTabletop = viewModel::toggleTabletopMode,
                                onOpenAccessories = viewModel::openAccessoriesDialog,
                            onOpenCloudHistory = {
                                if (isGuest) {
                                    if (firebaseAvailable) onRequestSignIn()
                                } else {
                                    viewModel.openCloudHistoryDialog()
                                }
                            },
                            onOpenSettings = viewModel::openSettingsDialog,
                            onResetWins = viewModel::resetSessionWins,
                            cloudUserLabel = user?.displayName?.ifBlank { null }
                                ?: user?.email?.ifBlank { null },
                            isGuest = isGuest,
                            showSignInAction = isGuest && firebaseAvailable
                        )
                    }

                    is AppScreen.Playing -> {
                        BackHandler { viewModel.goHome() }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            key(screen.gameType, screen.roundToken) {
                                when (screen.gameType) {
                                    GameType.SNAKE -> SnakeBattleScreen(
                                        playerCount = uiState.playerCount,
                                        aiDifficulty = uiState.aiDifficulty,
                                        snakeStyles = uiState.snakeStyles,
                                        tabletopMode = uiState.tabletopMode,
                                        soundEnabled = uiState.soundEnabled,
                                        soundEngine = viewModel.soundEngine,
                                        onHome = viewModel::goHome,
                                        onRestart = viewModel::restartCurrentGame,
                                        onToggleSound = viewModel::toggleSound,
                                        onToggleTabletop = viewModel::toggleTabletopMode,
                                        onRoundFinished = viewModel::recordRoundResult
                                    )

                                    GameType.SUMO -> SumoBumperScreen(
                                        playerCount = uiState.playerCount,
                                        aiDifficulty = uiState.aiDifficulty,
                                        sumoStyles = uiState.sumoStyles,
                                        tabletopMode = uiState.tabletopMode,
                                        soundEnabled = uiState.soundEnabled,
                                        soundEngine = viewModel.soundEngine,
                                        onHome = viewModel::goHome,
                                        onRestart = viewModel::restartCurrentGame,
                                        onToggleSound = viewModel::toggleSound,
                                        onToggleTabletop = viewModel::toggleTabletopMode,
                                        onRoundFinished = viewModel::recordRoundResult
                                    )

                                    GameType.TERRITORY_PAINT -> TerritoryPaintScreen(
                                        playerCount = uiState.playerCount,
                                        aiDifficulty = uiState.aiDifficulty,
                                        paintStyles = uiState.paintStyles,
                                        tabletopMode = uiState.tabletopMode,
                                        soundEnabled = uiState.soundEnabled,
                                        soundEngine = viewModel.soundEngine,
                                        onHome = viewModel::goHome,
                                        onRestart = viewModel::restartCurrentGame,
                                        onToggleSound = viewModel::toggleSound,
                                        onToggleTabletop = viewModel::toggleTabletopMode,
                                        onRoundFinished = viewModel::recordRoundResult
                                    )

                                    GameType.TAP_RACE -> TapRaceScreen(
                                        playerCount = uiState.playerCount,
                                        aiDifficulty = uiState.aiDifficulty,
                                        raceStyles = uiState.raceStyles,
                                        tabletopMode = uiState.tabletopMode,
                                        soundEnabled = uiState.soundEnabled,
                                        soundEngine = viewModel.soundEngine,
                                        onHome = viewModel::goHome,
                                        onRestart = viewModel::restartCurrentGame,
                                        onToggleSound = viewModel::toggleSound,
                                        onToggleTabletop = viewModel::toggleTabletopMode,
                                        onRoundFinished = viewModel::recordRoundResult
                                    )

                                    GameType.TABLE_HOCKEY -> TableHockeyScreen(
                                        playerCount = uiState.playerCount,
                                        aiDifficulty = uiState.aiDifficulty,
                                        hockeyStyles = uiState.hockeyStyles,
                                        tabletopMode = uiState.tabletopMode,
                                        soundEnabled = uiState.soundEnabled,
                                        soundEngine = viewModel.soundEngine,
                                        onHome = viewModel::goHome,
                                        onRestart = viewModel::restartCurrentGame,
                                        onToggleSound = viewModel::toggleSound,
                                        onToggleTabletop = viewModel::toggleTabletopMode,
                                        onRoundFinished = viewModel::recordRoundResult
                                    )

                                    GameType.CHICKEN_STEAL -> ChickenStealScreen(
                                        playerCount = uiState.playerCount,
                                        aiDifficulty = uiState.aiDifficulty,
                                        tabletopMode = uiState.tabletopMode,
                                        soundEnabled = uiState.soundEnabled,
                                        soundEngine = viewModel.soundEngine,
                                        onHome = viewModel::goHome,
                                        onRestart = viewModel::restartCurrentGame,
                                        onToggleSound = viewModel::toggleSound,
                                        onToggleTabletop = viewModel::toggleTabletopMode,
                                        onRoundFinished = viewModel::recordRoundResult
                                    )

                                    GameType.TIC_TAC_TOE -> TicTacToeScreen(
                                        playerCount = if (uiState.playerCount >= 2) 2 else 1,
                                        aiDifficulty = uiState.aiDifficulty,
                                        tabletopMode = uiState.tabletopMode,
                                        soundEnabled = uiState.soundEnabled,
                                        soundEngine = viewModel.soundEngine,
                                        hapticEngine = viewModel.hapticEngine,
                                        onHome = viewModel::goHome,
                                        onRestart = viewModel::restartCurrentGame,
                                        onToggleSound = viewModel::toggleSound,
                                        onToggleTabletop = viewModel::toggleTabletopMode,
                                        onRoundFinished = viewModel::recordRoundResult
                                    )
                                }
                            }
                        }

                        val result = uiState.lastResult
                        if (result != null) {
                            RoundResultOverlay(
                                result = result,
                                sessionWins = uiState.sessionWins,
                                tournamentState = uiState.tournamentState,
                                onReplay = viewModel::restartCurrentGame,
                                onNextGame = viewModel::startNextGame,
                                onHome = viewModel::goHome
                            )
                        }
                    }
                    }
                }

                if (uiState.showAccessoriesDialog) {
                    AccessoriesDialog(
                        snakeStyles = uiState.snakeStyles,
                        sumoStyles = uiState.sumoStyles,
                        raceStyles = uiState.raceStyles,
                        paintStyles = uiState.paintStyles,
                        hockeyStyles = uiState.hockeyStyles,
                        onSelectSnakeColor = viewModel::setSnakeColor,
                        onSelectSnakePattern = viewModel::setSnakePattern,
                        onSelectSnakeAccessory = viewModel::setSnakeAccessory,
                        onSelectSumoColor = viewModel::setSumoColor,
                        onSelectSumoAccessory = viewModel::setSumoAccessory,
                        onSelectRaceColor = viewModel::setRaceColor,
                        onSelectRaceVehicle = viewModel::setRaceVehicle,
                        onSelectPaintColor = viewModel::setPaintColor,
                        onSelectPaintAccessory = viewModel::setPaintAccessory,
                        onSelectHockeyColor = viewModel::setHockeyColor,
                        onSelectHockeyAccessory = viewModel::setHockeyAccessory,
                        onDismiss = viewModel::closeAccessoriesDialog
                    )
                }

                if (uiState.showCloudHistoryDialog && !isGuest) {
                    CloudHistoryDialog(
                        userEmail = user?.email,
                        userDisplayName = user?.displayName,
                        profileState = cloudProfileState,
                        highScoresState = cloudHighScoresState,
                        matchHistoryState = matchHistoryState,
                        onDeleteMatch = viewModel::deleteMatchRecord,
                        onDismiss = viewModel::closeCloudHistoryDialog
                    )
                }

                if (uiState.showSettingsDialog) {
                    SettingsDialog(
                        language = uiState.language,
                        isDarkTheme = uiState.isDarkTheme,
                        soundEnabled = uiState.soundEnabled,
                        musicEnabled = uiState.musicEnabled,
                        vibrationEnabled = uiState.vibrationEnabled,
                        aiDifficulty = uiState.aiDifficulty,
                        customPlayerNames = uiState.customPlayerNames,
                        onSelectLanguage = viewModel::setLanguage,
                        onSelectTheme = viewModel::setDarkTheme,
                        onSelectAiDifficulty = viewModel::setAiDifficulty,
                        onPlayerNameChange = viewModel::setCustomPlayerName,
                        onToggleSound = viewModel::toggleSound,
                        onToggleMusic = {
                            val nextEnabled = viewModel.toggleMusic()
                            onMusicEnabledChanged(nextEnabled)
                        },
                        onToggleVibration = viewModel::toggleVibration,
                        userDisplayName = user?.displayName,
                        userEmail = user?.email,
                        isGuest = isGuest,
                        onRequestSignIn = if (isGuest && firebaseAvailable) {
                            {
                                viewModel.closeSettingsDialog()
                                onRequestSignIn()
                            }
                        } else null,
                        onSignOut = if (isGuest) null else performSignOut,
                        onDismiss = viewModel::closeSettingsDialog
                    )
                }
            }
        }
    }
}
