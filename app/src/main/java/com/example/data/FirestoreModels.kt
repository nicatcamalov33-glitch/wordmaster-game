package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val avatarId: String = "avatar_cyber",
    val totalPoints: Long = 0L,
    val xp: Long = 0L,
    val level: Long = 1L,
    val rankRating: Long = 1000L,
    val gamesPlayed: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    val dailyStreak: Long = 0L,
    val longestStreak: Long = 0L,
    val lastDailyDate: String = "",
    val bestWordChallenge: Long = 0L,
    val bestWordDetective: Long = 0L,
    val bestWordMaster: Long = 0L,
    val bestSpeedBattle: Long = 0L,
    val bestDailyChallenge: Long = 0L,
    val totalWordsFound: Long = 0L,
    val rareWordsFound: Long = 0L,
    val bestWord: String = "",
    val words3Count: Long = 0L,
    val words4Count: Long = 0L,
    val words5Count: Long = 0L,
    val words6Count: Long = 0L,
    val words7PlusCount: Long = 0L,
    val unlockedAchievements: List<String> = emptyList(),
    val unlockedEntitlements: List<String> = emptyList(),
    val activeThemeId: String = "cyber_neon",
    val detectiveLevel: Long = 1L,
    val crosswordSolvedIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlayerRankingDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val avatarId: String = "avatar_cyber",
    val rankRating: Long = 1000L,
    val totalPoints: Long = 0L,
    val level: Long = 1L,
    val wins: Long = 0L,
    val dailyStreak: Long = 0L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val mode: String = "WORD_CHALLENGE",
    val score: Long = 0L,
    val opponentName: String = "",
    val opponentScore: Long = 0L,
    val outcome: String = "SOLO",
    val botMatch: Boolean = false,
    val wordsFoundCount: Long = 0L,
    val bestWord: String = "",
    val durationSec: Long = 60L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BattleRoomDoc(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val visibility: String = "PUBLIC",
    val status: String = "WAITING",
    val hostUid: String = "",
    val hostName: String = "Host",
    val hostAvatarId: String = "avatar_cyber",
    val hostScore: Long = 0L,
    val hostWords: List<String> = emptyList(),
    val guestUid: String? = null,
    val guestName: String? = null,
    val guestAvatarId: String? = null,
    val guestScore: Long = 0L,
    val guestWords: List<String> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val letters: String = "STARLING",
    val durationSec: Long = 60L,
    val winnerUid: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val startedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val displayName: String = "Player",
    val avatarId: String = "avatar_cyber",
    val score: Long = 0L,
    val wordsFound: Long = 0L,
    val bestWord: String = "",
    val elapsedSec: Long = 60L,
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentDoc(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val hostUid: String = "",
    val hostName: String = "Host",
    val letters: String = "STARLING",
    val durationSec: Long = 90L,
    val visibility: String = "PUBLIC",
    val status: String = "OPEN",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TournamentEntryDoc(
    @DocumentId val id: String = "",
    val tournamentCode: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val avatarId: String = "avatar_cyber",
    val score: Long = 0L,
    val wordsFound: Long = 0L,
    val bestWord: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
