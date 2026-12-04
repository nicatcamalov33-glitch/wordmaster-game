package com.example.ui

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.AudioSynthEngine
import com.example.data.BattleRoomDoc
import com.example.data.BillingRepository
import com.example.data.DailyEntryDoc
import com.example.data.MatchRecordDoc
import com.example.data.PlayerRankingDoc
import com.example.data.PreferencesStore
import com.example.data.PreviewStoreBillingRepository
import com.example.data.TournamentDoc
import com.example.data.TournamentEntryDoc
import com.example.data.UiState
import com.example.data.UserProfileDoc
import com.example.data.WordMasterRepository
import com.example.data.friendlyFirestoreMessage
import com.example.data.unwrapFirestoreError
import com.example.domain.AudioPreferences
import com.example.domain.DictionaryEngine
import com.example.domain.GameSessionResult
import com.example.domain.InputStyle
import com.example.domain.StoreSkus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * UID-scoped ViewModel managing authenticated cloud profile, leaderboards,
 * multiplayer repository actions, tournaments, audio preferences, and storefront entitlements.
 */
class AppViewModel(
    val userId: String,
    appContext: Context,
    val repository: WordMasterRepository,
    val preferencesStore: PreferencesStore,
    val dictionary: DictionaryEngine,
    val audio: AudioSynthEngine
) : ViewModel() {

    val billingRepository: BillingRepository = PreviewStoreBillingRepository(
        preferencesStore = preferencesStore,
        syncToCloud = { ids -> repository.updateUnlockedEntitlements(ids) }
    )

    val todayDateKey: String = DictionaryEngine.todayUtcDateKey()

    private val _dictionaryReady = MutableStateFlow(dictionary.isLoaded)
    val dictionaryReady: StateFlow<Boolean> = _dictionaryReady.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _activeWaitingRoomCode = MutableStateFlow<String?>(null)

    val audioPrefs: StateFlow<AudioPreferences> = preferencesStore.audioPreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, AudioPreferences())

    val profileState: StateFlow<UiState<UserProfileDoc>> = repository.observeUserProfile(userId)
        .map<UserProfileDoc?, UiState<UserProfileDoc>> { doc ->
            if (doc != null) UiState.Success(doc) else UiState.Loading
        }
        .catch { error ->
            val fsErr = unwrapFirestoreError(error)
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load profile.")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val currentProfile: UserProfileDoc
        get() = (profileState.value as? UiState.Success)?.data ?: UserProfileDoc(
            id = userId,
            userId = userId,
            displayName = "WordPlayer",
            avatarId = "avatar_cyber",
            level = 1L,
            rankRating = 1000L
        )

    val matchHistoryState: StateFlow<UiState<List<MatchRecordDoc>>> =
        repository.observeMatchHistory(userId)
            .map<List<MatchRecordDoc>, UiState<List<MatchRecordDoc>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load match history.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val globalRankingsState: StateFlow<UiState<List<PlayerRankingDoc>>> =
        repository.observeGlobalRankings()
            .map<List<PlayerRankingDoc>, UiState<List<PlayerRankingDoc>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load global rankings.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val dailyLeaderboardState: StateFlow<UiState<List<DailyEntryDoc>>> =
        repository.observeDailyLeaderboard(todayDateKey)
            .map<List<DailyEntryDoc>, UiState<List<DailyEntryDoc>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load daily leaderboard.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myTournamentsState: StateFlow<UiState<List<TournamentDoc>>> =
        repository.observeMyTournaments(userId)
            .map<List<TournamentDoc>, UiState<List<TournamentDoc>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load your tournaments.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicTournamentsState: StateFlow<UiState<List<TournamentDoc>>> =
        repository.observePublicTournaments()
            .map<List<TournamentDoc>, UiState<List<TournamentDoc>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load open tournaments.")))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val entitlements: StateFlow<Set<String>> = combine(
        billingRepository.observeLocalEntitlements(),
        profileState
    ) { local, pState ->
        val cloud = (pState as? UiState.Success)?.data?.unlockedEntitlements?.toSet() ?: emptySet()
        local + cloud
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val activeThemeId: StateFlow<String> = combine(
        preferencesStore.activeThemeId,
        profileState
    ) { localTheme, pState ->
        val cloudTheme = (pState as? UiState.Success)?.data?.activeThemeId
        if (!cloudTheme.isNullOrBlank() && localTheme == "cyber_neon" && cloudTheme != "cyber_neon") {
            cloudTheme
        } else {
            localTheme
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "cyber_neon")

    init {
        viewModelScope.launch {
            dictionary.load(appContext)
            _dictionaryReady.value = true
        }
        viewModelScope.launch {
            val res = repository.ensureUserProfile()
            if (res.isFailure) {
                _bannerMessage.value = friendlyFirestoreMessage(
                    res.exceptionOrNull() ?: Exception("Sync issue"),
                    "Could not initialize cloud profile."
                )
            }
        }
        viewModelScope.launch {
            audioPrefs.collect { prefs ->
                audio.updateSettings(musicMuted = prefs.musicMuted, sfxMuted = prefs.sfxMuted)
            }
        }
    }

    fun isUnlocked(sku: String): Boolean = billingRepository.isProductUnlocked(sku, entitlements.value)

    fun hasRareLexicon(): Boolean = isUnlocked(StoreSkus.PACK_RARE_LEXICON)

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun showBanner(message: String) {
        _bannerMessage.value = message
    }

    fun retryProfileInit() {
        viewModelScope.launch {
            val res = repository.ensureUserProfile()
            if (res.isFailure) {
                _bannerMessage.value = friendlyFirestoreMessage(
                    res.exceptionOrNull() ?: Exception("Sync failed"),
                    "Failed to reconnect to cloud profile."
                )
            } else {
                _bannerMessage.value = null
            }
        }
    }

    fun toggleMusicMute() {
        viewModelScope.launch {
            preferencesStore.setMusicMuted(!audioPrefs.value.musicMuted)
        }
    }

    fun toggleSfxMute() {
        viewModelScope.launch {
            preferencesStore.setSfxMuted(!audioPrefs.value.sfxMuted)
        }
    }

    fun toggleHaptics() {
        viewModelScope.launch {
            preferencesStore.setHapticsEnabled(!audioPrefs.value.hapticsEnabled)
        }
    }

    fun setPreferredInput(style: InputStyle) {
        viewModelScope.launch {
            preferencesStore.setPreferredInput(style)
        }
    }

    fun setCustomAvatarUri(uri: String?) {
        viewModelScope.launch {
            preferencesStore.setCustomAvatarUri(uri)
        }
    }

    fun updateProfileIdentity(displayName: String, avatarId: String, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val res = repository.updateProfileIdentity(displayName, avatarId)
            if (res.isSuccess) {
                _bannerMessage.value = "Profile updated!"
                onDone(true)
            } else {
                _bannerMessage.value = friendlyFirestoreMessage(
                    res.exceptionOrNull() ?: Exception(),
                    "Could not update profile."
                )
                onDone(false)
            }
        }
    }

    fun unlockStoreProduct(productId: String) {
        viewModelScope.launch {
            val res = billingRepository.unlockPreviewProduct(productId, entitlements.value)
            if (res.isSuccess) {
                audio.playVictory()
                _bannerMessage.value = "Preview unlocked! Content is ready to use."
            } else {
                _bannerMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Unlock failed."
            }
        }
    }

    fun resetPreviewUnlocks() {
        viewModelScope.launch {
            billingRepository.resetPreviewEntitlements()
            repository.updateActiveTheme("cyber_neon")
            _bannerMessage.value = "Preview entitlements reset."
        }
    }

    fun applyTheme(themeId: String) {
        if (themeId != "cyber_neon" && !isUnlocked(themeId)) {
            _bannerMessage.value = "Unlock this theme in the Pro Store first."
            return
        }
        viewModelScope.launch {
            preferencesStore.setActiveThemeId(themeId)
            repository.updateActiveTheme(themeId)
            audio.playTileTap()
            _bannerMessage.value = "Theme applied!"
        }
    }

    suspend fun recordSession(
        result: GameSessionResult,
        maxCombo: Int = 1
    ): Result<WordMasterRepository.RecordedSessionSummary> {
        val profile = currentProfile
        val res = repository.recordGameSession(profile, result, maxCombo)
        if (res.isFailure) {
            _bannerMessage.value = friendlyFirestoreMessage(
                res.exceptionOrNull() ?: Exception(),
                "Saved locally — cloud sync hit an error."
            )
        }
        return res
    }

    // Multiplayer & Tournament helpers
    fun setTrackedWaitingRoom(code: String?) {
        _activeWaitingRoomCode.value = code
    }

    suspend fun cleanupBeforeSignOut() {
        val waiting = _activeWaitingRoomCode.value
        if (!waiting.isNullOrBlank()) {
            repository.cancelWaitingRoom(waiting)
            _activeWaitingRoomCode.value = null
        }
    }

    fun observeBattleRoom(code: String): Flow<UiState<BattleRoomDoc?>> =
        repository.observeBattleRoom(code)
            .map<BattleRoomDoc?, UiState<BattleRoomDoc?>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Lost connection to battle room.")))
            }

    fun observeTournamentEntries(code: String): Flow<UiState<List<TournamentEntryDoc>>> =
        repository.observeTournamentEntries(code)
            .map<List<TournamentEntryDoc>, UiState<List<TournamentEntryDoc>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = unwrapFirestoreError(error)
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error(friendlyFirestoreMessage(error, "Unable to load standings.")))
            }
}
