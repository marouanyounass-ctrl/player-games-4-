package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppLanguage
import com.example.model.AppScreen
import com.example.model.GameType
import com.example.model.LocalPlayerNames
import com.example.model.LocalStrings
import com.example.model.LocalTournamentState
import com.example.model.stringsFor
import com.example.ui.PartyViewModel
import com.example.ui.components.AccessoriesDialog
import com.example.ui.components.MusicPlayerDialog
import com.example.ui.components.RoundResultOverlay
import com.example.ui.components.SettingsDialog
import com.example.ui.games.ChickenStealScreen
import com.example.ui.games.SnakeBattleScreen
import com.example.ui.games.SumoBumperScreen
import com.example.ui.games.TableHockeyScreen
import com.example.ui.games.TapRaceScreen
import com.example.ui.games.TerritoryPaintScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.PartyBattleTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PartyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val layoutDir = if (uiState.language == AppLanguage.EN) {
                LayoutDirection.Ltr
            } else {
                LayoutDirection.Rtl
            }

            PartyBattleTheme(darkTheme = uiState.isDarkTheme) {
                CompositionLocalProvider(
                    LocalStrings provides stringsFor(uiState.language),
                    LocalPlayerNames provides uiState.customPlayerNames,
                    LocalTournamentState provides uiState.tournamentState,
                    LocalLayoutDirection provides layoutDir
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (val screen = uiState.screen) {
                            is AppScreen.Welcome -> {
                                WelcomeScreen(onEnter = viewModel::enterMenuFromWelcome)
                            }

                            is AppScreen.Menu -> {
                                MainMenuScreen(
                                    uiState = uiState,
                                    onSelectPlayerCount = viewModel::setPlayerCount,
                                    onSelectAiDifficulty = viewModel::setAiDifficulty,
                                    onSelectTournamentFormat = viewModel::setTournamentFormat,
                                    onStartGame = viewModel::startGame,
                                    onToggleTabletop = viewModel::toggleTabletopMode,
                                    onOpenMusic = viewModel::openMusicDialog,
                                    onOpenAccessories = viewModel::openAccessoriesDialog,
                                    onOpenSettings = viewModel::openSettingsDialog,
                                    onResetWins = viewModel::resetSessionWins
                                )
                            }

                            is AppScreen.Playing -> {
                                BackHandler { viewModel.goHome() }

                                // Keep physical game arena & corner controls anchored in LTR
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    key(screen.gameType, screen.roundToken) {
                                        when (screen.gameType) {
                                            GameType.SNAKE -> SnakeBattleScreen(
                                                playerCount = uiState.playerCount,
                                                aiDifficulty = uiState.aiDifficulty,
                                                snakeStyles = uiState.snakeStyles,
                                                tabletopMode = uiState.tabletopMode,
                                                soundEnabled = uiState.soundEnabled,
                                                musicPlaying = uiState.musicPlaying,
                                                soundEngine = viewModel.soundEngine,
                                                onHome = viewModel::goHome,
                                                onRestart = viewModel::restartCurrentGame,
                                                onToggleSound = viewModel::toggleSound,
                                                onToggleTabletop = viewModel::toggleTabletopMode,
                                                onOpenMusic = viewModel::openMusicDialog,
                                                onRoundFinished = viewModel::recordRoundResult
                                            )

                                            GameType.SUMO -> SumoBumperScreen(
                                                playerCount = uiState.playerCount,
                                                aiDifficulty = uiState.aiDifficulty,
                                                sumoStyles = uiState.sumoStyles,
                                                tabletopMode = uiState.tabletopMode,
                                                soundEnabled = uiState.soundEnabled,
                                                musicPlaying = uiState.musicPlaying,
                                                soundEngine = viewModel.soundEngine,
                                                onHome = viewModel::goHome,
                                                onRestart = viewModel::restartCurrentGame,
                                                onToggleSound = viewModel::toggleSound,
                                                onToggleTabletop = viewModel::toggleTabletopMode,
                                                onOpenMusic = viewModel::openMusicDialog,
                                                onRoundFinished = viewModel::recordRoundResult
                                            )

                                            GameType.TERRITORY_PAINT -> TerritoryPaintScreen(
                                                playerCount = uiState.playerCount,
                                                aiDifficulty = uiState.aiDifficulty,
                                                paintStyles = uiState.paintStyles,
                                                tabletopMode = uiState.tabletopMode,
                                                soundEnabled = uiState.soundEnabled,
                                                musicPlaying = uiState.musicPlaying,
                                                soundEngine = viewModel.soundEngine,
                                                onHome = viewModel::goHome,
                                                onRestart = viewModel::restartCurrentGame,
                                                onToggleSound = viewModel::toggleSound,
                                                onToggleTabletop = viewModel::toggleTabletopMode,
                                                onOpenMusic = viewModel::openMusicDialog,
                                                onRoundFinished = viewModel::recordRoundResult
                                            )

                                            GameType.TAP_RACE -> TapRaceScreen(
                                                playerCount = uiState.playerCount,
                                                aiDifficulty = uiState.aiDifficulty,
                                                raceStyles = uiState.raceStyles,
                                                tabletopMode = uiState.tabletopMode,
                                                soundEnabled = uiState.soundEnabled,
                                                musicPlaying = uiState.musicPlaying,
                                                soundEngine = viewModel.soundEngine,
                                                onHome = viewModel::goHome,
                                                onRestart = viewModel::restartCurrentGame,
                                                onToggleSound = viewModel::toggleSound,
                                                onToggleTabletop = viewModel::toggleTabletopMode,
                                                onOpenMusic = viewModel::openMusicDialog,
                                                onRoundFinished = viewModel::recordRoundResult
                                            )

                                            GameType.TABLE_HOCKEY -> TableHockeyScreen(
                                                playerCount = uiState.playerCount,
                                                aiDifficulty = uiState.aiDifficulty,
                                                hockeyStyles = uiState.hockeyStyles,
                                                tabletopMode = uiState.tabletopMode,
                                                soundEnabled = uiState.soundEnabled,
                                                musicPlaying = uiState.musicPlaying,
                                                soundEngine = viewModel.soundEngine,
                                                onHome = viewModel::goHome,
                                                onRestart = viewModel::restartCurrentGame,
                                                onToggleSound = viewModel::toggleSound,
                                                onToggleTabletop = viewModel::toggleTabletopMode,
                                                onOpenMusic = viewModel::openMusicDialog,
                                                onRoundFinished = viewModel::recordRoundResult
                                            )

                                            GameType.CHICKEN_STEAL -> ChickenStealScreen(
                                                playerCount = uiState.playerCount,
                                                aiDifficulty = uiState.aiDifficulty,
                                                tabletopMode = uiState.tabletopMode,
                                                soundEnabled = uiState.soundEnabled,
                                                musicPlaying = uiState.musicPlaying,
                                                soundEngine = viewModel.soundEngine,
                                                onHome = viewModel::goHome,
                                                onRestart = viewModel::restartCurrentGame,
                                                onToggleSound = viewModel::toggleSound,
                                                onToggleTabletop = viewModel::toggleTabletopMode,
                                                onOpenMusic = viewModel::openMusicDialog,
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

                        if (uiState.showMusicDialog) {
                            MusicPlayerDialog(
                                isPlaying = uiState.musicPlaying,
                                volume = uiState.musicVolume,
                                currentTrack = uiState.currentTrack,
                                onTogglePlayPause = viewModel::toggleMusicPlayback,
                                onSkipNext = viewModel::skipToNextTrack,
                                onVolumeChange = viewModel::setMusicVolume,
                                onSelectTrack = viewModel::selectMusicTrack,
                                onDismiss = viewModel::closeMusicDialog
                            )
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

                        if (uiState.showSettingsDialog) {
                            SettingsDialog(
                                language = uiState.language,
                                isDarkTheme = uiState.isDarkTheme,
                                soundEnabled = uiState.soundEnabled,
                                aiDifficulty = uiState.aiDifficulty,
                                customPlayerNames = uiState.customPlayerNames,
                                onSelectLanguage = viewModel::setLanguage,
                                onSelectTheme = viewModel::setDarkTheme,
                                onSelectAiDifficulty = viewModel::setAiDifficulty,
                                onPlayerNameChange = viewModel::setCustomPlayerName,
                                onToggleSound = viewModel::toggleSound,
                                onDismiss = viewModel::closeSettingsDialog
                            )
                        }
                    }
                }
            }
        }
    }
}
