package com.example.domain

import androidx.annotation.DrawableRes
import com.example.R

enum class GameMode(val firestoreValue: String, val title: String) {
    WORD_CHALLENGE("WORD_CHALLENGE", "Word Challenge"),
    WORD_DETECTIVE("WORD_DETECTIVE", "Word Detective"),
    WORD_MASTER("WORD_MASTER", "Word Master"),
    SPEED_BATTLE("SPEED_BATTLE", "Speed Battle"),
    DAILY_CHALLENGE("DAILY_CHALLENGE", "Daily Challenge"),
    TOURNAMENT("TOURNAMENT", "Tournament");

    companion object {
        fun fromRaw(raw: String): GameMode =
            entries.firstOrNull { it.firestoreValue == raw } ?: WORD_CHALLENGE
    }
}

enum class InputStyle {
    TILES,
    WHEEL
}

enum class BotDifficulty(
    val label: String,
    val description: String,
    val minDelayMs: Long,
    val maxDelayMs: Long,
    val preferLongChance: Float
) {
    CASUAL("Casual", "Steady 3-4 letter pace", 5200L, 8600L, 0.12f),
    SHARP("Sharp", "Quick combos & 5-letter finds", 3400L, 6200L, 0.35f),
    GRANDMASTER("Grandmaster", "Relentless rare vocabulary", 2200L, 4200L, 0.60f)
}

enum class MatchOutcome(val firestoreValue: String) {
    WIN("WIN"),
    LOSS("LOSS"),
    DRAW("DRAW"),
    SOLO("SOLO");

    companion object {
        fun fromRaw(raw: String): MatchOutcome =
            entries.firstOrNull { it.firestoreValue == raw } ?: SOLO
    }
}

enum class RoomStatus(val firestoreValue: String) {
    WAITING("WAITING"),
    COUNTDOWN("COUNTDOWN"),
    ACTIVE("ACTIVE"),
    FINISHED("FINISHED"),
    CANCELLED("CANCELLED");

    companion object {
        fun fromRaw(raw: String): RoomStatus =
            entries.firstOrNull { it.firestoreValue == raw } ?: WAITING
    }
}

data class WordScoreBreakdown(
    val word: String,
    val basePoints: Int,
    val comboBonus: Int,
    val rarityBonus: Int,
    val speedBonus: Int,
    val multiplierLabel: String?,
    val isRareWord: Boolean,
    val isFirstFinder: Boolean
) {
    val totalPoints: Int get() = basePoints + comboBonus + rarityBonus + speedBonus
}

data class SolvedWordEntry(
    val word: String,
    val points: Int,
    val isRare: Boolean,
    val isFirstFinder: Boolean = false,
    val comboStep: Int = 1,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class DetectiveDifficulty(val label: String, val basePoints: Int) {
    NOVICE("Novice", 120),
    SCHOLAR("Scholar", 180),
    MASTER("Master", 260),
    GRANDMASTER("Grandmaster", 360)
}

data class DetectivePuzzle(
    val id: String,
    val levelNumber: Int,
    val word: String,
    val packId: String,
    val difficulty: DetectiveDifficulty,
    val primaryClue: String,
    val categoryHint: String,
    val synonymHint: String
)

enum class CrosswordDirection {
    ACROSS,
    DOWN
}

enum class CrosswordDifficulty(val label: String, val bonusPoints: Int) {
    EASY("Easy • 5×5", 160),
    MEDIUM("Medium • 7×7", 280),
    HARD("Hard • 9×9", 450)
}

data class CrosswordWord(
    val number: Int,
    val word: String,
    val clue: String,
    val row: Int,
    val col: Int,
    val direction: CrosswordDirection
)

data class CrosswordPuzzle(
    val id: String,
    val title: String,
    val packId: String,
    val difficulty: CrosswordDifficulty,
    val rows: Int,
    val cols: Int,
    val words: List<CrosswordWord>
) {
    fun solutionGrid(): Array<CharArray> {
        val grid = Array(rows) { CharArray(cols) { '#' } }
        for (entry in words) {
            entry.word.forEachIndexed { idx, ch ->
                val r = if (entry.direction == CrosswordDirection.ACROSS) entry.row else entry.row + idx
                val c = if (entry.direction == CrosswordDirection.ACROSS) entry.col + idx else entry.col
                if (r in 0 until rows && c in 0 until cols) {
                    grid[r][c] = ch.uppercaseChar()
                }
            }
        }
        return grid
    }
}

data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val badgeCode: String,
    val xpReward: Int
)

enum class ProductCategory(val label: String) {
    SUBSCRIPTION("Subscription"),
    PUZZLE_PACK("Puzzle Packs"),
    THEME("Dark Themes"),
    FEATURE("Pro Features")
}

data class StoreProduct(
    val id: String,
    val title: String,
    val subtitle: String,
    val displayPrice: String,
    val category: ProductCategory,
    val highlightTag: String? = null,
    val themeId: String? = null,
    val includesIds: List<String> = emptyList()
)

data class AvatarPreset(
    val id: String,
    val label: String,
    @DrawableRes val drawableRes: Int? = null,
    val monogram: String = "W"
)

val AvatarPresets = listOf(
    AvatarPreset("avatar_cyber", "Cyber Owl", R.drawable.img_avatar_cyber_1796408365756),
    AvatarPreset("avatar_nebula", "Nebula Wolf", R.drawable.img_avatar_nebula_1796408365732),
    AvatarPreset("avatar_crown", "Crown Knight", R.drawable.img_avatar_crown_1796408366030),
    AvatarPreset("crest_bolt", "Volt Crest", null, "V"),
    AvatarPreset("crest_nova", "Nova Crest", null, "N"),
    AvatarPreset("crest_apex", "Apex Crest", null, "A")
)

data class AudioPreferences(
    val musicMuted: Boolean = false,
    val sfxMuted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val preferredInput: InputStyle = InputStyle.TILES,
    val customAvatarUri: String? = null
)

data class GameSessionResult(
    val mode: GameMode,
    val score: Int,
    val wordsFound: List<SolvedWordEntry>,
    val durationSec: Int,
    val outcome: MatchOutcome = MatchOutcome.SOLO,
    val opponentName: String = "",
    val opponentScore: Int = 0,
    val botMatch: Boolean = false,
    val detectiveLevelCompleted: Int? = null,
    val crosswordSolvedId: String? = null,
    val dailyDateKey: String? = null,
    val tournamentCode: String? = null
)

data class RankTier(
    val name: String,
    val minRating: Int,
    val shortCode: String
)

val RankTiers = listOf(
    RankTier("Bronze", 0, "BRZ"),
    RankTier("Silver", 950, "SLV"),
    RankTier("Gold", 1100, "GLD"),
    RankTier("Platinum", 1280, "PLT"),
    RankTier("Diamond", 1480, "DMD"),
    RankTier("Master", 1700, "MST"),
    RankTier("Grandmaster", 1950, "GM")
)

fun rankTierForRating(rating: Int): RankTier =
    RankTiers.lastOrNull { rating >= it.minRating } ?: RankTiers.first()

object StoreSkus {
    const val PRO_PASS = "sub_pro_pass"
    const val PACK_LITERARY = "pack_literary"
    const val PACK_SCIFI_CROSSWORD = "pack_scifi_crossword"
    const val PACK_RARE_LEXICON = "pack_rare_lexicon"
    const val FEATURE_ADVANCED_STATS = "feature_advanced_stats"
    const val FEATURE_CUSTOM_TOURNAMENTS = "feature_custom_tournaments"
    const val THEME_AURORA = "theme_aurora"
    const val THEME_SOLAR = "theme_solar"
    const val THEME_CRIMSON = "theme_crimson"
}
