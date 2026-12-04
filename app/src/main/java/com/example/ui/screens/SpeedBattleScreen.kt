package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.BattleRoomDoc
import com.example.data.MatchRecordDoc
import com.example.data.UiState
import com.example.data.UserProfileDoc
import com.example.data.WordMasterRepository
import com.example.domain.AudioPreferences
import com.example.domain.BotDifficulty
import com.example.domain.GameMode
import com.example.domain.GameSessionResult
import com.example.domain.MatchOutcome
import com.example.domain.ScoringEngine
import com.example.domain.SolvedWordEntry
import com.example.ui.AppViewModel
import com.example.ui.components.AudioQuickControls
import com.example.ui.components.AvatarBadge
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.RadarPulseIndicator
import com.example.ui.components.StatMiniTile
import com.example.ui.components.TagPill
import com.example.ui.components.WordInputDeck
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WordMasterThemeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private sealed interface BattleSessionMode {
    data object Lobby : BattleSessionMode
    data class OnlineRoom(val roomCode: String) : BattleSessionMode
    data class PracticeBot(val difficulty: BotDifficulty, val sessionId: Int) : BattleSessionMode
}

@Composable
fun SpeedBattleScreen(
    viewModel: AppViewModel,
    profile: UserProfileDoc,
    audioPrefs: AudioPreferences,
    isWideScreen: Boolean,
    showBackButton: Boolean = false,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var session by remember { mutableStateOf<BattleSessionMode>(BattleSessionMode.Lobby) }
    val matchHistoryState by viewModel.matchHistoryState.collectAsStateWithLifecycle()
    val battleHistory = remember(matchHistoryState) {
        (matchHistoryState as? UiState.Success)?.data
            ?.filter { it.mode == GameMode.SPEED_BATTLE.firestoreValue }
            ?.take(6) ?: emptyList()
    }

    if (session !is BattleSessionMode.Lobby) {
        BackHandler {
            val activeOnline = session as? BattleSessionMode.OnlineRoom
            if (activeOnline != null) {
                viewModel.setTrackedWaitingRoom(null)
            }
            session = BattleSessionMode.Lobby
        }
    } else if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    when (val current = session) {
        BattleSessionMode.Lobby -> {
            SpeedBattleLobby(
                viewModel = viewModel,
                profile = profile,
                audioPrefs = audioPrefs,
                battleHistory = battleHistory,
                isWideScreen = isWideScreen,
                showBackButton = showBackButton,
                onBack = onBack,
                onEnterOnlineRoom = { code -> session = BattleSessionMode.OnlineRoom(code) },
                onStartPracticeBot = { diff ->
                    session = BattleSessionMode.PracticeBot(diff, Random.nextInt(1, 999999))
                },
                modifier = modifier
            )
        }

        is BattleSessionMode.OnlineRoom -> {
            OnlineSpeedBattleArena(
                roomCode = current.roomCode,
                viewModel = viewModel,
                profile = profile,
                audioPrefs = audioPrefs,
                isWideScreen = isWideScreen,
                onSwitchToBot = { diff ->
                    session = BattleSessionMode.PracticeBot(diff, Random.nextInt(1, 999999))
                },
                onExitToLobby = { session = BattleSessionMode.Lobby },
                modifier = modifier
            )
        }

        is BattleSessionMode.PracticeBot -> {
            PracticeBotSpeedBattleArena(
                difficulty = current.difficulty,
                sessionId = current.sessionId,
                viewModel = viewModel,
                profile = profile,
                audioPrefs = audioPrefs,
                isWideScreen = isWideScreen,
                onRematch = {
                    session = BattleSessionMode.PracticeBot(current.difficulty, current.sessionId + 1)
                },
                onExitToLobby = { session = BattleSessionMode.Lobby },
                modifier = modifier
            )
        }
    }
}

@Composable
private fun SpeedBattleLobby(
    viewModel: AppViewModel,
    profile: UserProfileDoc,
    audioPrefs: AudioPreferences,
    battleHistory: List<MatchRecordDoc>,
    isWideScreen: Boolean,
    showBackButton: Boolean,
    onBack: (() -> Unit)?,
    onEnterOnlineRoom: (String) -> Unit,
    onStartPracticeBot: (BotDifficulty) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val scope = rememberCoroutineScope()

    var inviteCode by remember { mutableStateOf("") }
    var selectedDuration by remember { mutableIntStateOf(60) }
    var selectedBotDiff by remember { mutableStateOf(BotDifficulty.SHARP) }
    var busyLabel by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 920.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showBackButton && onBack != null) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("battle_back_button")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                            }
                        }
                        Column {
                            Text(
                                text = stringResource(R.string.mode_speed_battle),
                                style = MaterialTheme.typography.headlineMedium,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "ELO ${profile.rankRating} • ${profile.wins}W-${profile.losses}L-${profile.draws}D",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = scheme.secondary
                            )
                        }
                    }
                    AudioQuickControls(
                        musicMuted = audioPrefs.musicMuted,
                        sfxMuted = audioPrefs.sfxMuted,
                        onToggleMusic = viewModel::toggleMusicMute,
                        onToggleSfx = viewModel::toggleSfxMute
                    )
                }
            }

            // Duration selector
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Match Duration", style = MaterialTheme.typography.labelLarge, color = scheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60, 90, 120).forEach { sec ->
                            val selected = selectedDuration == sec
                            Surface(
                                onClick = { selectedDuration = sec },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) scheme.secondary.copy(alpha = 0.24f) else scheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, if (selected) scheme.secondary else scheme.outline),
                                modifier = Modifier.height(36.dp).testTag("battle_dur_$sec")
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${sec}s",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (selected) scheme.secondary else scheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (errorMsg != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = scheme.errorContainer.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMsg.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Live Online Multiplayer Card
            item {
                GlassCard(
                    strong = true,
                    accentBrush = Brush.linearGradient(listOf(scheme.primary, scheme.secondary)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TagPill(text = "LIVE 1V1 • REAL-TIME", color = scheme.primary)
                            TagPill(text = "FIRST +20 BONUS", color = ext.success)
                        }
                        Text(
                            text = "Compete Head-to-Head",
                            style = MaterialTheme.typography.headlineSmall,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Both players share identical letters. Be the first to discover each valid word for +20 speed bonus points and live ELO ranking changes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )

                        if (busyLabel != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(busyLabel.orEmpty(), style = MaterialTheme.typography.bodyMedium)
                            }
                        } else {
                            if (isWideScreen) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    NeonGradientButton(
                                        text = stringResource(R.string.battle_quick_match),
                                        icon = Icons.Filled.Public,
                                        onClick = {
                                            errorMsg = null
                                            busyLabel = "Searching open rooms…"
                                            scope.launch {
                                                val code = viewModel.dictionary.generateRoomCode()
                                                val rack = viewModel.dictionary.generateSolvableRack()
                                                val res = viewModel.repository.findOrCreatePublicBattleRoom(
                                                    fallbackCode = code,
                                                    fallbackLetters = rack,
                                                    durationSec = selectedDuration,
                                                    playerName = profile.displayName,
                                                    playerAvatarId = profile.avatarId
                                                )
                                                busyLabel = null
                                                res.onSuccess { onEnterOnlineRoom(it) }
                                                    .onFailure { errorMsg = it.localizedMessage ?: "Matchmaking failed." }
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        testTag = "battle_quick_match_button"
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            errorMsg = null
                                            busyLabel = "Creating private room…"
                                            scope.launch {
                                                val code = viewModel.dictionary.generateRoomCode()
                                                val rack = viewModel.dictionary.generateSolvableRack()
                                                val res = viewModel.repository.createBattleRoom(
                                                    roomCode = code,
                                                    isPublic = false,
                                                    letters = rack,
                                                    durationSec = selectedDuration,
                                                    hostName = profile.displayName,
                                                    hostAvatarId = profile.avatarId
                                                )
                                                busyLabel = null
                                                res.onSuccess { onEnterOnlineRoom(it) }
                                                    .onFailure { errorMsg = it.localizedMessage ?: "Could not create room." }
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier.weight(1f).height(52.dp).testTag("battle_create_private_button")
                                    ) {
                                        Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(stringResource(R.string.battle_create_private))
                                    }
                                }
                            } else {
                                NeonGradientButton(
                                    text = stringResource(R.string.battle_quick_match),
                                    icon = Icons.Filled.Public,
                                    onClick = {
                                        errorMsg = null
                                        busyLabel = "Searching open rooms…"
                                        scope.launch {
                                            val code = viewModel.dictionary.generateRoomCode()
                                            val rack = viewModel.dictionary.generateSolvableRack()
                                            val res = viewModel.repository.findOrCreatePublicBattleRoom(
                                                fallbackCode = code,
                                                fallbackLetters = rack,
                                                durationSec = selectedDuration,
                                                playerName = profile.displayName,
                                                playerAvatarId = profile.avatarId
                                            )
                                            busyLabel = null
                                            res.onSuccess { onEnterOnlineRoom(it) }
                                                .onFailure { errorMsg = it.localizedMessage ?: "Matchmaking failed." }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "battle_quick_match_button"
                                )
                                OutlinedButton(
                                    onClick = {
                                        errorMsg = null
                                        busyLabel = "Creating private room…"
                                        scope.launch {
                                            val code = viewModel.dictionary.generateRoomCode()
                                            val rack = viewModel.dictionary.generateSolvableRack()
                                            val res = viewModel.repository.createBattleRoom(
                                                roomCode = code,
                                                isPublic = false,
                                                letters = rack,
                                                durationSec = selectedDuration,
                                                hostName = profile.displayName,
                                                hostAvatarId = profile.avatarId
                                            )
                                            busyLabel = null
                                            res.onSuccess { onEnterOnlineRoom(it) }
                                                .onFailure { errorMsg = it.localizedMessage ?: "Could not create room." }
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("battle_create_private_button")
                                ) {
                                    Icon(Icons.Filled.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.battle_create_private))
                                }
                            }
                        }

                        // Join by 6-char invite code row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = inviteCode,
                                onValueChange = { raw ->
                                    inviteCode = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(8)
                                },
                                label = { Text("Invite code (e.g. K7M4PX)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("battle_invite_code_input")
                            )
                            Surface(
                                onClick = {
                                    if (inviteCode.length < 6) {
                                        errorMsg = "Enter a 6-character room code."
                                        return@Surface
                                    }
                                    errorMsg = null
                                    busyLabel = "Joining $inviteCode…"
                                    scope.launch {
                                        val res = viewModel.repository.joinBattleRoomByCode(
                                            roomCode = inviteCode,
                                            guestName = profile.displayName,
                                            guestAvatarId = profile.avatarId
                                        )
                                        busyLabel = null
                                        res.onSuccess { onEnterOnlineRoom(it) }
                                            .onFailure { errorMsg = it.localizedMessage ?: "Could not join room." }
                                    }
                                },
                                enabled = busyLabel == null && inviteCode.length >= 6,
                                shape = RoundedCornerShape(14.dp),
                                color = if (inviteCode.length >= 6) scheme.secondary else scheme.surfaceContainerHigh,
                                modifier = Modifier.height(54.dp).testTag("battle_join_code_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.Login,
                                        contentDescription = "Join room",
                                        tint = if (inviteCode.length >= 6) Color.White else ext.textMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        "Join",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (inviteCode.length >= 6) Color.White else ext.textMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Clearly Labeled Practice Bot Card
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    accentBrush = Brush.linearGradient(listOf(ext.warning.copy(alpha = 0.7f), scheme.secondary.copy(alpha = 0.3f)))
                ) {
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.SmartToy, contentDescription = null, tint = ext.warning)
                                Text("Instant Practice Bot", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                            }
                            TagPill(text = stringResource(R.string.battle_bot_badge), color = ext.warning)
                        }
                        Text(
                            text = "No opponent waiting? Duel our clearly labeled Practice Bot immediately on a shared rack to sharpen your speed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BotDifficulty.entries.forEach { diff ->
                                val selected = selectedBotDiff == diff
                                Surface(
                                    onClick = { selectedBotDiff = diff },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) ext.warning.copy(alpha = 0.22f) else scheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, if (selected) ext.warning else scheme.outline),
                                    modifier = Modifier.weight(1f).height(46.dp).testTag("bot_diff_${diff.name.lowercase()}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                        Text(
                                            text = diff.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) ext.warning else scheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = selectedBotDiff.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                        OutlinedButton(
                            onClick = { onStartPracticeBot(selectedBotDiff) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, ext.warning),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("battle_start_bot_button")
                        ) {
                            Icon(Icons.Filled.Bolt, contentDescription = null, tint = ext.warning, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Start vs ${selectedBotDiff.label} Bot",
                                color = ext.warning,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // Recent Speed Battle History Strip
            if (battleHistory.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recent Duels", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                        battleHistory.forEach { record ->
                            val outcomeColor = when (record.outcome) {
                                "WIN" -> ext.success
                                "LOSS" -> scheme.error
                                else -> ext.warning
                            }
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = "vs ${record.opponentName.ifBlank { "Opponent" }}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = scheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (record.botMatch) {
                                                TagPill("BOT", ext.warning)
                                            }
                                        }
                                        Text(
                                            text = "${record.wordsFoundCount} words • Best: ${record.bestWord.ifBlank { "—" }}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.textMuted
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Text(
                                            text = "${record.score} - ${record.opponentScore}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = scheme.onSurface
                                        )
                                        TagPill(record.outcome, outcomeColor)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun OnlineSpeedBattleArena(
    roomCode: String,
    viewModel: AppViewModel,
    profile: UserProfileDoc,
    audioPrefs: AudioPreferences,
    isWideScreen: Boolean,
    onSwitchToBot: (BotDifficulty) -> Unit,
    onExitToLobby: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors

    val roomFlow = remember(roomCode) { viewModel.observeBattleRoom(roomCode) }
    val roomState by roomFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val room = (roomState as? UiState.Success)?.data

    // Track waiting room so sign-out cleans it up properly
    LaunchedEffect(room?.status, roomCode) {
        if (room?.status == "WAITING" && room.hostUid == viewModel.userId) {
            viewModel.setTrackedWaitingRoom(roomCode)
        } else {
            viewModel.setTrackedWaitingRoom(null)
        }
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.setTrackedWaitingRoom(null) }
    }

    var letters by remember(room?.letters) { mutableStateOf((room?.letters ?: "STARLING").toList()) }
    var selectedIndices by remember { mutableStateOf<List<Int>>(emptyList()) }
    var inputStyle by remember(audioPrefs.preferredInput) { mutableStateOf(audioPrefs.preferredInput) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var feedbackError by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var lastSubmitMs by remember { mutableLongStateOf(0L) }
    val localSolved = remember(roomCode) { mutableStateListOf<SolvedWordEntry>() }
    var countdownSec by remember { mutableIntStateOf(3) }
    var secondsLeft by remember(room?.durationSec) { mutableIntStateOf((room?.durationSec ?: 60L).toInt()) }
    var recordedSummary by remember { mutableStateOf<WordMasterRepository.RecordedSessionSummary?>(null) }
    var didRecord by remember(roomCode) { mutableStateOf(false) }
    var confettiKey by remember { mutableIntStateOf(0) }

    val isHost = room?.hostUid == viewModel.userId

    // Countdown transition when opponent joins
    LaunchedEffect(room?.status) {
        if (room?.status == "COUNTDOWN") {
            for (s in listOf(3, 2, 1)) {
                countdownSec = s
                viewModel.audio.playCountdownTick(false)
                delay(760L)
            }
            countdownSec = 0
            viewModel.audio.playCountdownTick(true)
            delay(360L)
            if (isHost) {
                viewModel.repository.markBattleRoomActive(roomCode)
            }
        }
    }

    // Active room timer
    LaunchedEffect(room?.status, room?.startedAt) {
        if (room?.status == "ACTIVE") {
            val dur = room.durationSec.toInt().coerceIn(30, 180)
            val startMs = room.startedAt?.toDate()?.time ?: System.currentTimeMillis()
            while (true) {
                val elapsed = ((System.currentTimeMillis() - startMs) / 1000L).toInt().coerceAtLeast(0)
                val rem = (dur - elapsed).coerceAtLeast(0)
                secondsLeft = rem
                if (rem in 1..5) viewModel.audio.playCountdownTick(false)
                if (rem <= 0) {
                    val winner = when {
                        room.hostScore > room.guestScore -> room.hostUid
                        room.guestScore > room.hostScore -> room.guestUid
                        else -> null
                    }
                    viewModel.repository.finishBattleRoom(roomCode, winner)
                    break
                }
                delay(1000L)
            }
        }
    }

    // Record session when FINISHED
    LaunchedEffect(room?.status) {
        if (room?.status == "FINISHED" && !didRecord) {
            didRecord = true
            val myScore = if (isHost) room.hostScore.toInt() else room.guestScore.toInt()
            val oppScore = if (isHost) room.guestScore.toInt() else room.hostScore.toInt()
            val oppName = if (isHost) (room.guestName ?: "Opponent") else room.hostName
            val outcome = when {
                myScore > oppScore -> MatchOutcome.WIN
                myScore < oppScore -> MatchOutcome.LOSS
                else -> MatchOutcome.DRAW
            }
            if (outcome == MatchOutcome.WIN) {
                confettiKey++
                viewModel.audio.playVictory()
            }
            val res = viewModel.recordSession(
                result = GameSessionResult(
                    mode = GameMode.SPEED_BATTLE,
                    score = myScore,
                    wordsFound = localSolved.toList(),
                    durationSec = room.durationSec.toInt(),
                    outcome = outcome,
                    opponentName = oppName,
                    opponentScore = oppScore,
                    botMatch = false
                ),
                maxCombo = maxCombo.coerceAtLeast(1)
            )
            recordedSummary = res.getOrNull()
        }
    }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1750L)
            feedback = null
        }
    }

    fun submitOnlineWord() {
        val currentRoom = room ?: return
        if (currentRoom.status != "ACTIVE") return
        val word = selectedIndices.mapNotNull { letters.getOrNull(it) }.joinToString("").uppercase()
        selectedIndices = emptyList()
        if (word.length < 3) {
            feedback = "At least 3 letters"
            feedbackError = true
            shakeTrigger++
            viewModel.audio.playWordInvalid()
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastSubmitMs < ScoringEngine.MIN_SUBMISSION_INTERVAL_MS) return

        val myWords = if (isHost) currentRoom.hostWords else currentRoom.guestWords
        val oppWords = if (isHost) currentRoom.guestWords else currentRoom.hostWords
        if (word in myWords) {
            feedback = "$word already submitted"
            feedbackError = true
            combo = 0
            shakeTrigger++
            viewModel.audio.playWordInvalid()
            return
        }
        if (!viewModel.dictionary.canFormWord(word, currentRoom.letters) || !viewModel.dictionary.isValidWord(word)) {
            feedback = "$word is not in dictionary"
            feedbackError = true
            combo = 0
            shakeTrigger++
            viewModel.audio.playWordInvalid()
            return
        }

        val isFirstFinder = word !in oppWords
        val isRare = viewModel.dictionary.isRareWord(word)
        combo++
        if (combo > maxCombo) maxCombo = combo
        val deltaMs = if (lastSubmitMs == 0L) Long.MAX_VALUE else now - lastSubmitMs
        lastSubmitMs = now

        val breakdown = ScoringEngine.scoreWord(
            word = word,
            consecutiveStreak = combo,
            isRareWord = isRare,
            isSpeedBattle = true,
            isFirstFinder = isFirstFinder,
            msSincePreviousWord = deltaMs
        )
        val newList = myWords + word
        val prevScore = if (isHost) currentRoom.hostScore.toInt() else currentRoom.guestScore.toInt()
        val newScore = prevScore + breakdown.totalPoints

        localSolved.add(
            0,
            SolvedWordEntry(
                word = word,
                points = breakdown.totalPoints,
                isRare = breakdown.isRareWord,
                isFirstFinder = isFirstFinder,
                comboStep = combo
            )
        )
        feedback = buildString {
            append("$word +${breakdown.totalPoints}")
            if (isFirstFinder) append(" • FIRST +20")
            if (breakdown.isRareWord) append(" • RARE")
        }
        feedbackError = false
        viewModel.audio.playWordValid(isRare = breakdown.isRareWord, combo = combo)
        if (audioPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        scope.launch {
            viewModel.repository.submitBattleWord(
                roomCode = roomCode,
                asHost = isHost,
                word = word,
                wordPoints = breakdown.totalPoints,
                updatedWordList = newList,
                newTotalScore = newScore
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        when (val st = roomState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    GlassCard(strong = true) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(st.message, color = scheme.error, textAlign = TextAlign.Center)
                            NeonGradientButton("Back to Lobby", onClick = onExitToLobby)
                        }
                    }
                }
            }
            is UiState.Success -> {
                val r = st.data
                if (r == null || r.status == "CANCELLED") {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        GlassCard(strong = true) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Room closed or cancelled.", style = MaterialTheme.typography.titleMedium)
                                NeonGradientButton("Back to Lobby", onClick = onExitToLobby)
                            }
                        }
                    }
                } else if (r.status == "WAITING") {
                    // Waiting Room with shareable code + Copy/Share + Switch to Practice Bot
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        GlassCard(strong = true, modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                TagPill(
                                    text = if (r.visibility == "PUBLIC") "PUBLIC MATCHMAKING" else "PRIVATE ROOM",
                                    color = scheme.primary
                                )
                                RadarPulseIndicator(color = scheme.primary)
                                Text(
                                    text = stringResource(R.string.battle_waiting_opponent),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = scheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = scheme.surfaceContainerLowest,
                                    border = BorderStroke(1.5.dp, scheme.primary)
                                ) {
                                    Text(
                                        text = r.roomCode,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 34.sp,
                                        letterSpacing = 6.sp,
                                        color = scheme.primary,
                                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                                            .testTag("waiting_room_code")
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Room Code", r.roomCode))
                                            viewModel.showBanner("Room code ${r.roomCode} copied!")
                                        },
                                        modifier = Modifier.testTag("copy_room_code_button")
                                    ) {
                                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_copy_code))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val intent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Challenge me in WordMaster Pro Speed Battle! Room code: ${r.roomCode}"
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(intent, "Share Room Code"))
                                        },
                                        modifier = Modifier.testTag("share_room_code_button")
                                    ) {
                                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_share_code))
                                    }
                                }

                                Spacer(Modifier.height(4.dp))
                                NeonGradientButton(
                                    text = "Switch to Practice Bot",
                                    icon = Icons.Filled.SmartToy,
                                    onClick = {
                                        scope.launch {
                                            if (isHost) viewModel.repository.cancelWaitingRoom(roomCode)
                                            viewModel.setTrackedWaitingRoom(null)
                                            onSwitchToBot(BotDifficulty.SHARP)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "waiting_switch_bot_button"
                                )
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            if (isHost) viewModel.repository.cancelWaitingRoom(roomCode)
                                            viewModel.setTrackedWaitingRoom(null)
                                            onExitToLobby()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("cancel_waiting_room_button")
                                ) {
                                    Text(stringResource(R.string.action_cancel))
                                }
                            }
                        }
                    }
                } else if (r.status == "FINISHED") {
                    val myScore = if (isHost) r.hostScore.toInt() else r.guestScore.toInt()
                    val oppScore = if (isHost) r.guestScore.toInt() else r.hostScore.toInt()
                    val oppName = if (isHost) (r.guestName ?: "Opponent") else r.hostName
                    val oppAvatar = if (isHost) (r.guestAvatarId ?: "avatar_nebula") else r.hostAvatarId
                    BattleSummaryCard(
                        myName = profile.displayName,
                        myAvatar = profile.avatarId,
                        myScore = myScore,
                        myWordsCount = (if (isHost) r.hostWords else r.guestWords).size,
                        oppName = oppName,
                        oppAvatar = oppAvatar,
                        oppScore = oppScore,
                        oppWordsCount = (if (isHost) r.guestWords else r.hostWords).size,
                        isBot = false,
                        summary = recordedSummary,
                        onRematch = null,
                        onDone = onExitToLobby
                    )
                    if (myScore > oppScore) {
                        ConfettiCelebrationOverlay(triggerKey = confettiKey)
                    }
                } else {
                    // COUNTDOWN or ACTIVE
                    val myScore = if (isHost) r.hostScore.toInt() else r.guestScore.toInt()
                    val oppScore = if (isHost) r.guestScore.toInt() else r.hostScore.toInt()
                    val oppName = if (isHost) (r.guestName ?: "Opponent") else r.hostName
                    val oppAvatar = if (isHost) (r.guestAvatarId ?: "avatar_nebula") else r.hostAvatarId
                    val oppWords = if (isHost) r.guestWords else r.hostWords

                    LiveBattleBody(
                        title = "Room #${r.roomCode}",
                        isBot = false,
                        secondsLeft = secondsLeft,
                        myName = profile.displayName,
                        myAvatar = profile.avatarId,
                        myScore = myScore,
                        oppName = oppName,
                        oppAvatar = oppAvatar,
                        oppScore = oppScore,
                        oppLatestWord = oppWords.lastOrNull(),
                        localSolved = localSolved,
                        letters = letters,
                        selectedIndices = selectedIndices,
                        inputStyle = inputStyle,
                        feedback = feedback,
                        feedbackError = feedbackError,
                        shakeTrigger = shakeTrigger,
                        enabled = r.status == "ACTIVE",
                        audioPrefs = audioPrefs,
                        onToggleMusic = viewModel::toggleMusicMute,
                        onToggleSfx = viewModel::toggleSfxMute,
                        onSelectIndex = { idx ->
                            if (idx !in selectedIndices) {
                                selectedIndices = selectedIndices + idx
                                viewModel.audio.playTileTap()
                            }
                        },
                        onRemoveLast = {
                            if (selectedIndices.isNotEmpty()) {
                                selectedIndices = selectedIndices.dropLast(1)
                                viewModel.audio.playTileTap()
                            }
                        },
                        onClear = { selectedIndices = emptyList() },
                        onShuffle = {
                            selectedIndices = emptyList()
                            letters = letters.shuffled()
                            viewModel.audio.playTileTap()
                        },
                        onSubmit = ::submitOnlineWord,
                        onToggleInputStyle = {
                            inputStyle = it
                            selectedIndices = emptyList()
                            viewModel.setPreferredInput(it)
                        },
                        onWheelStepAudio = { viewModel.audio.playWheelStep(it) },
                        onExit = onExitToLobby
                    )

                    if (r.status == "COUNTDOWN") {
                        CountdownOverlay(secondsLeft = countdownSec, subtitle = "VS $oppName")
                    }
                }
            }
        }
    }
}

@Composable
private fun PracticeBotSpeedBattleArena(
    difficulty: BotDifficulty,
    sessionId: Int,
    viewModel: AppViewModel,
    profile: UserProfileDoc,
    audioPrefs: AudioPreferences,
    isWideScreen: Boolean,
    onRematch: () -> Unit,
    onExitToLobby: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val durationSec = 60
    val rack = remember(sessionId) { viewModel.dictionary.generateSolvableRack(seed = System.nanoTime() + sessionId) }
    val validPool = remember(rack) { viewModel.dictionary.findAllValidWords(rack) }
    var letters by remember(rack) { mutableStateOf(rack.toList()) }
    var selectedIndices by remember(sessionId) { mutableStateOf<List<Int>>(emptyList()) }
    var inputStyle by remember(audioPrefs.preferredInput) { mutableStateOf(audioPrefs.preferredInput) }

    var phase by remember(sessionId) { mutableStateOf("COUNTDOWN") }
    var countdownSec by remember(sessionId) { mutableIntStateOf(3) }
    var secondsLeft by remember(sessionId) { mutableIntStateOf(durationSec) }

    var myScore by remember(sessionId) { mutableIntStateOf(0) }
    val myWords = remember(sessionId) { mutableStateListOf<SolvedWordEntry>() }
    val myWordSet = remember(sessionId) { mutableSetOf<String>() }

    var botScore by remember(sessionId) { mutableIntStateOf(0) }
    val botWords = remember(sessionId) { mutableStateListOf<String>() }
    var botCombo by remember(sessionId) { mutableIntStateOf(0) }

    var combo by remember(sessionId) { mutableIntStateOf(0) }
    var maxCombo by remember(sessionId) { mutableIntStateOf(0) }
    var lastSubmitMs by remember(sessionId) { mutableLongStateOf(0L) }
    var feedback by remember(sessionId) { mutableStateOf<String?>(null) }
    var feedbackError by remember(sessionId) { mutableStateOf(false) }
    var shakeTrigger by remember(sessionId) { mutableIntStateOf(0) }
    var recordedSummary by remember(sessionId) { mutableStateOf<WordMasterRepository.RecordedSessionSummary?>(null) }
    var confettiKey by remember(sessionId) { mutableIntStateOf(0) }

    val botName = "${difficulty.label} Bot"

    // Countdown
    LaunchedEffect(sessionId) {
        for (s in listOf(3, 2, 1)) {
            countdownSec = s
            viewModel.audio.playCountdownTick(false)
            delay(760L)
        }
        countdownSec = 0
        viewModel.audio.playCountdownTick(true)
        delay(360L)
        phase = "ACTIVE"
    }

    // Match timer
    LaunchedEffect(phase, sessionId) {
        if (phase == "ACTIVE") {
            while (secondsLeft > 0 && phase == "ACTIVE") {
                delay(1000L)
                secondsLeft--
                if (secondsLeft in 1..5) viewModel.audio.playCountdownTick(false)
            }
            if (phase == "ACTIVE") {
                phase = "FINISHED"
                val outcome = when {
                    myScore > botScore -> MatchOutcome.WIN
                    myScore < botScore -> MatchOutcome.LOSS
                    else -> MatchOutcome.DRAW
                }
                if (outcome == MatchOutcome.WIN) {
                    confettiKey++
                    viewModel.audio.playVictory()
                }
                val res = viewModel.recordSession(
                    result = GameSessionResult(
                        mode = GameMode.SPEED_BATTLE,
                        score = myScore,
                        wordsFound = myWords.toList(),
                        durationSec = durationSec,
                        outcome = outcome,
                        opponentName = botName,
                        opponentScore = botScore,
                        botMatch = true
                    ),
                    maxCombo = maxCombo.coerceAtLeast(1)
                )
                recordedSummary = res.getOrNull()
            }
        }
    }

    // Clearly-labeled Practice Bot word discovery loop
    LaunchedEffect(phase, sessionId) {
        if (phase == "ACTIVE" && validPool.isNotEmpty()) {
            val rng = Random(sessionId * 31337L)
            val used = mutableSetOf<String>()
            while (phase == "ACTIVE" && secondsLeft > 0) {
                val wait = rng.nextLong(difficulty.minDelayMs, difficulty.maxDelayMs)
                delay(wait)
                if (phase != "ACTIVE") break
                val remaining = validPool.filter { it !in used }
                if (remaining.isEmpty()) break
                val pickLong = rng.nextFloat() < difficulty.preferLongChance
                val chosen = if (pickLong) {
                    remaining.take(8).random(rng)
                } else {
                    remaining.filter { it.length <= 5 }.ifEmpty { remaining }.random(rng)
                }
                used.add(chosen)
                botCombo++
                val first = chosen !in myWordSet
                val pts = ScoringEngine.scoreWord(
                    word = chosen,
                    consecutiveStreak = botCombo.coerceAtMost(5),
                    isRareWord = viewModel.dictionary.isRareWord(chosen),
                    isSpeedBattle = true,
                    isFirstFinder = first
                ).totalPoints
                botScore += pts
                botWords.add(chosen)
            }
        }
    }

    LaunchedEffect(feedback) {
        if (feedback != null) {
            delay(1750L)
            feedback = null
        }
    }

    fun submitWord() {
        if (phase != "ACTIVE") return
        val word = selectedIndices.mapNotNull { letters.getOrNull(it) }.joinToString("").uppercase()
        selectedIndices = emptyList()
        if (word.length < 3) {
            feedback = "At least 3 letters"
            feedbackError = true
            shakeTrigger++
            viewModel.audio.playWordInvalid()
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastSubmitMs < ScoringEngine.MIN_SUBMISSION_INTERVAL_MS) return
        if (word in myWordSet) {
            feedback = "$word already found"
            feedbackError = true
            combo = 0
            shakeTrigger++
            viewModel.audio.playWordInvalid()
            return
        }
        if (!viewModel.dictionary.canFormWord(word, rack) || !viewModel.dictionary.isValidWord(word)) {
            feedback = "$word is not in dictionary"
            feedbackError = true
            combo = 0
            shakeTrigger++
            viewModel.audio.playWordInvalid()
            return
        }
        val firstFinder = word !in botWords
        val isRare = viewModel.dictionary.isRareWord(word)
        combo++
        if (combo > maxCombo) maxCombo = combo
        val deltaMs = if (lastSubmitMs == 0L) Long.MAX_VALUE else now - lastSubmitMs
        lastSubmitMs = now

        val breakdown = ScoringEngine.scoreWord(
            word = word,
            consecutiveStreak = combo,
            isRareWord = isRare,
            isSpeedBattle = true,
            isFirstFinder = firstFinder,
            msSincePreviousWord = deltaMs
        )
        myWordSet.add(word)
        myWords.add(
            0,
            SolvedWordEntry(
                word = word,
                points = breakdown.totalPoints,
                isRare = breakdown.isRareWord,
                isFirstFinder = firstFinder,
                comboStep = combo
            )
        )
        myScore += breakdown.totalPoints
        feedback = buildString {
            append("$word +${breakdown.totalPoints}")
            if (firstFinder) append(" • FIRST +20")
            if (breakdown.isRareWord) append(" • RARE")
        }
        feedbackError = false
        viewModel.audio.playWordValid(isRare = breakdown.isRareWord, combo = combo)
        if (audioPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (phase == "FINISHED") {
            BattleSummaryCard(
                myName = profile.displayName,
                myAvatar = profile.avatarId,
                myScore = myScore,
                myWordsCount = myWords.size,
                oppName = botName,
                oppAvatar = "avatar_crown",
                oppScore = botScore,
                oppWordsCount = botWords.size,
                isBot = true,
                summary = recordedSummary,
                onRematch = onRematch,
                onDone = onExitToLobby
            )
            if (myScore > botScore) {
                ConfettiCelebrationOverlay(triggerKey = confettiKey)
            }
        } else {
            LiveBattleBody(
                title = "Practice Bot Duel",
                isBot = true,
                secondsLeft = secondsLeft,
                myName = profile.displayName,
                myAvatar = profile.avatarId,
                myScore = myScore,
                oppName = botName,
                oppAvatar = "avatar_crown",
                oppScore = botScore,
                oppLatestWord = botWords.lastOrNull(),
                localSolved = myWords,
                letters = letters,
                selectedIndices = selectedIndices,
                inputStyle = inputStyle,
                feedback = feedback,
                feedbackError = feedbackError,
                shakeTrigger = shakeTrigger,
                enabled = phase == "ACTIVE",
                audioPrefs = audioPrefs,
                onToggleMusic = viewModel::toggleMusicMute,
                onToggleSfx = viewModel::toggleSfxMute,
                onSelectIndex = { idx ->
                    if (idx !in selectedIndices) {
                        selectedIndices = selectedIndices + idx
                        viewModel.audio.playTileTap()
                    }
                },
                onRemoveLast = {
                    if (selectedIndices.isNotEmpty()) {
                        selectedIndices = selectedIndices.dropLast(1)
                        viewModel.audio.playTileTap()
                    }
                },
                onClear = { selectedIndices = emptyList() },
                onShuffle = {
                    selectedIndices = emptyList()
                    letters = letters.shuffled()
                    viewModel.audio.playTileTap()
                },
                onSubmit = ::submitWord,
                onToggleInputStyle = {
                    inputStyle = it
                    selectedIndices = emptyList()
                    viewModel.setPreferredInput(it)
                },
                onWheelStepAudio = { viewModel.audio.playWheelStep(it) },
                onExit = onExitToLobby
            )

            if (phase == "COUNTDOWN") {
                CountdownOverlay(secondsLeft = countdownSec, subtitle = "PRACTICE BOT • ${difficulty.label.uppercase()}")
            }
        }
    }
}

@Composable
private fun LiveBattleBody(
    title: String,
    isBot: Boolean,
    secondsLeft: Int,
    myName: String,
    myAvatar: String,
    myScore: Int,
    oppName: String,
    oppAvatar: String,
    oppScore: Int,
    oppLatestWord: String?,
    localSolved: List<SolvedWordEntry>,
    letters: List<Char>,
    selectedIndices: List<Int>,
    inputStyle: com.example.domain.InputStyle,
    feedback: String?,
    feedbackError: Boolean,
    shakeTrigger: Int,
    enabled: Boolean,
    audioPrefs: AudioPreferences,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onRemoveLast: () -> Unit,
    onClear: () -> Unit,
    onShuffle: () -> Unit,
    onSubmit: () -> Unit,
    onToggleInputStyle: (com.example.domain.InputStyle) -> Unit,
    onWheelStepAudio: (Int) -> Unit,
    onExit: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val totalScore = (myScore + oppScore).coerceAtLeast(1)
    val myShare = (myScore.toFloat() / totalScore.toFloat()).coerceIn(0.12f, 0.88f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(onClick = onExit, modifier = Modifier.testTag("live_battle_exit")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                }
                Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                if (isBot) {
                    TagPill("PRACTICE BOT", ext.warning)
                }
            }
            AudioQuickControls(
                musicMuted = audioPrefs.musicMuted,
                sfxMuted = audioPrefs.sfxMuted,
                onToggleMusic = onToggleMusic,
                onToggleSfx = onToggleSfx
            )
        }

        Spacer(Modifier.height(6.dp))

        // Live Dual Scoreboard
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Me
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        AvatarBadge(avatarId = myAvatar, customUri = audioPrefs.customAvatarUri, size = 38.dp, ringColor = scheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(myName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "$myScore",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = scheme.primary
                            )
                        }
                    }

                    // Center Timer pill
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (secondsLeft <= 10) scheme.errorContainer else scheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, if (secondsLeft <= 10) scheme.error else scheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Timer,
                                contentDescription = null,
                                tint = if (secondsLeft <= 10) scheme.error else scheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${secondsLeft}s",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = if (secondsLeft <= 10) scheme.error else scheme.onSurface
                            )
                        }
                    }

                    // Opponent
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(oppName, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "$oppScore",
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 22.sp,
                                color = scheme.secondary
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        AvatarBadge(avatarId = oppAvatar, size = 38.dp, ringColor = scheme.secondary)
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Tug-of-war lead bar
                Row(
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50))
                ) {
                    Box(modifier = Modifier.weight(myShare).fillMaxSize().background(scheme.primary))
                    Box(modifier = Modifier.weight(1f - myShare).fillMaxSize().background(scheme.secondary))
                }

                if (!oppLatestWord.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$oppName found a ${oppLatestWord.length}-letter word!",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.secondary,
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Player's live word ticker
        if (localSolved.isNotEmpty()) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(localSolved, key = { it.word }) { w ->
                    val tint = if (w.isFirstFinder) ext.success else scheme.primary
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = tint.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = if (w.isFirstFinder) "⚡${w.word} +${w.points}" else "${w.word} +${w.points}",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        WordInputDeck(
            letters = letters,
            selectedIndices = selectedIndices,
            inputStyle = inputStyle,
            feedbackMessage = feedback,
            feedbackIsError = feedbackError,
            shakeTrigger = shakeTrigger,
            enabled = enabled,
            onSelectIndex = onSelectIndex,
            onRemoveLast = onRemoveLast,
            onClear = onClear,
            onShuffle = onShuffle,
            onSubmit = onSubmit,
            onToggleInputStyle = onToggleInputStyle,
            onWheelStepAudio = onWheelStepAudio,
            modifier = Modifier.widthIn(max = 640.dp)
        )
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BattleSummaryCard(
    myName: String,
    myAvatar: String,
    myScore: Int,
    myWordsCount: Int,
    oppName: String,
    oppAvatar: String,
    oppScore: Int,
    oppWordsCount: Int,
    isBot: Boolean,
    summary: WordMasterRepository.RecordedSessionSummary?,
    onRematch: (() -> Unit)?,
    onDone: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val outcomeLabel = when {
        myScore > oppScore -> "VICTORY!"
        myScore < oppScore -> "DEFEAT"
        else -> "DRAW"
    }
    val outcomeColor = when {
        myScore > oppScore -> ext.success
        myScore < oppScore -> scheme.error
        else -> ext.warning
    }

    Box(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.size(60.dp).clip(CircleShape).background(outcomeColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = outcomeColor, modifier = Modifier.size(32.dp))
                }
                Text(
                    text = outcomeLabel,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = outcomeColor
                )
                if (isBot) {
                    TagPill(text = "PRACTICE BOT MATCH", color = ext.warning)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AvatarBadge(avatarId = myAvatar, size = 54.dp, ringColor = scheme.primary)
                        Spacer(Modifier.height(6.dp))
                        Text(myName, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        Text("$myScore", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = scheme.primary)
                        Text("$myWordsCount words", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                    Text("VS", style = MaterialTheme.typography.titleMedium, color = ext.textMuted)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AvatarBadge(avatarId = oppAvatar, size = 54.dp, ringColor = scheme.secondary)
                        Spacer(Modifier.height(6.dp))
                        Text(oppName, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        Text("$oppScore", fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = scheme.secondary)
                        Text("$oppWordsCount words", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                    }
                }

                if (summary != null) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatMiniTile("XP Gained", "+${summary.xpGained}", scheme.primary, Modifier.weight(1f))
                        val eloStr = if (summary.eloDelta >= 0) "+${summary.eloDelta}" else "${summary.eloDelta}"
                        StatMiniTile("ELO Delta", eloStr, if (summary.eloDelta >= 0) ext.success else scheme.error, Modifier.weight(1f))
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onDone,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).height(52.dp).testTag("battle_summary_done")
                    ) {
                        Text("Lobby")
                    }
                    if (onRematch != null) {
                        NeonGradientButton(
                            text = "Rematch",
                            icon = Icons.Filled.Refresh,
                            onClick = onRematch,
                            modifier = Modifier.weight(1f),
                            height = 52.dp,
                            testTag = "battle_summary_rematch"
                        )
                    }
                }
            }
        }
    }
}
