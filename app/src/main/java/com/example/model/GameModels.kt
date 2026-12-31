package com.example.model

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.ChickenAccent
import com.example.ui.theme.DodgeAccent
import com.example.ui.theme.GemAccent
import com.example.ui.theme.HockeyAccent
import com.example.ui.theme.PlayerBlue
import com.example.ui.theme.PlayerBlueDark
import com.example.ui.theme.PlayerBlueGlow
import com.example.ui.theme.PlayerGreen
import com.example.ui.theme.PlayerGreenDark
import com.example.ui.theme.PlayerGreenGlow
import com.example.ui.theme.PlayerRed
import com.example.ui.theme.PlayerRedDark
import com.example.ui.theme.PlayerRedGlow
import com.example.ui.theme.PlayerYellow
import com.example.ui.theme.PlayerYellowDark
import com.example.ui.theme.PlayerYellowGlow
import com.example.ui.theme.SnakeAccent
import com.example.ui.theme.SumoAccent
import com.example.ui.theme.XoAccent

enum class PlayerId(
    val index: Int,
    @param:StringRes val nameRes: Int,
    val shortLabel: String,
    val color: Color,
    val darkColor: Color,
    val glowColor: Color
) {
    RED(0, R.string.player_red, "P1", PlayerRed, PlayerRedDark, PlayerRedGlow),
    BLUE(1, R.string.player_blue, "P2", PlayerBlue, PlayerBlueDark, PlayerBlueGlow),
    GREEN(2, R.string.player_green, "P3", PlayerGreen, PlayerGreenDark, PlayerGreenGlow),
    YELLOW(3, R.string.player_yellow, "P4", PlayerYellow, PlayerYellowDark, PlayerYellowGlow);

    companion object {
        fun fromIndex(index: Int): PlayerId = entries[index.coerceIn(0, 3)]
    }
}

enum class AiDifficulty(val storageKey: String) {
    EASY("easy"),
    MEDIUM("medium"),
    HARD("hard");

    companion object {
        fun fromKey(key: String): AiDifficulty = when (key) {
            "easy" -> EASY
            "hard" -> HARD
            else -> MEDIUM
        }
    }
}

enum class GameType(
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    val accent: Color,
    val storageKey: String
) {
    SNAKE(R.string.game_snake_title, R.string.game_snake_desc, SnakeAccent, "snake"),
    SUMO(R.string.game_sumo_title, R.string.game_sumo_desc, SumoAccent, "sumo"),
    TERRITORY_PAINT(R.string.game_paint_title, R.string.game_paint_desc, GemAccent, "territory_paint"),
    TAP_RACE(R.string.game_race_title, R.string.game_race_desc, DodgeAccent, "tap_race"),
    TABLE_HOCKEY(R.string.game_hockey_title, R.string.game_hockey_desc, HockeyAccent, "table_hockey"),
    CHICKEN_STEAL(R.string.game_chicken_title, R.string.game_chicken_desc, ChickenAccent, "chicken_steal"),
    TIC_TAC_TOE(R.string.game_xo_title, R.string.game_xo_desc, XoAccent, "tic_tac_toe");

    val supportedPlayerCounts: List<Int>
        get() = when (this) {
            TIC_TAC_TOE -> listOf(1, 2)
            else -> listOf(1, 2, 3, 4)
        }

    fun next(playerCount: Int = 2): GameType {
        val list = entries
        var candidate = list[(ordinal + 1) % list.size]
        var guard = 0
        while (playerCount !in candidate.supportedPlayerCounts && guard < list.size) {
            candidate = list[(candidate.ordinal + 1) % list.size]
            guard++
        }
        return candidate
    }
}

data class ParticipantConfig(
    val id: PlayerId,
    val isBot: Boolean
)

/**
 * Returns the active roster for a chosen player count.
 * - 1P: Human Red vs 3 smart AI bots (Blue, Green, Yellow)
 * - 2P..4P: All human players sharing the single phone screen
 */
fun buildParticipants(playerCount: Int): List<ParticipantConfig> {
    return when (playerCount.coerceIn(1, 4)) {
        1 -> listOf(
            ParticipantConfig(PlayerId.RED, isBot = false),
            ParticipantConfig(PlayerId.BLUE, isBot = true),
            ParticipantConfig(PlayerId.GREEN, isBot = true),
            ParticipantConfig(PlayerId.YELLOW, isBot = true)
        )
        2 -> listOf(
            ParticipantConfig(PlayerId.RED, isBot = false),
            ParticipantConfig(PlayerId.BLUE, isBot = false)
        )
        3 -> listOf(
            ParticipantConfig(PlayerId.RED, isBot = false),
            ParticipantConfig(PlayerId.BLUE, isBot = false),
            ParticipantConfig(PlayerId.GREEN, isBot = false)
        )
        else -> listOf(
            ParticipantConfig(PlayerId.RED, isBot = false),
            ParticipantConfig(PlayerId.BLUE, isBot = false),
            ParticipantConfig(PlayerId.GREEN, isBot = false),
            ParticipantConfig(PlayerId.YELLOW, isBot = false)
        )
    }
}

data class PlayerScoreEntry(
    val id: PlayerId,
    val isBot: Boolean,
    val score: Int,
    val isWinner: Boolean,
    val survived: Boolean = true,
    val metricText: String = ""
)

data class RoundResult(
    val gameType: GameType,
    val winners: List<PlayerId>,
    val entries: List<PlayerScoreEntry>,
    val newHighScore: Boolean = false
)

enum class TournamentFormat(val totalRounds: Int, val storageKey: String) {
    SINGLE(1, "single"),
    BEST_OF_3(3, "bo3"),
    BEST_OF_5(5, "bo5");

    companion object {
        fun fromKey(key: String): TournamentFormat =
            entries.firstOrNull { it.storageKey == key } ?: SINGLE
    }
}

data class TournamentState(
    val format: TournamentFormat,
    val currentRound: Int = 1,
    val scores: Map<PlayerId, Int> = PlayerId.entries.associateWith { 0 },
    val roundWins: Map<PlayerId, Int> = PlayerId.entries.associateWith { 0 },
    val roundHistory: List<GameType> = emptyList(),
    val isComplete: Boolean = false,
    val champions: List<PlayerId> = emptyList()
) {
    val isTournament: Boolean get() = format.totalRounds > 1
}

sealed interface AppScreen {
    data object Welcome : AppScreen
    data object Menu : AppScreen
    data class Playing(val gameType: GameType, val roundToken: Int) : AppScreen
}

enum class SnakeColorOption(
    val storageKey: String,
    val color: Color,
    val darkColor: Color,
    val glowColor: Color,
    val patternColor: Color
) {
    RED("red", PlayerRed, PlayerRedDark, PlayerRedGlow, Color(0xFFFFB2C1)),
    BLUE("blue", PlayerBlue, PlayerBlueDark, PlayerBlueGlow, Color(0xFFB3E5FC)),
    GREEN("green", PlayerGreen, PlayerGreenDark, PlayerGreenGlow, Color(0xFFA5F7CC)),
    YELLOW("yellow", PlayerYellow, PlayerYellowDark, PlayerYellowGlow, Color(0xFFFFF59D)),
    PURPLE("purple", Color(0xFFAB47BC), Color(0xFF5E1E6B), Color(0xFFDF8BE9), Color(0xFFF3E5F5)),
    ORANGE("orange", Color(0xFFFF7043), Color(0xFF9C3718), Color(0xFFFFAB91), Color(0xFFFFE0B2)),
    PINK("pink", Color(0xFFFF64B4), Color(0xFF9A2161), Color(0xFFFFA8D6), Color(0xFFFCE4EC)),
    TURQUOISE("turquoise", Color(0xFF00E5D1), Color(0xFF006E63), Color(0xFF7AFFF4), Color(0xFFB2DFDB));

    companion object {
        fun fromKey(key: String, fallback: SnakeColorOption): SnakeColorOption =
            entries.firstOrNull { it.storageKey == key } ?: fallback
    }
}

enum class SnakePattern(val storageKey: String) {
    SPOTS("spots"),
    STRIPES("stripes"),
    DIAMONDS("diamonds"),
    SOLID("solid");

    companion object {
        fun fromKey(key: String): SnakePattern =
            entries.firstOrNull { it.storageKey == key } ?: SPOTS
    }
}

enum class SnakeAccessory(val storageKey: String) {
    NONE("none"),
    CROWN("crown"),
    PARTY_HAT("party_hat"),
    CAP("cap"),
    GLASSES("glasses"),
    SCARF("scarf");

    companion object {
        fun fromKey(key: String): SnakeAccessory =
            entries.firstOrNull { it.storageKey == key } ?: NONE
    }
}

data class SnakeStyle(
    val color: SnakeColorOption,
    val accessory: SnakeAccessory,
    val pattern: SnakePattern = SnakePattern.SPOTS
)

fun defaultSnakeStyles(): Map<PlayerId, SnakeStyle> = mapOf(
    PlayerId.RED to SnakeStyle(SnakeColorOption.RED, SnakeAccessory.CROWN, SnakePattern.DIAMONDS),
    PlayerId.BLUE to SnakeStyle(SnakeColorOption.BLUE, SnakeAccessory.CAP, SnakePattern.STRIPES),
    PlayerId.GREEN to SnakeStyle(SnakeColorOption.GREEN, SnakeAccessory.NONE, SnakePattern.SPOTS),
    PlayerId.YELLOW to SnakeStyle(SnakeColorOption.YELLOW, SnakeAccessory.GLASSES, SnakePattern.DIAMONDS)
)

enum class SumoAccessory(val storageKey: String) {
    NONE("none"),
    HEADBAND("headband"),
    CHAMPION_GOLD("champion_gold"),
    ROBE("robe"),
    MASK("mask"),
    SUNGLASSES("sunglasses");

    companion object {
        fun fromKey(key: String): SumoAccessory =
            entries.firstOrNull { it.storageKey == key } ?: NONE
    }
}

data class SumoStyle(
    val color: SnakeColorOption,
    val accessory: SumoAccessory = SumoAccessory.NONE
)

fun defaultSumoStyles(): Map<PlayerId, SumoStyle> = mapOf(
    PlayerId.RED to SumoStyle(SnakeColorOption.RED, SumoAccessory.HEADBAND),
    PlayerId.BLUE to SumoStyle(SnakeColorOption.BLUE, SumoAccessory.CHAMPION_GOLD),
    PlayerId.GREEN to SumoStyle(SnakeColorOption.GREEN, SumoAccessory.SUNGLASSES),
    PlayerId.YELLOW to SumoStyle(SnakeColorOption.YELLOW, SumoAccessory.ROBE)
)

enum class RaceVehicleType(val storageKey: String) {
    SPORTS_CAR("sports_car"),
    F1_CAR("f1_car"),
    TRUCK("truck"),
    MOTORCYCLE("motorcycle"),
    SUPERBIKE("superbike");

    companion object {
        fun fromKey(key: String): RaceVehicleType =
            entries.firstOrNull { it.storageKey == key } ?: SPORTS_CAR
    }
}

data class RaceStyle(
    val color: SnakeColorOption,
    val vehicle: RaceVehicleType = RaceVehicleType.SPORTS_CAR
)

fun defaultRaceStyles(): Map<PlayerId, RaceStyle> = mapOf(
    PlayerId.RED to RaceStyle(SnakeColorOption.RED, RaceVehicleType.SPORTS_CAR),
    PlayerId.BLUE to RaceStyle(SnakeColorOption.BLUE, RaceVehicleType.MOTORCYCLE),
    PlayerId.GREEN to RaceStyle(SnakeColorOption.GREEN, RaceVehicleType.F1_CAR),
    PlayerId.YELLOW to RaceStyle(SnakeColorOption.YELLOW, RaceVehicleType.SUPERBIKE)
)

enum class PaintAccessory(val storageKey: String) {
    NONE("none"),
    BERET("beret"),
    CAP("cap"),
    CROWN("crown"),
    HEADBAND("headband"),
    GLASSES("glasses");

    companion object {
        fun fromKey(key: String): PaintAccessory =
            entries.firstOrNull { it.storageKey == key } ?: NONE
    }
}

data class PaintStyle(
    val color: SnakeColorOption,
    val accessory: PaintAccessory = PaintAccessory.BERET
)

fun defaultPaintStyles(): Map<PlayerId, PaintStyle> = mapOf(
    PlayerId.RED to PaintStyle(SnakeColorOption.RED, PaintAccessory.BERET),
    PlayerId.BLUE to PaintStyle(SnakeColorOption.BLUE, PaintAccessory.CAP),
    PlayerId.GREEN to PaintStyle(SnakeColorOption.GREEN, PaintAccessory.HEADBAND),
    PlayerId.YELLOW to PaintStyle(SnakeColorOption.YELLOW, PaintAccessory.GLASSES)
)

enum class HockeyAccessory(val storageKey: String) {
    NONE("none"),
    HELMET("helmet"),
    VISOR("visor"),
    CAPTAIN_C("captain_c"),
    CROWN("crown"),
    SCARF("scarf");

    companion object {
        fun fromKey(key: String): HockeyAccessory =
            entries.firstOrNull { it.storageKey == key } ?: HELMET
    }
}

data class HockeyStyle(
    val color: SnakeColorOption,
    val accessory: HockeyAccessory = HockeyAccessory.HELMET
)

fun defaultHockeyStyles(): Map<PlayerId, HockeyStyle> = mapOf(
    PlayerId.RED to HockeyStyle(SnakeColorOption.RED, HockeyAccessory.HELMET),
    PlayerId.BLUE to HockeyStyle(SnakeColorOption.BLUE, HockeyAccessory.VISOR),
    PlayerId.GREEN to HockeyStyle(SnakeColorOption.GREEN, HockeyAccessory.CAPTAIN_C),
    PlayerId.YELLOW to HockeyStyle(SnakeColorOption.YELLOW, HockeyAccessory.CROWN)
)

data class PartyUiState(
    val screen: AppScreen = AppScreen.Welcome,
    val playerCount: Int = 2,
    val aiDifficulty: AiDifficulty = AiDifficulty.MEDIUM,
    val customPlayerNames: Map<PlayerId, String> = PlayerId.entries.associateWith { "" },
    val snakeStyles: Map<PlayerId, SnakeStyle> = defaultSnakeStyles(),
    val sumoStyles: Map<PlayerId, SumoStyle> = defaultSumoStyles(),
    val raceStyles: Map<PlayerId, RaceStyle> = defaultRaceStyles(),
    val paintStyles: Map<PlayerId, PaintStyle> = defaultPaintStyles(),
    val hockeyStyles: Map<PlayerId, HockeyStyle> = defaultHockeyStyles(),
    val tabletopMode: Boolean = true,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.AR,
    val isDarkTheme: Boolean = true,
    val showSettingsDialog: Boolean = false,
    val showAccessoriesDialog: Boolean = false,
    val showCloudHistoryDialog: Boolean = false,
    val sessionWins: Map<PlayerId, Int> = PlayerId.entries.associateWith { 0 },
    val highScores: Map<GameType, Int> = GameType.entries.associateWith { 0 },
    val tournamentFormat: TournamentFormat = TournamentFormat.SINGLE,
    val tournamentState: TournamentState? = null,
    val lastResult: RoundResult? = null
)
