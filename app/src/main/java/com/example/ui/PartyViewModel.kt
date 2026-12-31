package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.HapticEngine
import com.example.audio.SoundEngine
import com.example.data.HighScoreStore
import com.example.firebase.CloudHighScore
import com.example.firebase.CloudSyncRepository
import com.example.firebase.CloudUiState
import com.example.firebase.MatchRecord
import com.example.firebase.PlayerStateSnapshot
import com.example.firebase.SyncOutcome
import com.example.firebase.UserCloudProfile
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
import com.example.model.stringsFor
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class PartyViewModel(
    application: Application,
    private val cloudRepository: CloudSyncRepository?,
    private val currentUserId: String,
    private val userDisplayName: String,
    private val userEmail: String = "",
    private val userPhotoUrl: String = ""
) : ViewModel() {
    private val store = HighScoreStore(application)
    val soundEngine = SoundEngine(enabled = store.loadSoundEnabled())
    val hapticEngine = HapticEngine(application, enabled = store.loadVibrationEnabled())

    private var roundCounter = 0
    private var initialCloudCheckDone = false
    private var localScoresPushed = false
    private var pendingCloudSyncJob: Job? = null

    private val _uiState = MutableStateFlow(
        PartyUiState(
            screen = AppScreen.Menu,
            playerCount = store.loadPlayerCount(),
            tournamentFormat = store.loadTournamentFormat(),
            sessionWins = store.loadSessionWins(),
            aiDifficulty = store.loadAiDifficulty(),
            customPlayerNames = store.loadCustomPlayerNames(),
            snakeStyles = store.loadSnakeStyles(),
            sumoStyles = store.loadSumoStyles(),
            raceStyles = store.loadRaceStyles(),
            paintStyles = store.loadPaintStyles(),
            hockeyStyles = store.loadHockeyStyles(),
            tabletopMode = store.loadTabletopMode(),
            soundEnabled = store.loadSoundEnabled(),
            musicEnabled = store.loadMusicEnabled(),
            vibrationEnabled = store.loadVibrationEnabled(),
            language = AppLanguage.fromCode(store.loadLanguageCode()),
            isDarkTheme = store.loadDarkTheme(),
            highScores = store.loadHighScores()
        )
    )
    val uiState: StateFlow<PartyUiState> = _uiState.asStateFlow()

    val cloudProfileState: StateFlow<CloudUiState<UserCloudProfile?>> =
        if (cloudRepository == null || currentUserId.isBlank()) {
            MutableStateFlow<CloudUiState<UserCloudProfile?>>(CloudUiState.Success(null)).asStateFlow()
        } else {
            cloudRepository.observeUserProfile(currentUserId)
                .map<UserCloudProfile?, CloudUiState<UserCloudProfile?>> { CloudUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    emit(CloudUiState.Error(rootError.message ?: "Failed to load cloud profile"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = CloudUiState.Loading
                )
        }

    val cloudHighScoresState: StateFlow<CloudUiState<List<CloudHighScore>>> =
        if (cloudRepository == null || currentUserId.isBlank()) {
            MutableStateFlow<CloudUiState<List<CloudHighScore>>>(CloudUiState.Success(emptyList())).asStateFlow()
        } else {
            cloudRepository.observeHighScores(currentUserId)
                .map<List<CloudHighScore>, CloudUiState<List<CloudHighScore>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    emit(CloudUiState.Error(rootError.message ?: "Failed to load high scores"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = CloudUiState.Loading
                )
        }

    val matchHistoryState: StateFlow<CloudUiState<List<MatchRecord>>> =
        if (cloudRepository == null || currentUserId.isBlank()) {
            MutableStateFlow<CloudUiState<List<MatchRecord>>>(CloudUiState.Success(emptyList())).asStateFlow()
        } else {
            cloudRepository.observeMatchHistory(currentUserId)
                .map<List<MatchRecord>, CloudUiState<List<MatchRecord>>> { CloudUiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    emit(CloudUiState.Error(rootError.message ?: "Failed to load match history"))
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5000L),
                    initialValue = CloudUiState.Loading
                )
        }

    init {
        // Save linked Google account locally & perform conflict-safe cloud sync (skipped for guests)
        if (cloudRepository != null && currentUserId.isNotBlank()) {
            store.saveLinkedAccount(
                uid = currentUserId,
                displayName = userDisplayName,
                email = userEmail,
                photoUrl = userPhotoUrl
            )

            // Timestamp-safe profile hydration / restore (never overwrites newer data with older data)
            viewModelScope.launch {
                cloudProfileState.collect { state ->
                    if (state is CloudUiState.Success) {
                        val profile = state.data
                        if (profile == null) {
                            // First-ever sign-in for this account: upload current local snapshot
                            if (!initialCloudCheckDone) {
                                initialCloudCheckDone = true
                                val initialTs = maxOf(
                                    store.loadLocalStateUpdatedAtMs(),
                                    System.currentTimeMillis()
                                )
                                store.saveLocalStateUpdatedAtMs(initialTs)
                                store.saveLastSyncedUid(currentUserId)
                                val outcome = cloudRepository.syncPlayerState(buildSnapshot(initialTs))
                                if (outcome.isSuccess) {
                                    store.saveLastSyncedUid(currentUserId)
                                }
                            }
                            return@collect
                        }

                        store.saveCachedCloudStats(
                            totalWins = profile.totalWins,
                            totalTournamentsWon = profile.totalTournamentsWon,
                            totalMatchesPlayed = profile.totalMatchesPlayed
                        )

                        val sameAccountAsLocal = store.loadLastSyncedUid() == currentUserId
                        val effectiveLocalTs = if (sameAccountAsLocal) store.loadLocalStateUpdatedAtMs() else 0L
                        val cloudTs = profile.clientUpdatedAtMs.coerceAtLeast(0L)

                        if (cloudTs > effectiveLocalTs || (!sameAccountAsLocal && !initialCloudCheckDone)) {
                            // Cloud is newer (or fresh reinstall / account switch): restore cloud -> local
                            initialCloudCheckDone = true
                            hydrateFromCloudProfile(profile, cloudTs)
                            store.saveLastSyncedUid(currentUserId)
                        } else if (!initialCloudCheckDone) {
                            initialCloudCheckDone = true
                            store.saveLastSyncedUid(currentUserId)
                            if (effectiveLocalTs > cloudTs) {
                                // Local offline edits are strictly newer: push local -> cloud
                                cloudRepository.syncPlayerState(buildSnapshot(effectiveLocalTs))
                            }
                        }
                    }
                }
            }

            // Merge cloud high scores down AND push any strictly higher local scores up once
            viewModelScope.launch {
                cloudHighScoresState.collect { state ->
                    if (state is CloudUiState.Success) {
                        val cloudByKey = state.data.associateBy { it.gameKey }
                        _uiState.update { current ->
                            val merged = current.highScores.toMutableMap()
                            var changed = false
                            state.data.forEach { cloudEntry ->
                                val gameType = GameType.entries.firstOrNull {
                                    it.storageKey == cloudEntry.gameKey
                                } ?: return@forEach
                                val cloudInt = cloudEntry.score.toInt()
                                val localBest = merged[gameType] ?: 0
                                if (cloudInt > localBest) {
                                    merged[gameType] = cloudInt
                                    store.saveHighScoreIfBetter(gameType, cloudInt)
                                    changed = true
                                }
                            }
                            if (changed) current.copy(highScores = merged) else current
                        }

                        if (!localScoresPushed) {
                            localScoresPushed = true
                            val localScores = store.loadHighScores()
                            val diffKey = _uiState.value.aiDifficulty.storageKey
                            localScores.forEach { (gameType, localBest) ->
                                val cloudBest = cloudByKey[gameType.storageKey]?.score ?: 0L
                                if (localBest > 0 && localBest.toLong() > cloudBest) {
                                    cloudRepository.syncHighScoreIfBetter(
                                        gameKey = gameType.storageKey,
                                        score = localBest.toLong(),
                                        difficulty = diffKey
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun hydrateFromCloudProfile(profile: UserCloudProfile, cloudTs: Long) {
        val current = _uiState.value
        val cloudLang = AppLanguage.fromCode(profile.language)
        val cloudDiff = AiDifficulty.fromKey(profile.aiDifficulty)
        val cloudPlayers = profile.playerCount.toInt().coerceIn(1, 4)
        val cloudFormat = TournamentFormat.fromKey(profile.tournamentFormat)
        val cloudWins = if (profile.sessionWins.isNotEmpty()) {
            HighScoreStore.parseSessionWinsMap(profile.sessionWins, current.sessionWins)
        } else {
            current.sessionWins
        }
        val cloudNames = if (profile.customPlayerNames.isNotEmpty()) {
            HighScoreStore.parseCustomNamesMap(profile.customPlayerNames, current.customPlayerNames)
        } else {
            current.customPlayerNames
        }
        val cloudSnake = if (profile.accessories.isNotEmpty()) {
            HighScoreStore.parseSnakeStyles(profile.accessories, current.snakeStyles)
        } else current.snakeStyles
        val cloudSumo = if (profile.accessories.isNotEmpty()) {
            HighScoreStore.parseSumoStyles(profile.accessories, current.sumoStyles)
        } else current.sumoStyles
        val cloudRace = if (profile.accessories.isNotEmpty()) {
            HighScoreStore.parseRaceStyles(profile.accessories, current.raceStyles)
        } else current.raceStyles
        val cloudPaint = if (profile.accessories.isNotEmpty()) {
            HighScoreStore.parsePaintStyles(profile.accessories, current.paintStyles)
        } else current.paintStyles
        val cloudHockey = if (profile.accessories.isNotEmpty()) {
            HighScoreStore.parseHockeyStyles(profile.accessories, current.hockeyStyles)
        } else current.hockeyStyles

        val effectiveTs = maxOf(cloudTs, store.loadLocalStateUpdatedAtMs())
        store.saveAllStateSnapshot(
            playerCount = cloudPlayers,
            tournamentFormat = cloudFormat,
            aiDifficulty = cloudDiff,
            languageCode = cloudLang.code,
            darkTheme = profile.darkTheme,
            soundEnabled = profile.soundEnabled,
            tabletopMode = profile.tabletopMode,
            sessionWins = cloudWins,
            highScores = current.highScores,
            customPlayerNames = cloudNames,
            snakeStyles = cloudSnake,
            sumoStyles = cloudSumo,
            raceStyles = cloudRace,
            paintStyles = cloudPaint,
            hockeyStyles = cloudHockey,
            updatedAtMs = effectiveTs,
            commitSync = false
        )
        soundEngine.enabled = profile.soundEnabled

        _uiState.update { state ->
            state.copy(
                language = cloudLang,
                isDarkTheme = profile.darkTheme,
                soundEnabled = profile.soundEnabled,
                tabletopMode = profile.tabletopMode,
                aiDifficulty = cloudDiff,
                playerCount = cloudPlayers,
                tournamentFormat = cloudFormat,
                sessionWins = cloudWins,
                customPlayerNames = cloudNames,
                snakeStyles = cloudSnake,
                sumoStyles = cloudSumo,
                raceStyles = cloudRace,
                paintStyles = cloudPaint,
                hockeyStyles = cloudHockey
            )
        }
    }

    private fun buildSnapshot(clientUpdatedAtMs: Long): PlayerStateSnapshot {
        val s = _uiState.value
        return PlayerStateSnapshot(
            displayName = userDisplayName.ifBlank { "Player" },
            language = s.language.code,
            darkTheme = s.isDarkTheme,
            soundEnabled = s.soundEnabled,
            tabletopMode = s.tabletopMode,
            aiDifficulty = s.aiDifficulty.storageKey,
            playerCount = s.playerCount,
            tournamentFormat = s.tournamentFormat.storageKey,
            sessionWins = HighScoreStore.exportSessionWinsMap(s.sessionWins),
            customPlayerNames = HighScoreStore.exportCustomNamesMap(s.customPlayerNames),
            accessories = HighScoreStore.exportAccessoriesMap(
                s.snakeStyles,
                s.sumoStyles,
                s.raceStyles,
                s.paintStyles,
                s.hockeyStyles
            ),
            clientUpdatedAtMs = clientUpdatedAtMs
        )
    }

    private fun markLocalStateChangedAndScheduleSync(debounceMs: Long = 350L) {
        val ts = store.bumpLocalStateUpdatedAtMs()
        if (currentUserId.isNotBlank() && cloudRepository != null) {
            store.saveLastSyncedUid(currentUserId)
            pendingCloudSyncJob?.cancel()
            pendingCloudSyncJob = viewModelScope.launch {
                if (debounceMs > 0L) delay(debounceMs)
                val result = cloudRepository.syncPlayerState(buildSnapshot(ts))
                if (result.getOrNull() == SyncOutcome.SKIPPED_CLOUD_NEWER) {
                    Log.d("CloudSync", "Skipped pushing state because cloud snapshot is newer.")
                }
            }
        }
    }

    /**
     * Synchronously commits all local player data to SharedPreferences (called on ON_STOP / background).
     * For signed-in users, also triggers an immediate non-debounced Firestore sync attempt.
     */
    fun flushLocalStateSync() {
        val s = _uiState.value
        store.saveAllStateSnapshot(
            playerCount = s.playerCount,
            tournamentFormat = s.tournamentFormat,
            aiDifficulty = s.aiDifficulty,
            languageCode = s.language.code,
            darkTheme = s.isDarkTheme,
            soundEnabled = s.soundEnabled,
            tabletopMode = s.tabletopMode,
            sessionWins = s.sessionWins,
            highScores = s.highScores,
            customPlayerNames = s.customPlayerNames,
            snakeStyles = s.snakeStyles,
            sumoStyles = s.sumoStyles,
            raceStyles = s.raceStyles,
            paintStyles = s.paintStyles,
            hockeyStyles = s.hockeyStyles,
            musicEnabled = s.musicEnabled,
            vibrationEnabled = s.vibrationEnabled,
            updatedAtMs = store.loadLocalStateUpdatedAtMs(),
            commitSync = true
        )
        if (currentUserId.isNotBlank() && cloudRepository != null && pendingCloudSyncJob?.isActive == true) {
            pendingCloudSyncJob?.cancel()
            val ts = store.loadLocalStateUpdatedAtMs()
            pendingCloudSyncJob = viewModelScope.launch {
                cloudRepository.syncPlayerState(buildSnapshot(ts))
            }
        }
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

    fun openCloudHistoryDialog() {
        soundEngine.playTap()
        _uiState.update { it.copy(showCloudHistoryDialog = true) }
    }

    fun closeCloudHistoryDialog() {
        _uiState.update { it.copy(showCloudHistoryDialog = false) }
    }

    fun deleteMatchRecord(matchId: String) {
        val repo = cloudRepository ?: return
        soundEngine.playTap()
        viewModelScope.launch {
            repo.deleteMatchRecord(matchId)
        }
    }

    fun setLanguage(language: AppLanguage) {
        soundEngine.playTap()
        store.saveLanguageCode(language.code)
        _uiState.update { it.copy(language = language) }
        markLocalStateChangedAndScheduleSync()
    }

    fun setDarkTheme(isDark: Boolean) {
        soundEngine.playTap()
        store.saveDarkTheme(isDark)
        _uiState.update { it.copy(isDarkTheme = isDark) }
        markLocalStateChangedAndScheduleSync()
    }

    fun setAiDifficulty(difficulty: AiDifficulty) {
        soundEngine.playTap()
        store.saveAiDifficulty(difficulty)
        _uiState.update { it.copy(aiDifficulty = difficulty) }
        markLocalStateChangedAndScheduleSync()
    }

    fun setCustomPlayerName(id: PlayerId, name: String) {
        val cleaned = name.take(16)
        store.saveCustomPlayerName(id, cleaned)
        _uiState.update { state ->
            val updated = state.customPlayerNames.toMutableMap()
            updated[id] = cleaned.trim()
            state.copy(customPlayerNames = updated)
        }
        markLocalStateChangedAndScheduleSync(debounceMs = 600L)
    }

    fun setSnakeColor(id: PlayerId, color: SnakeColorOption) {
        soundEngine.playTap()
        _uiState.update { state ->
            val updated = state.snakeStyles.toMutableMap()
            val currentStyle = updated[id] ?: SnakeStyle(color, SnakeAccessory.NONE)
            val prevOwner = updated.entries.firstOrNull { it.key != id && it.value.color == color }?.key
            if (prevOwner != null) {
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
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
    }

    fun setPlayerCount(count: Int) {
        soundEngine.playTap()
        val clamped = count.coerceIn(1, 4)
        store.savePlayerCount(clamped)
        _uiState.update { it.copy(playerCount = clamped) }
        markLocalStateChangedAndScheduleSync()
    }

    fun setTournamentFormat(format: TournamentFormat) {
        soundEngine.playTap()
        store.saveTournamentFormat(format)
        _uiState.update { it.copy(tournamentFormat = format) }
        markLocalStateChangedAndScheduleSync()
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
        markLocalStateChangedAndScheduleSync()
    }

    fun toggleMusic(): Boolean {
        val next = !_uiState.value.musicEnabled
        store.saveMusicEnabled(next)
        soundEngine.playTap()
        _uiState.update { it.copy(musicEnabled = next) }
        return next
    }

    fun toggleVibration() {
        val next = !_uiState.value.vibrationEnabled
        hapticEngine.enabled = next
        store.saveVibrationEnabled(next)
        soundEngine.playTap()
        if (next) {
            hapticEngine.vibrateLose()
        }
        _uiState.update { it.copy(vibrationEnabled = next) }
    }

    fun toggleTabletopMode() {
        soundEngine.playTap()
        val next = !_uiState.value.tabletopMode
        store.saveTabletopMode(next)
        _uiState.update { it.copy(tabletopMode = next) }
        markLocalStateChangedAndScheduleSync()
    }

    fun resetSessionWins() {
        soundEngine.playTap()
        val cleared = PlayerId.entries.associateWith { 0 }
        store.saveSessionWins(cleared)
        _uiState.update { it.copy(sessionWins = cleared) }
        markLocalStateChangedAndScheduleSync()
    }

    fun startGame(gameType: GameType) {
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
            val nextType = current.gameType.next(_uiState.value.playerCount)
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

        val state = _uiState.value
        val isDraw = result.winners.isEmpty()
        val humanWon = if (state.playerCount == 1) {
            result.entries.firstOrNull { !it.isBot }?.isWinner == true
        } else {
            true
        }
        when {
            isDraw -> {
                soundEngine.playDraw()
                hapticEngine.vibrateTap()
            }
            humanWon -> {
                soundEngine.playWin()
                hapticEngine.vibrateWin()
            }
            else -> {
                soundEngine.playLose()
                hapticEngine.vibrateLose()
            }
        }
        val updatedWins = state.sessionWins.toMutableMap()
        if (result.winners.size == 1) {
            val winner = result.winners.first()
            updatedWins[winner] = (updatedWins[winner] ?: 0) + 1
        }
        store.saveSessionWins(updatedWins)

        var isNewHigh = false
        val updatedHighs = state.highScores.toMutableMap()
        var soloHumanScore = 0
        if (state.playerCount == 1) {
            soloHumanScore = result.entries.firstOrNull { !it.isBot }?.score ?: 0
            if (soloHumanScore > 0 && store.saveHighScoreIfBetter(result.gameType, soloHumanScore)) {
                isNewHigh = true
                updatedHighs[result.gameType] = soloHumanScore
            }
        }

        val updatedTournament = state.tournamentState?.let { t ->
            if (!t.isTournament || t.isComplete) {
                t
            } else {
                val nextScores = t.scores.toMutableMap()
                val nextRoundWins = t.roundWins.toMutableMap()
                val count = result.entries.size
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

        // Persist updated wins and sync to Firestore immediately (skipped for guests)
        markLocalStateChangedAndScheduleSync(debounceMs = 0L)

        // Sync high score and match history record to Firestore asynchronously (skipped for guests)
        val repo = cloudRepository ?: return
        val s = stringsFor(state.language)
        viewModelScope.launch {
            if (state.playerCount == 1 && soloHumanScore > 0) {
                repo.syncHighScoreIfBetter(
                    gameKey = result.gameType.storageKey,
                    score = soloHumanScore.toLong(),
                    difficulty = state.aiDifficulty.storageKey
                )
            }

            if (updatedTournament == null || !updatedTournament.isTournament) {
                val winnerLabel = when (result.winners.size) {
                    1 -> s.playerDisplayName(result.winners.first(), state.customPlayerNames)
                    else -> s.drawTitle
                }
                val topScore = result.entries.maxOfOrNull { it.score }?.toLong() ?: 0L
                val wonBySolo = state.playerCount == 1 &&
                    result.winners.size == 1 &&
                    result.entries.firstOrNull { !it.isBot }?.id == result.winners.first()
                repo.recordMatch(
                    gameKey = result.gameType.storageKey,
                    playerCount = state.playerCount,
                    tournamentMatch = false,
                    totalRounds = 1,
                    winnerLabel = winnerLabel,
                    topScore = topScore,
                    aiDifficulty = state.aiDifficulty.storageKey,
                    incrementWins = if (state.playerCount == 1) wonBySolo else result.winners.size == 1,
                    incrementTournamentWins = false
                )
            } else if (updatedTournament.isComplete) {
                val champLabel = when (updatedTournament.champions.size) {
                    1 -> s.playerDisplayName(updatedTournament.champions.first(), state.customPlayerNames)
                    else -> s.tournamentDrawTitle
                }
                val topPts = updatedTournament.scores.values.maxOrNull()?.toLong() ?: 0L
                repo.recordMatch(
                    gameKey = "tournament",
                    playerCount = state.playerCount,
                    tournamentMatch = true,
                    totalRounds = updatedTournament.format.totalRounds,
                    winnerLabel = champLabel,
                    topScore = topPts,
                    aiDifficulty = state.aiDifficulty.storageKey,
                    incrementWins = true,
                    incrementTournamentWins = updatedTournament.champions.size == 1
                )
            }
        }
    }

    override fun onCleared() {
        flushLocalStateSync()
        super.onCleared()
        soundEngine.release()
    }

    companion object {
        fun factory(
            databaseId: String?,
            userId: String?,
            userDisplayName: String,
            userEmail: String = "",
            userPhotoUrl: String = ""
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val repo = if (!userId.isNullOrBlank() && !databaseId.isNullOrBlank()) {
                    try {
                        CloudSyncRepository(FirebaseFirestore.getInstance(databaseId))
                    } catch (e: Exception) {
                        Log.w("CloudSync", "Firestore unavailable, continuing in local-only mode.", e)
                        null
                    }
                } else {
                    null
                }
                PartyViewModel(
                    application = app,
                    cloudRepository = repo,
                    currentUserId = userId.orEmpty(),
                    userDisplayName = userDisplayName,
                    userEmail = userEmail,
                    userPhotoUrl = userPhotoUrl
                )
            }
        }
    }
}
