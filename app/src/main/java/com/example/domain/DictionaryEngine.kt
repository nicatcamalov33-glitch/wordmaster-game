package com.example.domain

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.random.Random

/**
 * Offline zero-latency English dictionary, rarity lookup, and solvable rack generator.
 */
class DictionaryEngine {

    private val words = HashSet<String>(8192)
    private val rareWords = HashSet<String>(512)
    private val rackSeeds = mutableListOf<String>()
    private val rareRackSeeds = mutableListOf<String>()

    @Volatile
    var isLoaded: Boolean = false
        private set

    val wordCount: Int get() = words.size

    suspend fun load(context: Context) {
        if (isLoaded) return
        withContext(Dispatchers.IO) {
            if (isLoaded) return@withContext
            val localWords = HashSet<String>(8192)
            val localRare = HashSet<String>(512)

            loadAssetWordFile(context, "dictionary_en.txt", localWords, null)
            loadAssetWordFile(context, "rare_words_en.txt", localWords, localRare)

            // Guarantee all curated Detective & Crossword words are valid
            PuzzleCatalog.allDetectivePuzzles.forEach { puzzle ->
                val clean = puzzle.word.uppercase(Locale.US)
                localWords.add(clean)
                if (puzzle.packId == StoreSkus.PACK_RARE_LEXICON ||
                    puzzle.difficulty == DetectiveDifficulty.GRANDMASTER
                ) {
                    localRare.add(clean)
                }
            }
            PuzzleCatalog.allCrosswordPuzzles.forEach { cw ->
                cw.words.forEach { entry ->
                    localWords.add(entry.word.uppercase(Locale.US))
                }
            }

            DEFAULT_RACK_SEEDS.forEach { seed ->
                localWords.add(seed)
                rackSeeds.add(seed)
            }
            RARE_RACK_SEEDS.forEach { seed ->
                localWords.add(seed)
                localRare.add(seed)
                rareRackSeeds.add(seed)
            }

            // Expand clean regular noun/verb inflections for richer anagram coverage
            val expanded = ArrayList<String>(localWords.size)
            for (word in localWords) {
                if (word.length in 3..8 && word !in INVARIANT_WORDS) {
                    val last = word.last()
                    if (last in "BDFGKLMNPRT") {
                        expanded.add(word + "S")
                    }
                    if (last == 'E' && word.length in 3..7) {
                        expanded.add(word + "D")
                        expanded.add(word + "R")
                        expanded.add(word + "S")
                    }
                }
            }
            localWords.addAll(expanded)

            synchronized(this) {
                words.clear()
                words.addAll(localWords)
                rareWords.clear()
                rareWords.addAll(localRare)
                isLoaded = true
            }
        }
    }

    private fun loadAssetWordFile(
        context: Context,
        fileName: String,
        target: MutableSet<String>,
        rareTarget: MutableSet<String>?
    ) {
        try {
            context.assets.open(fileName).bufferedReader().useLines { lines ->
                lines.forEach { rawLine ->
                    val line = rawLine.trim()
                    if (line.isEmpty() || line.startsWith("#")) return@forEach
                    line.split(',', ' ', '\t').forEach { token ->
                        val clean = token.trim().uppercase(Locale.US)
                        if (clean.length in 3..12 && clean.all { it in 'A'..'Z' }) {
                            target.add(clean)
                            rareTarget?.add(clean)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Keep catalog & seed words loaded even if asset read fails
        }
    }

    fun isValidWord(word: String): Boolean {
        val clean = word.trim().uppercase(Locale.US)
        if (clean.length < 3) return false
        return clean in words
    }

    fun isRareWord(word: String): Boolean {
        val clean = word.trim().uppercase(Locale.US)
        if (clean in rareWords) return true
        val rareLetters = clean.count { it in "JQXZ" }
        return rareLetters >= 1 && clean.length >= 5
    }

    fun canFormWord(word: String, rack: String): Boolean =
        ScoringEngine.canFormFromRack(word, rack)

    fun findAllValidWords(rack: String): List<String> {
        val rackUpper = rack.trim().uppercase(Locale.US)
        val rackCounts = IntArray(26)
        for (ch in rackUpper) {
            if (ch in 'A'..'Z') rackCounts[ch - 'A']++
        }
        val result = ArrayList<String>(64)
        for (w in words) {
            if (w.length < 3 || w.length > rackUpper.length) continue
            if (matchesCounts(w, rackCounts)) {
                result.add(w)
            }
        }
        return result.sortedWith(compareByDescending<String> { it.length }.thenBy { it })
    }

    private fun matchesCounts(word: String, rackCounts: IntArray): Boolean {
        val used = IntArray(26)
        for (i in word.indices) {
            val idx = word[i] - 'A'
            if (idx !in 0..25) return false
            used[idx]++
            if (used[idx] > rackCounts[idx]) return false
        }
        return true
    }

    fun generateSolvableRack(
        seed: Long = System.nanoTime(),
        useRarePack: Boolean = false
    ): String {
        val rng = Random(seed)
        val pool = when {
            useRarePack && rareRackSeeds.isNotEmpty() -> rareRackSeeds
            rackSeeds.isNotEmpty() -> rackSeeds
            else -> DEFAULT_RACK_SEEDS
        }
        val chosen = pool[rng.nextInt(pool.size)].toCharArray()
        for (i in chosen.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = chosen[i]
            chosen[i] = chosen[j]
            chosen[j] = tmp
        }
        return String(chosen)
    }

    fun generateDailyRack(dateKey: String = todayUtcDateKey()): String {
        var hash = 1125899906842597L
        for (ch in dateKey) {
            hash = 31L * hash + ch.code
        }
        val rng = Random(hash)
        val combined = DEFAULT_RACK_SEEDS + RARE_RACK_SEEDS.take(8)
        val chosen = combined[rng.nextInt(combined.size)].toCharArray()
        for (i in chosen.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = chosen[i]
            chosen[i] = chosen[j]
            chosen[j] = tmp
        }
        return String(chosen)
    }

    fun generateRoomCode(length: Int = 6): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..length).map { alphabet[Random.nextInt(alphabet.length)] }.joinToString("")
    }

    companion object {
        fun todayUtcDateKey(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            return sdf.format(Date())
        }

        fun yesterdayUtcDateKey(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            return sdf.format(Date(System.currentTimeMillis() - 86_400_000L))
        }

        val DEFAULT_RACK_SEEDS = listOf(
            "STARLING", "PAINTERS", "MASTERED", "TRIANGLE", "STREAMED",
            "LANTERNS", "CREATING", "PLATTERS", "GARDENER", "CHAPTERS",
            "PLANETS", "GARDENS", "PAINTER", "CRYSTAL", "PHANTOMS",
            "STORMIER", "TRACKING", "SPARKING", "CASTLING", "BRIGHTEN",
            "SHATTERS", "CLUSTERS", "CRATERS", "TRAINERS", "ROASTING",
            "COASTING", "FLOATING", "GRASPING", "CHANTING", "REACTION",
            "CREATION", "RELATION", "MAGNETIC", "VOLCANIC", "MONARCHS",
            "ORCHARDS", "HARVESTS", "SILENCED", "CRIMSONS", "EXPLORED",
            "TRAVELER", "DISCOVER", "PRINTERS", "SLANTING", "SPARTANS",
            "MARINERS", "MINERALS", "SCARLETS", "GRANITES", "RESINATE",
            "ASTERISK", "ALERTING", "ALTERING", "PARTNERS", "STRANGER",
            "RANGERS", "CAPTAINS", "FORTUNES"
        )

        val RARE_RACK_SEEDS = listOf(
            "QUARTZES", "ZEPHYRS", "ALCHEMY", "EQUINOX", "PARADOX",
            "SPHINXES", "VORTEXES", "AZIMUTHS", "CIPHERS", "KINETICS",
            "MYSTICAL", "OBELISKS", "PHARAOHS", "SOLSTICE", "CHIMERAS",
            "DYNAMICS", "ECLIPSED", "GALAXIES", "HEXAGONS", "OXYGENIC",
            "QUIVERED", "SPECTRUM", "XENOLITH", "ZIRCONIA"
        )

        private val INVARIANT_WORDS = setOf(
            "THE", "AND", "FOR", "ARE", "BUT", "NOT", "YOU", "ALL", "CAN", "HAD", "HER",
            "WAS", "ONE", "OUR", "OUT", "HAS", "HIS", "HOW", "ITS", "MAY", "NEW", "NOW",
            "OLD", "WHO", "DID", "TOO", "ANY", "FROM", "THAT", "THIS", "WITH", "HAVE",
            "THEY", "WILL", "YOUR", "WHAT", "WHEN", "THEM", "THEN", "THAN", "INTO",
            "JUST", "ONLY", "OVER", "SUCH", "VERY", "ALSO", "BEEN", "MOST", "MUCH",
            "EACH", "EVEN", "BOTH", "UPON", "EVER", "NEAR", "SOON", "AWAY", "HERE",
            "DOWN", "ABOUT", "AFTER", "AGAIN", "COULD", "WOULD", "SHOULD", "WHERE",
            "WHICH", "WHILE", "THEIR", "THERE", "THESE", "THOSE", "UNDER", "NEVER",
            "OFTEN", "STILL", "SINCE", "UNTIL", "BEING", "BELOW", "ABOVE", "ALONG",
            "ELSE", "NONE", "ONCE", "SOME", "MORE", "SAME", "HERE", "DONE", "GONE"
        )
    }
}
