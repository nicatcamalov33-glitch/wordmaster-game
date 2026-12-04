package com.example.domain

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ScoringEngine {

    private val HIGH_VALUE_LETTERS = setOf('J', 'Q', 'X', 'Z')
    private val MID_VALUE_LETTERS = setOf('K', 'V', 'W', 'Y', 'F', 'H')

    // Anti-cheat minimum delay between valid word submissions in live modes (milliseconds)
    const val MIN_SUBMISSION_INTERVAL_MS = 350L
    // Must stay <= Firestore security rule delta cap (500)
    const val MAX_SINGLE_WORD_SCORE = 500

    /**
     * Exact scoring engine specification:
     * - 3-letter words: 10 points
     * - 4-letter words: 20 points
     * - 5-letter words: 35 points
     * - 6-letter words: 55 points
     * - 7+ letter words: 100+ points (+25 per extra letter beyond 7)
     * Plus consecutive streak combo bonus, difficult vocabulary bonus, and speed battle bonus.
     */
    fun basePointsForLength(length: Int): Int = when {
        length < 3 -> 0
        length == 3 -> 10
        length == 4 -> 20
        length == 5 -> 35
        length == 6 -> 55
        else -> 100 + (length - 7) * 25
    }

    fun scoreWord(
        word: String,
        consecutiveStreak: Int,
        isRareWord: Boolean,
        isSpeedBattle: Boolean = false,
        isFirstFinder: Boolean = false,
        msSincePreviousWord: Long = Long.MAX_VALUE
    ): WordScoreBreakdown {
        val clean = word.trim().uppercase()
        val base = basePointsForLength(clean.length)

        val streakIndex = max(0, consecutiveStreak - 1)
        val rawComboBonus = when {
            consecutiveStreak >= 10 -> (base * 1.0f).roundToInt()
            consecutiveStreak >= 7 -> (base * 0.5f).roundToInt() + 10
            consecutiveStreak >= 4 -> (base * 0.25f).roundToInt() + 5
            streakIndex > 0 -> streakIndex * 5
            else -> 0
        }
        val multiplierLabel = when {
            consecutiveStreak >= 10 -> "×2.0 BLAZE"
            consecutiveStreak >= 7 -> "×1.5 HOT"
            consecutiveStreak >= 4 -> "×1.25 COMBO"
            consecutiveStreak >= 2 -> "+${streakIndex * 5} STREAK"
            else -> null
        }

        var letterDifficultyBonus = 0
        for (ch in clean) {
            if (ch in HIGH_VALUE_LETTERS) letterDifficultyBonus += 10
            else if (ch in MID_VALUE_LETTERS && clean.length >= 5) letterDifficultyBonus += 4
        }
        val rareDictBonus = if (isRareWord) 25 else 0
        val rarityBonus = (letterDifficultyBonus + rareDictBonus).coerceAtMost(80)

        var speedBonus = 0
        if (isSpeedBattle) {
            if (isFirstFinder) speedBonus += 20
            if (msSincePreviousWord in 350L..4200L) speedBonus += 10
        }

        val cappedCombo = rawComboBonus.coerceAtMost(
            (MAX_SINGLE_WORD_SCORE - base - rarityBonus - speedBonus).coerceAtLeast(0)
        )

        return WordScoreBreakdown(
            word = clean,
            basePoints = base,
            comboBonus = cappedCombo,
            rarityBonus = rarityBonus,
            speedBonus = speedBonus,
            multiplierLabel = multiplierLabel,
            isRareWord = isRareWord || letterDifficultyBonus >= 10,
            isFirstFinder = isSpeedBattle && isFirstFinder
        )
    }

    fun canFormFromRack(word: String, rack: String): Boolean {
        val w = word.trim().uppercase()
        if (w.length < 3) return false
        val counts = IntArray(26)
        for (ch in rack.uppercase()) {
            if (ch in 'A'..'Z') counts[ch - 'A']++
        }
        for (ch in w) {
            if (ch !in 'A'..'Z') return false
            val idx = ch - 'A'
            if (counts[idx] <= 0) return false
            counts[idx]--
        }
        return true
    }

    fun calculateLevel(xp: Int): Int {
        if (xp <= 0) return 1
        return (1 + floor(sqrt(xp / 120.0)).toInt()).coerceIn(1, 500)
    }

    fun xpForLevel(level: Int): Int {
        val l = (level - 1).coerceAtLeast(0)
        return l * l * 120
    }

    fun levelProgressFraction(xp: Int): Float {
        val lvl = calculateLevel(xp)
        val start = xpForLevel(lvl)
        val next = xpForLevel(lvl + 1)
        val span = (next - start).coerceAtLeast(1)
        return ((xp - start).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }

    fun calculateEloDelta(playerRating: Int, opponentRating: Int, outcome: MatchOutcome, botMatch: Boolean): Int {
        if (botMatch) {
            return when (outcome) {
                MatchOutcome.WIN -> 6
                MatchOutcome.DRAW -> 2
                MatchOutcome.LOSS -> -2
                MatchOutcome.SOLO -> 0
            }
        }
        val k = 32.0
        val expected = 1.0 / (1.0 + 10.0.pow((opponentRating - playerRating) / 400.0))
        val actual = when (outcome) {
            MatchOutcome.WIN -> 1.0
            MatchOutcome.DRAW -> 0.5
            MatchOutcome.LOSS -> 0.0
            MatchOutcome.SOLO -> return 0
        }
        return (k * (actual - expected)).roundToInt()
    }
}
