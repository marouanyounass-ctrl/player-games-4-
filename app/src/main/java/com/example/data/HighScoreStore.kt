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
import com.example.model.defaultHockeyStyles
import com.example.model.defaultPaintStyles
import com.example.model.defaultRaceStyles
import com.example.model.defaultSnakeStyles
import com.example.model.defaultSumoStyles

class HighScoreStore(context: Context) {
    private val prefs = context.getSharedPreferences("party4_prefs", Context.MODE_PRIVATE)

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

    fun loadSoundEnabled(): Boolean = prefs.getBoolean("sound_enabled", true)
    fun saveSoundEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("sound_enabled", enabled).apply()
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
}

data class LocalLinkedAccount(
    val uid: String,
    val displayName: String,
    val email: String,
    val photoUrl: String,
    val lastSyncedAtMs: Long
)
