package com.example.data

import android.content.Context
import com.example.model.AiDifficulty
import com.example.model.GameType
import com.example.model.HockeyAccessory
import com.example.model.HockeyStyle
import com.example.model.PaintAccessory
import com.example.model.PaintStyle
import com.example.model.PlayerId
import com.example.model.RaceStyle
import com.example.model.RaceVehicleType
import com.example.model.SnakeAccessory
import com.example.model.SnakeColorOption
import com.example.model.SnakePattern
import com.example.model.SnakeStyle
import com.example.model.SumoAccessory
import com.example.model.SumoStyle
import com.example.model.TournamentFormat
import com.example.model.defaultHockeyStyles
import com.example.model.defaultPaintStyles
import com.example.model.defaultRaceStyles
import com.example.model.defaultSnakeStyles
import com.example.model.defaultSumoStyles

class HighScoreStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("party4_prefs", Context.MODE_PRIVATE)

    fun loadHighScores(): Map<GameType, Int> {
        return GameType.entries.associateWith { prefs.getInt("best_${it.storageKey}", 0) }
    }

    fun saveHighScoreIfBetter(gameType: GameType, score: Int): Boolean {
        val current = prefs.getInt("best_${gameType.storageKey}", 0)
        if (score > current) {
            prefs.edit().putInt("best_${gameType.storageKey}", score).apply()
            return true
        }
        return false
    }

    fun loadSessionWins(): Map<PlayerId, Int> {
        return PlayerId.entries.associateWith { id ->
            prefs.getInt("session_wins_${id.index}", 0).coerceAtLeast(0)
        }
    }

    fun saveSessionWins(wins: Map<PlayerId, Int>, commitSync: Boolean = false) {
        val editor = prefs.edit()
        PlayerId.entries.forEach { id ->
            editor.putInt("session_wins_${id.index}", (wins[id] ?: 0).coerceAtLeast(0))
        }
        applyOrCommit(editor, commitSync)
    }

    fun loadPlayerCount(): Int = prefs.getInt("player_count", 2).coerceIn(1, 4)
    fun savePlayerCount(count: Int) {
        prefs.edit().putInt("player_count", count.coerceIn(1, 4)).apply()
    }

    fun loadTournamentFormat(): TournamentFormat =
        TournamentFormat.fromKey(prefs.getString("tournament_format", TournamentFormat.SINGLE.storageKey).orEmpty())

    fun saveTournamentFormat(format: TournamentFormat) {
        prefs.edit().putString("tournament_format", format.storageKey).apply()
    }

    fun loadSoundEnabled(): Boolean = prefs.getBoolean("sound_enabled", true)
    fun saveSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound_enabled", enabled).apply()
    }

    fun loadMusicEnabled(): Boolean = prefs.getBoolean("music_enabled", true)
    fun saveMusicEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("music_enabled", enabled).apply()
    }

    fun loadVibrationEnabled(): Boolean = prefs.getBoolean("vibration_enabled", true)
    fun saveVibrationEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("vibration_enabled", enabled).apply()
    }

    fun loadTabletopMode(): Boolean = prefs.getBoolean("tabletop_mode", true)
    fun saveTabletopMode(enabled: Boolean) {
        prefs.edit().putBoolean("tabletop_mode", enabled).apply()
    }

    fun loadDarkTheme(): Boolean = prefs.getBoolean("dark_theme", true)
    fun saveDarkTheme(isDark: Boolean) {
        prefs.edit().putBoolean("dark_theme", isDark).apply()
    }

    fun loadLanguageCode(): String = prefs.getString("lang_code", "ar") ?: "ar"
    fun saveLanguageCode(code: String) {
        prefs.edit().putString("lang_code", code).apply()
    }

    fun loadAiDifficulty(): AiDifficulty =
        AiDifficulty.fromKey(prefs.getString("ai_difficulty", "medium") ?: "medium")

    fun saveAiDifficulty(difficulty: AiDifficulty) {
        prefs.edit().putString("ai_difficulty", difficulty.storageKey).apply()
    }

    fun loadCustomPlayerNames(): Map<PlayerId, String> =
        PlayerId.entries.associateWith { id ->
            prefs.getString("player_name_${id.index}", "")?.trim().orEmpty()
        }

    fun saveCustomPlayerName(id: PlayerId, name: String) {
        prefs.edit().putString("player_name_${id.index}", name.trim().take(16)).apply()
    }

    fun loadSnakeStyles(): Map<PlayerId, SnakeStyle> {
        val defaults = defaultSnakeStyles()
        return PlayerId.entries.associateWith { id ->
            val def = defaults[id] ?: SnakeStyle(SnakeColorOption.RED, SnakeAccessory.NONE, SnakePattern.SPOTS)
            val colorKey = prefs.getString("snake_color_${id.index}", def.color.storageKey).orEmpty()
            val accKey = prefs.getString("snake_acc_${id.index}", def.accessory.storageKey).orEmpty()
            val patKey = prefs.getString("snake_pattern_${id.index}", def.pattern.storageKey).orEmpty()
            SnakeStyle(
                color = SnakeColorOption.fromKey(colorKey, def.color),
                accessory = SnakeAccessory.fromKey(accKey),
                pattern = SnakePattern.fromKey(patKey)
            )
        }
    }

    fun saveSnakeStyle(id: PlayerId, style: SnakeStyle) {
        prefs.edit()
            .putString("snake_color_${id.index}", style.color.storageKey)
            .putString("snake_acc_${id.index}", style.accessory.storageKey)
            .putString("snake_pattern_${id.index}", style.pattern.storageKey)
            .apply()
    }

    fun loadSumoStyles(): Map<PlayerId, SumoStyle> {
        val defaults = defaultSumoStyles()
        return PlayerId.entries.associateWith { id ->
            val def = defaults[id] ?: SumoStyle(SnakeColorOption.RED, SumoAccessory.NONE)
            val colorKey = prefs.getString("sumo_color_${id.index}", def.color.storageKey).orEmpty()
            val accKey = prefs.getString("sumo_acc_${id.index}", def.accessory.storageKey).orEmpty()
            SumoStyle(
                color = SnakeColorOption.fromKey(colorKey, def.color),
                accessory = SumoAccessory.fromKey(accKey)
            )
        }
    }

    fun saveSumoStyle(id: PlayerId, style: SumoStyle) {
        prefs.edit()
            .putString("sumo_color_${id.index}", style.color.storageKey)
            .putString("sumo_acc_${id.index}", style.accessory.storageKey)
            .apply()
    }

    fun loadRaceStyles(): Map<PlayerId, RaceStyle> {
        val defaults = defaultRaceStyles()
        return PlayerId.entries.associateWith { id ->
            val def = defaults[id] ?: RaceStyle(SnakeColorOption.RED, RaceVehicleType.SPORTS_CAR)
            val colorKey = prefs.getString("race_color_${id.index}", def.color.storageKey).orEmpty()
            val vehKey = prefs.getString("race_veh_${id.index}", def.vehicle.storageKey).orEmpty()
            RaceStyle(
                color = SnakeColorOption.fromKey(colorKey, def.color),
                vehicle = RaceVehicleType.fromKey(vehKey)
            )
        }
    }

    fun saveRaceStyle(id: PlayerId, style: RaceStyle) {
        prefs.edit()
            .putString("race_color_${id.index}", style.color.storageKey)
            .putString("race_veh_${id.index}", style.vehicle.storageKey)
            .apply()
    }

    fun loadPaintStyles(): Map<PlayerId, PaintStyle> {
        val defaults = defaultPaintStyles()
        return PlayerId.entries.associateWith { id ->
            val def = defaults[id] ?: PaintStyle(SnakeColorOption.RED, PaintAccessory.BERET)
            val colorKey = prefs.getString("paint_color_${id.index}", def.color.storageKey).orEmpty()
            val accKey = prefs.getString("paint_acc_${id.index}", def.accessory.storageKey).orEmpty()
            PaintStyle(
                color = SnakeColorOption.fromKey(colorKey, def.color),
                accessory = PaintAccessory.fromKey(accKey)
            )
        }
    }

    fun savePaintStyle(id: PlayerId, style: PaintStyle) {
        prefs.edit()
            .putString("paint_color_${id.index}", style.color.storageKey)
            .putString("paint_acc_${id.index}", style.accessory.storageKey)
            .apply()
    }

    fun loadHockeyStyles(): Map<PlayerId, HockeyStyle> {
        val defaults = defaultHockeyStyles()
        return PlayerId.entries.associateWith { id ->
            val def = defaults[id] ?: HockeyStyle(SnakeColorOption.RED, HockeyAccessory.HELMET)
            val colorKey = prefs.getString("hockey_color_${id.index}", def.color.storageKey).orEmpty()
            val accKey = prefs.getString("hockey_acc_${id.index}", def.accessory.storageKey).orEmpty()
            HockeyStyle(
                color = SnakeColorOption.fromKey(colorKey, def.color),
                accessory = HockeyAccessory.fromKey(accKey)
            )
        }
    }

    fun saveHockeyStyle(id: PlayerId, style: HockeyStyle) {
        prefs.edit()
            .putString("hockey_color_${id.index}", style.color.storageKey)
            .putString("hockey_acc_${id.index}", style.accessory.storageKey)
            .apply()
    }

    fun loadLocalStateUpdatedAtMs(): Long = prefs.getLong("local_state_updated_at_ms", 0L).coerceAtLeast(0L)

    fun saveLocalStateUpdatedAtMs(tsMs: Long) {
        prefs.edit().putLong("local_state_updated_at_ms", tsMs.coerceAtLeast(0L)).apply()
    }

    /**
     * Strictly monotonic timestamp bump so rapid successive edits always appear newer.
     */
    fun bumpLocalStateUpdatedAtMs(): Long {
        val prev = loadLocalStateUpdatedAtMs()
        val next = maxOf(System.currentTimeMillis(), prev + 1L)
        prefs.edit().putLong("local_state_updated_at_ms", next).apply()
        return next
    }

    fun loadLastSyncedUid(): String = prefs.getString("last_synced_uid", "").orEmpty()

    fun saveLastSyncedUid(uid: String) {
        prefs.edit().putString("last_synced_uid", uid).apply()
    }

    /**
     * Persists the complete player state atomically.
     * Pass commitSync = true when flushing during ON_STOP / app backgrounding so nothing is lost.
     */
    fun saveAllStateSnapshot(
        playerCount: Int,
        tournamentFormat: TournamentFormat,
        aiDifficulty: AiDifficulty,
        languageCode: String,
        darkTheme: Boolean,
        soundEnabled: Boolean,
        tabletopMode: Boolean,
        sessionWins: Map<PlayerId, Int>,
        highScores: Map<GameType, Int>,
        customPlayerNames: Map<PlayerId, String>,
        snakeStyles: Map<PlayerId, SnakeStyle>,
        sumoStyles: Map<PlayerId, SumoStyle>,
        raceStyles: Map<PlayerId, RaceStyle>,
        paintStyles: Map<PlayerId, PaintStyle>,
        hockeyStyles: Map<PlayerId, HockeyStyle>,
        musicEnabled: Boolean = loadMusicEnabled(),
        vibrationEnabled: Boolean = loadVibrationEnabled(),
        updatedAtMs: Long = loadLocalStateUpdatedAtMs(),
        commitSync: Boolean = false
    ) {
        val editor = prefs.edit()
            .putInt("player_count", playerCount.coerceIn(1, 4))
            .putString("tournament_format", tournamentFormat.storageKey)
            .putString("ai_difficulty", aiDifficulty.storageKey)
            .putString("lang_code", if (languageCode in setOf("ar", "en")) languageCode else "ar")
            .putBoolean("dark_theme", darkTheme)
            .putBoolean("sound_enabled", soundEnabled)
            .putBoolean("music_enabled", musicEnabled)
            .putBoolean("vibration_enabled", vibrationEnabled)
            .putBoolean("tabletop_mode", tabletopMode)
            .putLong("local_state_updated_at_ms", updatedAtMs.coerceAtLeast(0L))

        PlayerId.entries.forEach { id ->
            editor.putInt("session_wins_${id.index}", (sessionWins[id] ?: 0).coerceAtLeast(0))
            editor.putString("player_name_${id.index}", customPlayerNames[id]?.trim()?.take(16).orEmpty())

            snakeStyles[id]?.let { s ->
                editor.putString("snake_color_${id.index}", s.color.storageKey)
                    .putString("snake_acc_${id.index}", s.accessory.storageKey)
                    .putString("snake_pattern_${id.index}", s.pattern.storageKey)
            }
            sumoStyles[id]?.let { s ->
                editor.putString("sumo_color_${id.index}", s.color.storageKey)
                    .putString("sumo_acc_${id.index}", s.accessory.storageKey)
            }
            raceStyles[id]?.let { s ->
                editor.putString("race_color_${id.index}", s.color.storageKey)
                    .putString("race_veh_${id.index}", s.vehicle.storageKey)
            }
            paintStyles[id]?.let { s ->
                editor.putString("paint_color_${id.index}", s.color.storageKey)
                    .putString("paint_acc_${id.index}", s.accessory.storageKey)
            }
            hockeyStyles[id]?.let { s ->
                editor.putString("hockey_color_${id.index}", s.color.storageKey)
                    .putString("hockey_acc_${id.index}", s.accessory.storageKey)
            }
        }

        // High scores are strictly monotonic so stale snapshots can never lower a personal best
        GameType.entries.forEach { gameType ->
            val current = prefs.getInt("best_${gameType.storageKey}", 0)
            val incoming = highScores[gameType] ?: 0
            if (incoming > current) {
                editor.putInt("best_${gameType.storageKey}", incoming)
            }
        }

        applyOrCommit(editor, commitSync)
    }

    fun saveLinkedAccount(
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String = ""
    ) {
        if (uid.isBlank()) return
        prefs.edit()
            .putString("account_uid", uid)
            .putString("account_display_name", displayName.trim().take(60))
            .putString("account_email", email.trim().take(120))
            .putString("account_photo_url", photoUrl.trim().take(400))
            .putBoolean("account_linked", true)
            .putLong("account_last_saved_ms", System.currentTimeMillis())
            .apply()
    }

    fun loadLinkedAccount(): LocalLinkedAccount? {
        val linked = prefs.getBoolean("account_linked", false)
        val uid = prefs.getString("account_uid", "").orEmpty()
        if (!linked || uid.isBlank()) return null
        return LocalLinkedAccount(
            uid = uid,
            displayName = prefs.getString("account_display_name", "").orEmpty(),
            email = prefs.getString("account_email", "").orEmpty(),
            photoUrl = prefs.getString("account_photo_url", "").orEmpty(),
            lastSyncedAtMs = prefs.getLong("account_last_synced_ms", 0L)
        )
    }

    fun clearLinkedAccount() {
        prefs.edit()
            .remove("account_uid")
            .remove("account_display_name")
            .remove("account_email")
            .remove("account_photo_url")
            .putBoolean("account_linked", false)
            .remove("account_last_synced_ms")
            .remove("account_last_saved_ms")
            .remove("last_synced_uid")
            .remove("cached_total_wins")
            .remove("cached_total_tournaments")
            .remove("cached_total_matches")
            .apply()
    }

    fun saveCachedCloudStats(
        totalWins: Long,
        totalTournamentsWon: Long,
        totalMatchesPlayed: Long
    ) {
        prefs.edit()
            .putLong("cached_total_wins", totalWins.coerceAtLeast(0L))
            .putLong("cached_total_tournaments", totalTournamentsWon.coerceAtLeast(0L))
            .putLong("cached_total_matches", totalMatchesPlayed.coerceAtLeast(0L))
            .putLong("account_last_synced_ms", System.currentTimeMillis())
            .apply()
    }

    fun loadCachedCloudStats(): Triple<Long, Long, Long> = Triple(
        prefs.getLong("cached_total_wins", 0L),
        prefs.getLong("cached_total_tournaments", 0L),
        prefs.getLong("cached_total_matches", 0L)
    )

    private fun applyOrCommit(editor: android.content.SharedPreferences.Editor, commitSync: Boolean) {
        if (commitSync) {
            editor.commit()
        } else {
            editor.apply()
        }
    }

    companion object {
        fun exportAccessoriesMap(
            snakeStyles: Map<PlayerId, SnakeStyle>,
            sumoStyles: Map<PlayerId, SumoStyle>,
            raceStyles: Map<PlayerId, RaceStyle>,
            paintStyles: Map<PlayerId, PaintStyle>,
            hockeyStyles: Map<PlayerId, HockeyStyle>
        ): Map<String, String> = buildMap {
            PlayerId.entries.forEach { id ->
                snakeStyles[id]?.let {
                    put("snake_color_${id.index}", it.color.storageKey)
                    put("snake_acc_${id.index}", it.accessory.storageKey)
                    put("snake_pattern_${id.index}", it.pattern.storageKey)
                }
                sumoStyles[id]?.let {
                    put("sumo_color_${id.index}", it.color.storageKey)
                    put("sumo_acc_${id.index}", it.accessory.storageKey)
                }
                raceStyles[id]?.let {
                    put("race_color_${id.index}", it.color.storageKey)
                    put("race_veh_${id.index}", it.vehicle.storageKey)
                }
                paintStyles[id]?.let {
                    put("paint_color_${id.index}", it.color.storageKey)
                    put("paint_acc_${id.index}", it.accessory.storageKey)
                }
                hockeyStyles[id]?.let {
                    put("hockey_color_${id.index}", it.color.storageKey)
                    put("hockey_acc_${id.index}", it.accessory.storageKey)
                }
            }
        }

        fun parseSnakeStyles(
            map: Map<String, String>,
            fallback: Map<PlayerId, SnakeStyle>
        ): Map<PlayerId, SnakeStyle> = PlayerId.entries.associateWith { id ->
            val def = fallback[id] ?: defaultSnakeStyles()[id]!!
            SnakeStyle(
                color = map["snake_color_${id.index}"]?.let { SnakeColorOption.fromKey(it, def.color) } ?: def.color,
                accessory = map["snake_acc_${id.index}"]?.let { SnakeAccessory.fromKey(it) } ?: def.accessory,
                pattern = map["snake_pattern_${id.index}"]?.let { SnakePattern.fromKey(it) } ?: def.pattern
            )
        }

        fun parseSumoStyles(
            map: Map<String, String>,
            fallback: Map<PlayerId, SumoStyle>
        ): Map<PlayerId, SumoStyle> = PlayerId.entries.associateWith { id ->
            val def = fallback[id] ?: defaultSumoStyles()[id]!!
            SumoStyle(
                color = map["sumo_color_${id.index}"]?.let { SnakeColorOption.fromKey(it, def.color) } ?: def.color,
                accessory = map["sumo_acc_${id.index}"]?.let { SumoAccessory.fromKey(it) } ?: def.accessory
            )
        }

        fun parseRaceStyles(
            map: Map<String, String>,
            fallback: Map<PlayerId, RaceStyle>
        ): Map<PlayerId, RaceStyle> = PlayerId.entries.associateWith { id ->
            val def = fallback[id] ?: defaultRaceStyles()[id]!!
            RaceStyle(
                color = map["race_color_${id.index}"]?.let { SnakeColorOption.fromKey(it, def.color) } ?: def.color,
                vehicle = map["race_veh_${id.index}"]?.let { RaceVehicleType.fromKey(it) } ?: def.vehicle
            )
        }

        fun parsePaintStyles(
            map: Map<String, String>,
            fallback: Map<PlayerId, PaintStyle>
        ): Map<PlayerId, PaintStyle> = PlayerId.entries.associateWith { id ->
            val def = fallback[id] ?: defaultPaintStyles()[id]!!
            PaintStyle(
                color = map["paint_color_${id.index}"]?.let { SnakeColorOption.fromKey(it, def.color) } ?: def.color,
                accessory = map["paint_acc_${id.index}"]?.let { PaintAccessory.fromKey(it) } ?: def.accessory
            )
        }

        fun parseHockeyStyles(
            map: Map<String, String>,
            fallback: Map<PlayerId, HockeyStyle>
        ): Map<PlayerId, HockeyStyle> = PlayerId.entries.associateWith { id ->
            val def = fallback[id] ?: defaultHockeyStyles()[id]!!
            HockeyStyle(
                color = map["hockey_color_${id.index}"]?.let { SnakeColorOption.fromKey(it, def.color) } ?: def.color,
                accessory = map["hockey_acc_${id.index}"]?.let { HockeyAccessory.fromKey(it) } ?: def.accessory
            )
        }

        fun exportSessionWinsMap(wins: Map<PlayerId, Int>): Map<String, Long> =
            PlayerId.entries.associate { "p${it.index}" to (wins[it] ?: 0).coerceAtLeast(0).toLong() }

        fun parseSessionWinsMap(map: Map<String, Long>, fallback: Map<PlayerId, Int>): Map<PlayerId, Int> =
            PlayerId.entries.associateWith { id ->
                map["p${id.index}"]?.toInt()?.coerceIn(0, 1_000_000) ?: (fallback[id] ?: 0)
            }

        fun exportCustomNamesMap(names: Map<PlayerId, String>): Map<String, String> =
            PlayerId.entries.associate { "p${it.index}" to (names[it]?.trim()?.take(16).orEmpty()) }

        fun parseCustomNamesMap(map: Map<String, String>, fallback: Map<PlayerId, String>): Map<PlayerId, String> =
            PlayerId.entries.associateWith { id ->
                map["p${id.index}"]?.trim()?.take(16) ?: (fallback[id].orEmpty())
            }
    }
}

data class LocalLinkedAccount(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String,
    val lastSyncedAtMs: Long
)
