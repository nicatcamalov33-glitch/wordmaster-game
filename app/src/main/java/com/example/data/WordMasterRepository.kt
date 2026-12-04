package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.DictionaryEngine
import com.example.domain.GameMode
import com.example.domain.GameSessionResult
import com.example.domain.MatchOutcome
import com.example.domain.ScoringEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

/**
 * Cloud Firestore repository strictly bound to R.string.firestore_database_id.
 * Never self-authenticates; enforces active Google Sign-In UID on every call.
 */
class WordMasterRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun sanitizeDisplayName(raw: String?): String {
        val cleaned = (raw ?: "WordPlayer")
            .replace(Regex("[^A-Za-z0-9 _\\-.]"), "")
            .trim()
            .take(24)
        return if (cleaned.length >= 2) cleaned else "WordPlayer"
    }

    // -------------------------------------------------------------------------
    // USER PROFILE & PUBLIC RANKINGS
    // -------------------------------------------------------------------------

    suspend fun ensureUserProfile(): Result<UserProfileDoc> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfileDoc::class.java, estimate)
                    ?: UserProfileDoc(userId = uid)
                ensureRankingDoc(existing)
                Result.success(existing)
            } else {
                val initialName = sanitizeDisplayName(auth.currentUser?.displayName)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to initialName,
                    "avatarId" to "avatar_cyber",
                    "totalPoints" to 0L,
                    "xp" to 0L,
                    "level" to 1L,
                    "rankRating" to 1000L,
                    "gamesPlayed" to 0L,
                    "wins" to 0L,
                    "losses" to 0L,
                    "draws" to 0L,
                    "dailyStreak" to 0L,
                    "longestStreak" to 0L,
                    "bestWordChallenge" to 0L,
                    "bestWordDetective" to 0L,
                    "bestWordMaster" to 0L,
                    "bestSpeedBattle" to 0L,
                    "bestDailyChallenge" to 0L,
                    "totalWordsFound" to 0L,
                    "rareWordsFound" to 0L,
                    "bestWord" to "",
                    "words3Count" to 0L,
                    "words4Count" to 0L,
                    "words5Count" to 0L,
                    "words6Count" to 0L,
                    "words7PlusCount" to 0L,
                    "unlockedAchievements" to emptyList<String>(),
                    "unlockedEntitlements" to emptyList<String>(),
                    "activeThemeId" to "cyber_neon",
                    "detectiveLevel" to 1L,
                    "crosswordSolvedIds" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                val created = UserProfileDoc(
                    id = uid,
                    userId = uid,
                    displayName = initialName,
                    avatarId = "avatar_cyber",
                    level = 1L,
                    rankRating = 1000L,
                    activeThemeId = "cyber_neon",
                    detectiveLevel = 1L
                )
                ensureRankingDoc(created)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureRankingDoc(profile: UserProfileDoc) {
        val uid = profile.userId.ifBlank { return }
        val rankPath = "playerRankings/$uid"
        try {
            val ref = db.collection("playerRankings").document(uid)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "displayName" to sanitizeDisplayName(profile.displayName),
                        "avatarId" to profile.avatarId.ifBlank { "avatar_cyber" }.take(32),
                        "rankRating" to profile.rankRating.coerceIn(0L, 10000L),
                        "totalPoints" to profile.totalPoints.coerceIn(0L, 100_000_000L),
                        "level" to profile.level.coerceIn(1L, 500L),
                        "wins" to profile.wins.coerceIn(0L, 1_000_000L),
                        "dailyStreak" to profile.dailyStreak.coerceIn(0L, 10000L),
                        "visibility" to "PUBLIC",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to sanitizeDisplayName(profile.displayName),
                        "avatarId" to profile.avatarId.ifBlank { "avatar_cyber" }.take(32),
                        "rankRating" to profile.rankRating.coerceIn(0L, 10000L),
                        "totalPoints" to profile.totalPoints.coerceIn(0L, 100_000_000L),
                        "level" to profile.level.coerceIn(1L, 500L),
                        "wins" to profile.wins.coerceIn(0L, 1_000_000L),
                        "dailyStreak" to profile.dailyStreak.coerceIn(0L, 10000L),
                        "visibility" to "PUBLIC",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, rankPath)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfileDoc?> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(null)
            return@flow
        }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(UserProfileDoc::class.java, estimate) else null
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfileIdentity(displayName: String, avatarId: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanName = sanitizeDisplayName(displayName)
            val cleanAvatar = avatarId.ifBlank { "avatar_cyber" }.take(32)
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "avatarId" to cleanAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Sync public ranking card if present
            val rankRef = db.collection("playerRankings").document(uid)
            if (rankRef.get().await().exists()) {
                rankRef.update(
                    mapOf(
                        "displayName" to cleanName,
                        "avatarId" to cleanAvatar,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateActiveTheme(themeId: String): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            db.collection("users").document(uid).update(
                mapOf(
                    "activeThemeId" to themeId.take(32),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUnlockedEntitlements(entitlements: List<String>): Result<Unit> {
        val path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val bounded = entitlements.distinct().take(32)
            db.collection("users").document(uid).update(
                mapOf(
                    "unlockedEntitlements" to bounded,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    data class RecordedSessionSummary(
        val xpGained: Int,
        val eloDelta: Int,
        val leveledUp: Boolean,
        val newLevel: Int,
        val newlyUnlockedAchievements: List<String>
    )

    suspend fun recordGameSession(
        currentProfile: UserProfileDoc,
        result: GameSessionResult,
        maxComboInSession: Int = 1
    ): Result<RecordedSessionSummary> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val userPath = "users/$uid"
        return try {
            val safeScore = result.score.coerceIn(0, 50000)
            val safeWords = result.wordsFound
            val rareCount = safeWords.count { it.isRare }
            val w3 = safeWords.count { it.word.length == 3 }
            val w4 = safeWords.count { it.word.length == 4 }
            val w5 = safeWords.count { it.word.length == 5 }
            val w6 = safeWords.count { it.word.length == 6 }
            val w7 = safeWords.count { it.word.length >= 7 }

            val sessionBestWord = safeWords
                .maxWithOrNull(compareBy<com.example.domain.SolvedWordEntry> { it.word.length }.thenBy { it.points })
                ?.word?.take(24) ?: ""
            val overallBestWord = if (sessionBestWord.length >= currentProfile.bestWord.length && sessionBestWord.isNotBlank()) {
                sessionBestWord
            } else {
                currentProfile.bestWord.take(24)
            }

            val eloDelta = if (result.mode == GameMode.SPEED_BATTLE) {
                ScoringEngine.calculateEloDelta(
                    playerRating = currentProfile.rankRating.toInt(),
                    opponentRating = currentProfile.rankRating.toInt(),
                    outcome = result.outcome,
                    botMatch = result.botMatch
                )
            } else 0

            val newRankRating = (currentProfile.rankRating + eloDelta).coerceIn(100L, 10000L)
            val newGamesPlayed = currentProfile.gamesPlayed + 1L
            val newWins = currentProfile.wins + if (result.outcome == MatchOutcome.WIN) 1L else 0L
            val newLosses = currentProfile.losses + if (result.outcome == MatchOutcome.LOSS) 1L else 0L
            val newDraws = currentProfile.draws + if (result.outcome == MatchOutcome.DRAW) 1L else 0L
            val newTotalWords = currentProfile.totalWordsFound + safeWords.size.toLong()
            val newRareWords = currentProfile.rareWordsFound + rareCount.toLong()

            var newDailyStreak = currentProfile.dailyStreak
            var newLongestStreak = currentProfile.longestStreak
            var newLastDaily = currentProfile.lastDailyDate
            if (result.mode == GameMode.DAILY_CHALLENGE && !result.dailyDateKey.isNullOrBlank()) {
                val today = result.dailyDateKey
                val yesterday = DictionaryEngine.yesterdayUtcDateKey()
                if (currentProfile.lastDailyDate != today) {
                    newDailyStreak = if (currentProfile.lastDailyDate == yesterday) {
                        currentProfile.dailyStreak + 1L
                    } else {
                        1L
                    }
                    newLongestStreak = maxOf(currentProfile.longestStreak, newDailyStreak)
                    newLastDaily = today
                }
            }

            val newDetectiveLevel = if (result.detectiveLevelCompleted != null) {
                maxOf(currentProfile.detectiveLevel, (result.detectiveLevelCompleted + 1).toLong()).coerceAtMost(500L)
            } else currentProfile.detectiveLevel

            val newCrosswordIds = if (!result.crosswordSolvedId.isNullOrBlank()) {
                (currentProfile.crosswordSolvedIds + result.crosswordSolvedId).distinct().take(200)
            } else currentProfile.crosswordSolvedIds

            // Compute newly unlocked achievements
            val ownedBadges = currentProfile.unlockedAchievements.toMutableSet()
            val newlyUnlocked = mutableListOf<String>()
            fun unlock(id: String, condition: Boolean) {
                if (condition && ownedBadges.add(id)) newlyUnlocked.add(id)
            }
            unlock("first_word", newTotalWords >= 1)
            unlock("wordsmith_50", newTotalWords >= 50)
            unlock("lexicon_250", newTotalWords >= 250)
            unlock("combo_5", maxComboInSession >= 5)
            unlock("combo_10", maxComboInSession >= 10)
            unlock("seven_letter", w7 > 0 || currentProfile.words7PlusCount > 0)
            unlock("rare_hunter", newRareWords >= 5)
            unlock("detective_5", newDetectiveLevel > 5)
            unlock("crossword_1", newCrosswordIds.isNotEmpty())
            unlock("crossword_3", newCrosswordIds.size >= 3)
            unlock("speed_winner", newWins >= 1)
            unlock("speed_5_wins", newWins >= 5)
            unlock("daily_first", newLastDaily.isNotBlank())
            unlock("daily_streak_3", newDailyStreak >= 3)

            val badgeXp = newlyUnlocked.size * 75
            val winXp = if (result.outcome == MatchOutcome.WIN) 60 else 20
            val xpGained = (safeScore / 2 + winXp + badgeXp).coerceIn(10, 5000)
            val newXp = (currentProfile.xp + xpGained).coerceAtMost(100_000_000L)
            val newLevel = ScoringEngine.calculateLevel(newXp.toInt()).toLong()
            val leveledUp = newLevel > currentProfile.level
            val newTotalPoints = (currentProfile.totalPoints + safeScore).coerceAtMost(100_000_000L)

            val bestChallenge = if (result.mode == GameMode.WORD_CHALLENGE)
                maxOf(currentProfile.bestWordChallenge, safeScore.toLong()) else currentProfile.bestWordChallenge
            val bestDetective = if (result.mode == GameMode.WORD_DETECTIVE)
                maxOf(currentProfile.bestWordDetective, safeScore.toLong()) else currentProfile.bestWordDetective
            val bestMaster = if (result.mode == GameMode.WORD_MASTER)
                maxOf(currentProfile.bestWordMaster, safeScore.toLong()) else currentProfile.bestWordMaster
            val bestBattle = if (result.mode == GameMode.SPEED_BATTLE)
                maxOf(currentProfile.bestSpeedBattle, safeScore.toLong()) else currentProfile.bestSpeedBattle
            val bestDaily = if (result.mode == GameMode.DAILY_CHALLENGE)
                maxOf(currentProfile.bestDailyChallenge, safeScore.toLong()) else currentProfile.bestDailyChallenge

            val profileUpdates = buildMap<String, Any> {
                put("totalPoints", newTotalPoints)
                put("xp", newXp)
                put("level", newLevel)
                put("rankRating", newRankRating)
                put("gamesPlayed", newGamesPlayed)
                put("wins", newWins)
                put("losses", newLosses)
                put("draws", newDraws)
                put("dailyStreak", newDailyStreak)
                put("longestStreak", newLongestStreak)
                if (newLastDaily.isNotBlank()) put("lastDailyDate", newLastDaily.take(16))
                put("bestWordChallenge", bestChallenge.coerceAtMost(100_000L))
                put("bestWordDetective", bestDetective.coerceAtMost(100_000L))
                put("bestWordMaster", bestMaster.coerceAtMost(100_000L))
                put("bestSpeedBattle", bestBattle.coerceAtMost(100_000L))
                put("bestDailyChallenge", bestDaily.coerceAtMost(100_000L))
                put("totalWordsFound", newTotalWords)
                put("rareWordsFound", newRareWords)
                put("bestWord", overallBestWord)
                put("words3Count", currentProfile.words3Count + w3)
                put("words4Count", currentProfile.words4Count + w4)
                put("words5Count", currentProfile.words5Count + w5)
                put("words6Count", currentProfile.words6Count + w6)
                put("words7PlusCount", currentProfile.words7PlusCount + w7)
                put("unlockedAchievements", ownedBadges.toList().take(64))
                put("detectiveLevel", newDetectiveLevel)
                put("crosswordSolvedIds", newCrosswordIds)
                put("updatedAt", FieldValue.serverTimestamp())
            }

            db.collection("users").document(uid).update(profileUpdates).await()

            // Save match history record (strip optional empty keys cleanly)
            val matchPayload = buildMap<String, Any> {
                put("userId", uid)
                put("mode", result.mode.firestoreValue)
                put("score", safeScore.toLong())
                if (result.opponentName.isNotBlank()) {
                    put("opponentName", result.opponentName.take(40))
                    put("opponentScore", result.opponentScore.coerceIn(0, 50000).toLong())
                }
                put("outcome", result.outcome.firestoreValue)
                put("botMatch", result.botMatch)
                put("wordsFoundCount", safeWords.size.coerceIn(0, 500).toLong())
                if (sessionBestWord.isNotBlank()) put("bestWord", sessionBestWord)
                put("durationSec", result.durationSec.coerceIn(1, 3600).toLong())
                put("createdAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).collection("matches").document().set(matchPayload).await()

            // Sync public player ranking card
            ensureRankingDoc(
                currentProfile.copy(
                    userId = uid,
                    totalPoints = newTotalPoints,
                    level = newLevel,
                    rankRating = newRankRating,
                    wins = newWins,
                    dailyStreak = newDailyStreak
                )
            )

            // If Daily Challenge, submit single ranked global entry
            if (result.mode == GameMode.DAILY_CHALLENGE && !result.dailyDateKey.isNullOrBlank()) {
                submitDailyEntry(
                    dateKey = result.dailyDateKey,
                    displayName = currentProfile.displayName,
                    avatarId = currentProfile.avatarId,
                    score = safeScore,
                    wordsFound = safeWords.size,
                    bestWord = sessionBestWord,
                    elapsedSec = result.durationSec
                )
            }

            // If Tournament round, submit/update entry
            if (result.mode == GameMode.TOURNAMENT && !result.tournamentCode.isNullOrBlank()) {
                submitTournamentScore(
                    code = result.tournamentCode,
                    displayName = currentProfile.displayName,
                    avatarId = currentProfile.avatarId,
                    score = safeScore,
                    wordsFound = safeWords.size,
                    bestWord = sessionBestWord
                )
            }

            Result.success(
                RecordedSessionSummary(
                    xpGained = xpGained,
                    eloDelta = eloDelta,
                    leveledUp = leveledUp,
                    newLevel = newLevel.toInt(),
                    newlyUnlockedAchievements = newlyUnlocked
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    fun observeMatchHistory(uid: String): Flow<List<MatchRecordDoc>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/matches"
        emitAll(
            db.collection("users").document(uid).collection("matches")
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchRecordDoc::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeGlobalRankings(): Flow<List<PlayerRankingDoc>> = flow {
        val uid = auth.currentUser?.uid ?: run { emit(emptyList()); return@flow }
        val path = "playerRankings"
        emitAll(
            db.collection("playerRankings")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlayerRankingDoc::class.java, estimate)
                        .sortedWith(
                            compareByDescending<PlayerRankingDoc> { it.rankRating }
                                .thenByDescending { it.totalPoints }
                        )
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // -------------------------------------------------------------------------
    // DAILY CHALLENGE GLOBAL LEADERBOARD
    // -------------------------------------------------------------------------

    fun observeDailyLeaderboard(dateKey: String): Flow<List<DailyEntryDoc>> = flow {
        val uid = auth.currentUser?.uid ?: run { emit(emptyList()); return@flow }
        val path = "dailyEntries"
        emitAll(
            db.collection("dailyEntries")
                .whereEqualTo("dateKey", dateKey)
                .whereEqualTo("visibility", "PUBLIC")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DailyEntryDoc::class.java, estimate)
                        .sortedWith(
                            compareByDescending<DailyEntryDoc> { it.score }
                                .thenBy { it.elapsedSec }
                        )
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitDailyEntry(
        dateKey: String,
        displayName: String,
        avatarId: String,
        score: Int,
        wordsFound: Int,
        bestWord: String,
        elapsedSec: Int
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docId = "${dateKey}_$uid"
        val path = "dailyEntries/$docId"
        return try {
            val ref = db.collection("dailyEntries").document(docId)
            if (ref.get().await().exists()) {
                // Already submitted today's ranked entry; preserve immutable record
                return Result.success(Unit)
            }
            ref.set(
                mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "displayName" to sanitizeDisplayName(displayName),
                    "avatarId" to avatarId.ifBlank { "avatar_cyber" }.take(32),
                    "score" to score.coerceIn(0, 25000).toLong(),
                    "wordsFound" to wordsFound.coerceIn(0, 200).toLong(),
                    "bestWord" to bestWord.take(24),
                    "elapsedSec" to elapsedSec.coerceIn(1, 600).toLong(),
                    "visibility" to "PUBLIC",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // SPEED BATTLE LIVE MULTIPLAYER ROOMS
    // -------------------------------------------------------------------------

    suspend fun createBattleRoom(
        roomCode: String,
        isPublic: Boolean,
        letters: String,
        durationSec: Int,
        hostName: String,
        hostAvatarId: String
    ): Result<String> {
        val cleanCode = roomCode.trim().uppercase(Locale.US)
        val path = "battleRooms/$cleanCode"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "roomCode" to cleanCode,
                "visibility" to if (isPublic) "PUBLIC" else "PRIVATE",
                "status" to "WAITING",
                "hostUid" to uid,
                "hostName" to sanitizeDisplayName(hostName),
                "hostAvatarId" to hostAvatarId.ifBlank { "avatar_cyber" }.take(32),
                "hostScore" to 0L,
                "hostWords" to emptyList<String>(),
                "guestScore" to 0L,
                "guestWords" to emptyList<String>(),
                "memberUids" to listOf(uid),
                "letters" to letters.uppercase(Locale.US).take(10),
                "durationSec" to durationSec.coerceIn(30, 180).toLong(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("battleRooms").document(cleanCode).set(payload).await()
            Result.success(cleanCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun findOrCreatePublicBattleRoom(
        fallbackCode: String,
        fallbackLetters: String,
        durationSec: Int,
        playerName: String,
        playerAvatarId: String
    ): Result<String> {
        val path = "battleRooms"
        return try {
            val uid = requireUserId()
            val openRooms = db.collection("battleRooms")
                .whereEqualTo("visibility", "PUBLIC")
                .whereEqualTo("status", "WAITING")
                .limit(15)
                .get()
                .await()

            val candidate = openRooms.documents.firstOrNull { doc ->
                val host = doc.getString("hostUid")
                val guest = doc.getString("guestUid")
                host != null && host != uid && guest == null
            }

            if (candidate != null) {
                val joinRes = joinBattleRoomByCode(candidate.id, playerName, playerAvatarId)
                if (joinRes.isSuccess) return joinRes
            }

            createBattleRoom(
                roomCode = fallbackCode,
                isPublic = true,
                letters = fallbackLetters,
                durationSec = durationSec,
                hostName = playerName,
                hostAvatarId = playerAvatarId
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun joinBattleRoomByCode(
        roomCode: String,
        guestName: String,
        guestAvatarId: String
    ): Result<String> {
        val cleanCode = roomCode.trim().uppercase(Locale.US)
        if (!cleanCode.matches(Regex("^[A-Z0-9]{6,8}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character room code."))
        }
        val path = "battleRooms/$cleanCode"
        return try {
            val uid = requireUserId()
            val ref = db.collection("battleRooms").document(cleanCode)
            db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) throw IllegalStateException("Room $cleanCode not found.")
                val status = snap.getString("status") ?: ""
                val hostUid = snap.getString("hostUid") ?: ""
                val guestUid = snap.getString("guestUid")
                if (hostUid == uid) throw IllegalStateException("You are already hosting room $cleanCode.")
                if (status != "WAITING" || guestUid != null) {
                    throw IllegalStateException("Room $cleanCode is already in progress or full.")
                }
                tx.update(
                    ref,
                    mapOf(
                        "guestUid" to uid,
                        "guestName" to sanitizeDisplayName(guestName),
                        "guestAvatarId" to guestAvatarId.ifBlank { "avatar_cyber" }.take(32),
                        "memberUids" to listOf(hostUid, uid),
                        "status" to "COUNTDOWN",
                        "startedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(cleanCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeBattleRoom(roomCode: String): Flow<BattleRoomDoc?> = flow {
        val uid = auth.currentUser?.uid ?: run { emit(null); return@flow }
        val cleanCode = roomCode.trim().uppercase(Locale.US)
        val path = "battleRooms/$cleanCode"
        emitAll(
            db.collection("battleRooms").document(cleanCode)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) snap.toObject(BattleRoomDoc::class.java, estimate) else null
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun markBattleRoomActive(roomCode: String): Result<Unit> {
        val cleanCode = roomCode.trim().uppercase(Locale.US)
        val path = "battleRooms/$cleanCode"
        return try {
            requireUserId()
            db.collection("battleRooms").document(cleanCode).update(
                mapOf(
                    "status" to "ACTIVE",
                    "startedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitBattleWord(
        roomCode: String,
        asHost: Boolean,
        word: String,
        wordPoints: Int,
        updatedWordList: List<String>,
        newTotalScore: Int
    ): Result<Unit> {
        val cleanCode = roomCode.trim().uppercase(Locale.US)
        val path = "battleRooms/$cleanCode"
        return try {
            requireUserId()
            val clampedDelta = wordPoints.coerceIn(0, ScoringEngine.MAX_SINGLE_WORD_SCORE)
            val safeList = updatedWordList.distinct().take(120)
            val safeScore = newTotalScore.coerceIn(0, 25000).toLong()
            val updates = if (asHost) {
                mapOf(
                    "hostScore" to safeScore,
                    "hostWords" to safeList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            } else {
                mapOf(
                    "guestScore" to safeScore,
                    "guestWords" to safeList,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            }
            if (clampedDelta >= 0 && word.length >= 3) {
                db.collection("battleRooms").document(cleanCode).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun finishBattleRoom(roomCode: String, winnerUid: String?): Result<Unit> {
        val cleanCode = roomCode.trim().uppercase(Locale.US)
        val path = "battleRooms/$cleanCode"
        return try {
            requireUserId()
            val payload = buildMap<String, Any> {
                put("status", "FINISHED")
                if (!winnerUid.isNullOrBlank()) put("winnerUid", winnerUid)
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("battleRooms").document(cleanCode).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelWaitingRoom(roomCode: String): Result<Unit> {
        val cleanCode = roomCode.trim().uppercase(Locale.US)
        val path = "battleRooms/$cleanCode"
        return try {
            requireUserId()
            db.collection("battleRooms").document(cleanCode).update(
                mapOf(
                    "status" to "CANCELLED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // CUSTOM TOURNAMENTS
    // -------------------------------------------------------------------------

    suspend fun createTournament(
        code: String,
        title: String,
        hostName: String,
        letters: String,
        durationSec: Int,
        isPublic: Boolean
    ): Result<String> {
        val cleanCode = code.trim().uppercase(Locale.US)
        val cleanTitle = title.trim().take(40)
        if (cleanTitle.length < 2) {
            return Result.failure(IllegalArgumentException("Tournament title must be at least 2 characters."))
        }
        val path = "tournaments/$cleanCode"
        return try {
            val uid = requireUserId()
            db.collection("tournaments").document(cleanCode).set(
                mapOf(
                    "code" to cleanCode,
                    "title" to cleanTitle,
                    "hostUid" to uid,
                    "hostName" to sanitizeDisplayName(hostName),
                    "letters" to letters.uppercase(Locale.US).take(10),
                    "durationSec" to durationSec.coerceIn(30, 180).toLong(),
                    "visibility" to if (isPublic) "PUBLIC" else "PRIVATE",
                    "status" to "OPEN",
                    "memberUids" to listOf(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(cleanCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinTournamentByCode(code: String): Result<TournamentDoc> {
        val cleanCode = code.trim().uppercase(Locale.US)
        if (!cleanCode.matches(Regex("^[A-Z0-9]{6,8}$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character tournament code."))
        }
        val path = "tournaments/$cleanCode"
        return try {
            val uid = requireUserId()
            val ref = db.collection("tournaments").document(cleanCode)
            val snap = ref.get().await()
            if (!snap.exists()) return Result.failure(IllegalStateException("Tournament $cleanCode not found."))
            val doc = snap.toObject(TournamentDoc::class.java, estimate)
                ?: return Result.failure(IllegalStateException("Invalid tournament record."))
            if (uid !in doc.memberUids) {
                if (doc.status != "OPEN") return Result.failure(IllegalStateException("This tournament is closed."))
                if (doc.memberUids.size >= 32) return Result.failure(IllegalStateException("Tournament is full (32 players)."))
                ref.update(
                    mapOf(
                        "memberUids" to (doc.memberUids + uid),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(doc.copy(memberUids = (doc.memberUids + uid).distinct()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeMyTournaments(uid: String): Flow<List<TournamentDoc>> = flow {
        if (uid.isBlank() || auth.currentUser?.uid != uid) {
            emit(emptyList())
            return@flow
        }
        val path = "tournaments"
        emitAll(
            db.collection("tournaments")
                .whereArrayContains("memberUids", uid)
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentDoc::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePublicTournaments(): Flow<List<TournamentDoc>> = flow {
        val uid = auth.currentUser?.uid ?: run { emit(emptyList()); return@flow }
        val path = "tournaments"
        emitAll(
            db.collection("tournaments")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(30)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentDoc::class.java, estimate)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeTournamentEntries(code: String): Flow<List<TournamentEntryDoc>> = flow {
        val uid = auth.currentUser?.uid ?: run { emit(emptyList()); return@flow }
        val cleanCode = code.trim().uppercase(Locale.US)
        val path = "tournaments/$cleanCode/entries"
        emitAll(
            db.collection("tournaments").document(cleanCode).collection("entries")
                .whereEqualTo("tournamentCode", cleanCode)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(TournamentEntryDoc::class.java, estimate)
                        .sortedByDescending { it.score }
                }
                .catch { error ->
                    val fsErr = unwrapFirestoreError(error)
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun submitTournamentScore(
        code: String,
        displayName: String,
        avatarId: String,
        score: Int,
        wordsFound: Int,
        bestWord: String
    ): Result<Unit> {
        val cleanCode = code.trim().uppercase(Locale.US)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "tournaments/$cleanCode/entries/$uid"
        return try {
            val ref = db.collection("tournaments").document(cleanCode).collection("entries").document(uid)
            val snap = ref.get().await()
            val safeScore = score.coerceIn(0, 25000).toLong()
            if (snap.exists()) {
                val prev = (snap.data?.get("score") as? Number)?.toLong() ?: 0L
                if (safeScore >= prev) {
                    ref.update(
                        mapOf(
                            "displayName" to sanitizeDisplayName(displayName),
                            "avatarId" to avatarId.ifBlank { "avatar_cyber" }.take(32),
                            "score" to safeScore,
                            "wordsFound" to wordsFound.coerceIn(0, 200).toLong(),
                            "bestWord" to bestWord.take(24),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                ref.set(
                    mapOf(
                        "tournamentCode" to cleanCode,
                        "userId" to uid,
                        "displayName" to sanitizeDisplayName(displayName),
                        "avatarId" to avatarId.ifBlank { "avatar_cyber" }.take(32),
                        "score" to safeScore,
                        "wordsFound" to wordsFound.coerceIn(0, 200).toLong(),
                        "bestWord" to bestWord.take(24),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun closeTournament(code: String): Result<Unit> {
        val cleanCode = code.trim().uppercase(Locale.US)
        val path = "tournaments/$cleanCode"
        return try {
            requireUserId()
            db.collection("tournaments").document(cleanCode).update(
                mapOf(
                    "status" to "CLOSED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
