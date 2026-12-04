package com.example

import com.example.domain.CrosswordDirection
import com.example.domain.MatchOutcome
import com.example.domain.PuzzleCatalog
import com.example.domain.ScoringEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun scoringEngine_matchesExactLengthRules() {
        assertEquals(0, ScoringEngine.basePointsForLength(2))
        assertEquals(10, ScoringEngine.basePointsForLength(3))
        assertEquals(20, ScoringEngine.basePointsForLength(4))
        assertEquals(35, ScoringEngine.basePointsForLength(5))
        assertEquals(55, ScoringEngine.basePointsForLength(6))
        assertEquals(100, ScoringEngine.basePointsForLength(7))
        assertEquals(125, ScoringEngine.basePointsForLength(8))
        assertEquals(150, ScoringEngine.basePointsForLength(9))
    }

    @Test
    fun scoringEngine_appliesComboRarityAndSpeedBonusesWithinRuleCap() {
        val rareCombo = ScoringEngine.scoreWord(
            word = "QUARTZES",
            consecutiveStreak = 10,
            isRareWord = true,
            isSpeedBattle = true,
            isFirstFinder = true,
            msSincePreviousWord = 2000L
        )
        assertTrue(rareCombo.isRareWord)
        assertTrue(rareCombo.isFirstFinder)
        assertEquals(125, rareCombo.basePoints)
        assertEquals(30, rareCombo.speedBonus) // +20 first finder + 10 fast draw
        assertTrue(rareCombo.totalPoints <= ScoringEngine.MAX_SINGLE_WORD_SCORE)
    }

    @Test
    fun scoringEngine_validatesRackCounts() {
        assertTrue(ScoringEngine.canFormFromRack("STAR", "STARLING"))
        assertTrue(ScoringEngine.canFormFromRack("STARLING", "STARLING"))
        assertFalse(ScoringEngine.canFormFromRack("STARS", "STARLING")) // only one S
        assertFalse(ScoringEngine.canFormFromRack("AT", "STARLING")) // < 3 letters
    }

    @Test
    fun scoringEngine_eloDeltaDirection() {
        assertTrue(ScoringEngine.calculateEloDelta(1000, 1000, MatchOutcome.WIN, false) > 0)
        assertTrue(ScoringEngine.calculateEloDelta(1000, 1000, MatchOutcome.LOSS, false) < 0)
        assertEquals(0, ScoringEngine.calculateEloDelta(1000, 1000, MatchOutcome.DRAW, false))
        assertEquals(6, ScoringEngine.calculateEloDelta(1000, 1000, MatchOutcome.WIN, true))
    }

    @Test
    fun crosswordCatalog_allIntersectionsMatchAndStayInBounds() {
        assertTrue("Expected at least 10 crossword puzzles", PuzzleCatalog.allCrosswordPuzzles.size >= 10)
        for (puzzle in PuzzleCatalog.allCrosswordPuzzles) {
            val grid = Array(puzzle.rows) { CharArray(puzzle.cols) { '#' } }
            for (entry in puzzle.words) {
                val upper = entry.word.uppercase()
                upper.forEachIndexed { idx, ch ->
                    val r = if (entry.direction == CrosswordDirection.ACROSS) entry.row else entry.row + idx
                    val c = if (entry.direction == CrosswordDirection.ACROSS) entry.col + idx else entry.col
                    assertTrue(
                        "Out of bounds in ${puzzle.id} word '${upper}' at ($r,$c)",
                        r in 0 until puzzle.rows && c in 0 until puzzle.cols
                    )
                    val existing = grid[r][c]
                    assertTrue(
                        "Crossing conflict in ${puzzle.id} at ($r,$c): existing='$existing' vs '${upper}[$idx]'='$ch'",
                        existing == '#' || existing == ch
                    )
                    grid[r][c] = ch
                }
            }
        }
    }

    @Test
    fun detectiveCatalog_hasUniqueIdsAndValidWords() {
        val ids = PuzzleCatalog.allDetectivePuzzles.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        for (p in PuzzleCatalog.allDetectivePuzzles) {
            assertTrue("Word ${p.word} must be A-Z", p.word.all { it in 'A'..'Z' })
            assertTrue("Word ${p.word} length >= 4", p.word.length >= 4)
        }
    }
}
