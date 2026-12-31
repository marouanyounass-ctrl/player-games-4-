package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.audio.MusicPlayerEngine
import com.example.audio.MusicTrackId
import com.example.audio.SoundEngine
import com.example.data.HighScoreStore
import com.example.model.AiDifficulty
import com.example.model.AppLanguage
import com.example.model.AppScreen
import com.example.model.GameType
import com.example.model.HockeyAccessory
import com.example.model.HockeyStyle
import com.example.model.PaintAccessory
import com.example.model.PaintStyle
import com.example.model.PartyUiState
import com.example.model.PlayerId
import com.example.model.RaceStyle
import com.example.model.RaceVehicleType
import com.example.model.RoundResult
import com.example.model.SnakeAccessory
import com.example.model.SnakeColorOption
import com.example.model.SnakePattern
import com.example.model.SnakeStyle
import com.example.model.SumoAccessory
import com.example.model.SumoStyle
import com.example.model.TournamentFormat
import com.example.model.TournamentState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class PartyViewModel(application: Application) : AndroidViewModel(application) {
    private val store = HighScoreStore(application)
    val soundEngine = SoundEngine(enabled = store.loadSoundEnabled())

    private var roundCounter = 0

    private val _uiState = MutableStateFlow(
        PartyUiState(
            screen = AppScreen.Welcome,
            playerCount = 2,
            aiDifficulty = store.loadAiDifficulty(),
            customPlayerNames = store.loadCustomPlayerNames(),
            snakeStyles = store.loadSnakeStyles(),
            sumoStyles = store.loadSumoStyles(),
            raceStyles = store.loadRaceStyles(),
            paintStyles = store.loadPaintStyles(),
            hockeyStyles = store.loadHockeyStyles(),
            tabletopMode = store.loadTabletopMode(),
            soundEnabled = store.loadSoundEnabled(),
            language = AppLanguage.fromCode(store.loadLanguageCode()),
            isDarkTheme = store.loadDarkTheme(),
            musicPlaying = true,
            musicVolume = 0.30f,
            currentTrack = MusicTrackId.TRACK_1,
            highScores = store.loadHighScores()
        )
    )
    val uiState: StateFlow<PartyUiState> = _uiState.asStateFlow()

    val musicEngine = MusicPlayerEngine(application) { track ->
        _uiState.update { it.copy(currentTrack = track) }
    }

    init {
        // Sync persisted volume and start original sequential music (1 -> 2 -> 3 -> 1) automatically
        _uiState.update { it.copy(musicVolume = musicEngine.volume) }
        musicEngine.play()
        _uiState.update { it.copy(musicPlaying = musicEngine.isPlaying, currentTrack = musicEngine.currentTrack) }
    }

    fun enterMenuFromWelcome() {
        soundEngine.playTap()
        _uiState.update { it.copy(screen = AppScreen.Menu) }
    }

    fun openSettingsDialog() {
        soundEngine.playTap()
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun closeSettingsDialog() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun openAccessoriesDialog() {
        soundEngine.playTap()
        _uiState.update { it.copy(showAccessoriesDialog = true) }
    }

    fun closeAccessoriesDialog() {
        _uiState.update { it.copy(showAccessoriesDialog = false) }
    }

    fun setLanguage(language: AppLanguage) {
        soundEngine.playTap()
        store.saveLanguageCode(language.code)
        _uiState.update { it.copy(language = language) }
    }

    fun setDarkTheme(isDark: Boolean) {
        soundEngine.playTap()
        store.saveDarkTheme(isDark)
        _uiState.update { it.copy(isDarkTheme = isDark) }
    }

    fun setAiDifficulty(difficulty: AiDifficulty) {
        soundEngine.playTap()
        store.saveAiDifficulty(difficulty)
        _uiState.update { it.copy(aiDifficulty = difficulty) }
    }

    fun setCustomPlayerName(id: PlayerId, name: String) {
        val cleaned = name.take(16)
        store.saveCustomPlayerName(id, cleaned)
        _uiState.update { state ->
            val updated = state.customPlayerNames.toMutableMap()
            updated[id] = cleaned.trim()
            state.copy(customPlayerNames = updated)
        }
    }

    fun setSnakeColor(id: PlayerId, color: SnakeColorOption) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.snakeStyles.toMutableMap()
            val currentStyle = updated[id] ?: SnakeStyle(color, SnakeAccessory.NONE)
            val prevOwner = updated.entries.firstOrNull { it.key != id && it.value.color == color }?.key
            if (prevOwner != null) {
                // Swap colors cleanly so two players never end up with identical snakes
                val prevStyle = updated[prevOwner]!!
                val swappedPrev = prevStyle.copy(color = currentStyle.color)
                updated[prevOwner] = swappedPrev
                store.saveSnakeStyle(prevOwner, swappedPrev)
            }
            val nextStyle = currentStyle.copy(color = color)
            updated[id] = nextStyle
            store.saveSnakeStyle(id, nextStyle)
            state.copy(snakeStyles = updated)
        }
    }

    fun setSnakeAccessory(id: PlayerId, accessory: SnakeAccessory) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.snakeStyles.toMutableMap()
            val currentStyle = updated[id] ?: SnakeStyle(SnakeColorOption.RED, SnakeAccessory.NONE)
            val nextStyle = currentStyle.copy(accessory = accessory)
            updated[id] = nextStyle
            store.saveSnakeStyle(id, nextStyle)
            state.copy(snakeStyles = updated)
        }
    }

    fun setSnakePattern(id: PlayerId, pattern: SnakePattern) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.snakeStyles.toMutableMap()
            val currentStyle = updated[id] ?: SnakeStyle(SnakeColorOption.RED, SnakeAccessory.NONE, pattern)
            val nextStyle = currentStyle.copy(pattern = pattern)
            updated[id] = nextStyle
            store.saveSnakeStyle(id, nextStyle)
            state.copy(snakeStyles = updated)
        }
    }

    fun setSumoColor(id: PlayerId, color: SnakeColorOption) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.sumoStyles.toMutableMap()
            val currentStyle = updated[id] ?: SumoStyle(color, SumoAccessory.NONE)
            val prevOwner = updated.entries.firstOrNull { it.key != id && it.value.color == color }?.key
            if (prevOwner != null) {
                val prevStyle = updated[prevOwner]!!
                val swappedPrev = prevStyle.copy(color = currentStyle.color)
                updated[prevOwner] = swappedPrev
                store.saveSumoStyle(prevOwner, swappedPrev)
            }
            val nextStyle = currentStyle.copy(color = color)
            updated[id] = nextStyle
            store.saveSumoStyle(id, nextStyle)
            state.copy(sumoStyles = updated)
        }
    }

    fun setSumoAccessory(id: PlayerId, accessory: SumoAccessory) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.sumoStyles.toMutableMap()
            val currentStyle = updated[id] ?: SumoStyle(SnakeColorOption.RED, SumoAccessory.NONE)
            val nextStyle = currentStyle.copy(accessory = accessory)
            updated[id] = nextStyle
            store.saveSumoStyle(id, nextStyle)
            state.copy(sumoStyles = updated)
        }
    }

    fun setRaceColor(id: PlayerId, color: SnakeColorOption) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.raceStyles.toMutableMap()
            val currentStyle = updated[id] ?: RaceStyle(color, RaceVehicleType.SPORTS_CAR)
            val prevOwner = updated.entries.firstOrNull { it.key != id && it.value.color == color }?.key
            if (prevOwner != null) {
                val prevStyle = updated[prevOwner]!!
                val swappedPrev = prevStyle.copy(color = currentStyle.color)
                updated[prevOwner] = swappedPrev
                store.saveRaceStyle(prevOwner, swappedPrev)
            }
            val nextStyle = currentStyle.copy(color = color)
            updated[id] = nextStyle
            store.saveRaceStyle(id, nextStyle)
            state.copy(raceStyles = updated)
        }
    }

    fun setRaceVehicle(id: PlayerId, vehicle: RaceVehicleType) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.raceStyles.toMutableMap()
            val currentStyle = updated[id] ?: RaceStyle(SnakeColorOption.RED, vehicle)
            val nextStyle = currentStyle.copy(vehicle = vehicle)
            updated[id] = nextStyle
            store.saveRaceStyle(id, nextStyle)
            state.copy(raceStyles = updated)
        }
    }

    fun setPaintColor(id: PlayerId, color: SnakeColorOption) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.paintStyles.toMutableMap()
            val currentStyle = updated[id] ?: PaintStyle(color, PaintAccessory.BERET)
            val prevOwner = updated.entries.firstOrNull { it.key != id && it.value.color == color }?.key
            if (prevOwner != null) {
                val prevStyle = updated[prevOwner]!!
                val swappedPrev = prevStyle.copy(color = currentStyle.color)
                updated[prevOwner] = swappedPrev
                store.savePaintStyle(prevOwner, swappedPrev)
            }
            val nextStyle = currentStyle.copy(color = color)
            updated[id] = nextStyle
            store.savePaintStyle(id, nextStyle)
            state.copy(paintStyles = updated)
        }
    }

    fun setPaintAccessory(id: PlayerId, accessory: PaintAccessory) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.paintStyles.toMutableMap()
            val currentStyle = updated[id] ?: PaintStyle(SnakeColorOption.RED, accessory)
            val nextStyle = currentStyle.copy(accessory = accessory)
            updated[id] = nextStyle
            store.savePaintStyle(id, nextStyle)
            state.copy(paintStyles = updated)
        }
    }

    fun setHockeyColor(id: PlayerId, color: SnakeColorOption) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.hockeyStyles.toMutableMap()
            val currentStyle = updated[id] ?: HockeyStyle(color, HockeyAccessory.HELMET)
            val prevOwner = updated.entries.firstOrNull { it.key != id && it.value.color == color }?.key
            if (prevOwner != null) {
                val prevStyle = updated[prevOwner]!!
                val swappedPrev = prevStyle.copy(color = currentStyle.color)
                updated[prevOwner] = swappedPrev
                store.saveHockeyStyle(prevOwner, swappedPrev)
            }
            val nextStyle = currentStyle.copy(color = color)
            updated[id] = nextStyle
            store.saveHockeyStyle(id, nextStyle)
            state.copy(hockeyStyles = updated)
        }
    }

    fun setHockeyAccessory(id: PlayerId, accessory: HockeyAccessory) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.hockeyStyles.toMutableMap()
            val currentStyle = updated[id] ?: HockeyStyle(SnakeColorOption.RED, accessory)
            val nextStyle = currentStyle.copy(accessory = accessory)
            updated[id] = nextStyle
            store.saveHockeyStyle(id, nextStyle)
            state.copy(hockeyStyles = updated)
        }
    }

    fun openMusicDialog() {
        soundEngine.playTap()
        _uiState.update { it.copy(showMusicDialog = true) }
    }

    fun closeMusicDialog() {
        _uiState.update { it.copy(showMusicDialog = false) }
    }

    fun toggleMusicPlayback() {
        val nowPlaying = musicEngine.togglePlayPause()
        _uiState.update { it.copy(musicPlaying = nowPlaying) }
    }

    fun setMusicVolume(volume: Float) {
        musicEngine.setVolume(volume)
        _uiState.update { it.copy(musicVolume = musicEngine.volume) }
    }

    fun selectMusicTrack(track: MusicTrackId) {
        musicEngine.selectTrack(track)
        _uiState.update {
            it.copy(
                currentTrack = musicEngine.currentTrack,
                musicPlaying = musicEngine.isPlaying
            )
        }
    }

    fun skipToNextTrack() {
        musicEngine.skipToNextTrack()
        _uiState.update {
            it.copy(
                currentTrack = musicEngine.currentTrack,
                musicPlaying = musicEngine.isPlaying
            )
        }
    }

    fun setPlayerCount(count: Int) {
        soundEngine.playTap()
        _uiState.update { it.copy(playerCount = count.coerceIn(1, 4)) }
    }

    fun setTournamentFormat(format: TournamentFormat) {
        soundEngine.playTap()
        _uiState.update { it.copy(tournamentFormat = format) }
    }

    fun toggleSound() {
        val next = !_uiState.value.soundEnabled
        soundEngine.enabled = next
        store.saveSoundEnabled(next)
        if (!next) {
            soundEngine.stopAll()
        } else {
            soundEngine.playTap()
        }
        _uiState.update { it.copy(soundEnabled = next) }
    }

    fun toggleTabletopMode() {
        soundEngine.playTap()
        val next = !_uiState.value.tabletopMode
        store.saveTabletopMode(next)
        _uiState.update { it.copy(tabletopMode = next) }
    }

    fun resetSessionWins() {
        soundEngine.playTap()
        _uiState.update {
            it.copy(sessionWins = PlayerId.entries.associateWith { 0 })
        }
    }

    fun startGame(gameType: GameType) {
        // Stop game SFX only; sequential background music continues smoothly
        soundEngine.stopAll()
        soundEngine.playTap()
        roundCounter++
        val fmt = _uiState.value.tournamentFormat
        val newTournament = if (fmt.totalRounds > 1) {
            TournamentState(format = fmt, currentRound = 1)
        } else {
            null
        }
        _uiState.update {
            it.copy(
                screen = AppScreen.Playing(gameType, roundCounter),
                tournamentState = newTournament,
                lastResult = null
            )
        }
    }

    fun restartCurrentGame() {
        soundEngine.stopAll()
        soundEngine.playTap()
        val current = _uiState.value.screen
        if (current is AppScreen.Playing) {
            roundCounter++
            val t = _uiState.value.tournamentState
            val nextT = when {
                t == null -> null
                t.isComplete -> TournamentState(format = t.format, currentRound = 1)
                else -> t
            }
            _uiState.update {
                it.copy(
                    screen = AppScreen.Playing(current.gameType, roundCounter),
                    tournamentState = nextT,
                    lastResult = null
                )
            }
        }
    }

    fun startNextGame() {
        soundEngine.stopAll()
        soundEngine.playTap()
        val current = _uiState.value.screen
        if (current is AppScreen.Playing) {
            val nextType = current.gameType.next()
            roundCounter++
            val t = _uiState.value.tournamentState
            val nextT = when {
                t == null -> null
                t.isComplete -> TournamentState(format = t.format, currentRound = 1)
                else -> t.copy(currentRound = (t.currentRound + 1).coerceAtMost(t.format.totalRounds))
            }
            _uiState.update {
                it.copy(
                    screen = AppScreen.Playing(nextType, roundCounter),
                    tournamentState = nextT,
                    lastResult = null
                )
            }
        }
    }

    fun goHome() {
        // Stop any active game SFX immediately while keeping background music running
        soundEngine.stopAll()
        soundEngine.playTap()
        _uiState.update {
            it.copy(
                screen = AppScreen.Menu,
                tournamentState = null,
                lastResult = null
            )
        }
    }

    fun recordRoundResult(result: RoundResult) {
        if (_uiState.value.lastResult != null) return
        soundEngine.playWin()

        val state = _uiState.value
        val updatedWins = state.sessionWins.toMutableMap()
        if (result.winners.size == 1) {
            val winner = result.winners.first()
            updatedWins[winner] = (updatedWins[winner] ?: 0) + 1
        }

        var isNewHigh = false
        val updatedHighs = state.highScores.toMutableMap()
        if (state.playerCount == 1) {
            val humanScore = result.entries.firstOrNull { !it.isBot }?.score ?: 0
            if (humanScore > 0 && store.saveHighScoreIfBetter(result.gameType, humanScore)) {
                isNewHigh = true
                updatedHighs[result.gameType] = humanScore
            }
        }

        val updatedTournament = state.tournamentState?.let { t ->
            if (!t.isTournament || t.isComplete) {
                t
            } else {
                val nextScores = t.scores.toMutableMap()
                val nextRoundWins = t.roundWins.toMutableMap()
                val count = result.entries.size
                // Award cumulative tournament points per round finish position
                result.entries.forEachIndexed { idx, entry ->
                    val pts = when {
                        entry.isWinner && result.winners.size > 1 -> 2
                        count == 2 -> if (idx == 0) 3 else 1
                        else -> (3 - idx).coerceAtLeast(0)
                    }
                    nextScores[entry.id] = (nextScores[entry.id] ?: 0) + pts
                    if (entry.isWinner) {
                        nextRoundWins[entry.id] = (nextRoundWins[entry.id] ?: 0) + 1
                    }
                }
                val finishedTournament = t.currentRound >= t.format.totalRounds
                val activeIds = result.entries.map { it.id }
                val champions = if (finishedTournament && activeIds.isNotEmpty()) {
                    val bestScore = activeIds.maxOf { nextScores[it] ?: 0 }
                    val topScorers = activeIds.filter { (nextScores[it] ?: 0) == bestScore }
                    if (topScorers.size > 1) {
                        val bestWins = topScorers.maxOf { nextRoundWins[it] ?: 0 }
                        topScorers.filter { (nextRoundWins[it] ?: 0) == bestWins }
                    } else {
                        topScorers
                    }
                } else {
                    emptyList()
                }
                t.copy(
                    scores = nextScores,
                    roundWins = nextRoundWins,
                    roundHistory = t.roundHistory + result.gameType,
                    isComplete = finishedTournament,
                    champions = champions
                )
            }
        }

        _uiState.update {
            it.copy(
                sessionWins = updatedWins,
                highScores = updatedHighs,
                tournamentState = updatedTournament,
                lastResult = result.copy(newHighScore = isNewHigh)
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
        musicEngine.release()
    }
}
