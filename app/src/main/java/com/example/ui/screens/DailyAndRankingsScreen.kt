package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.DailyEntryDoc
import com.example.data.PlayerRankingDoc
import com.example.data.TournamentDoc
import com.example.data.UiState
import com.example.data.UserProfileDoc
import com.example.domain.AudioPreferences
import com.example.domain.StoreSkus
import com.example.domain.rankTierForRating
import com.example.ui.AppViewModel
import com.example.ui.components.AudioQuickControls
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.TagPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WordMasterThemeExtras
import kotlinx.coroutines.launch

private enum class HubTab(val label: String) {
    DAILY("Daily"),
    RANKINGS("Rankings"),
    TOURNAMENTS("Tournaments")
}

@Composable
fun DailyAndRankingsScreen(
    viewModel: AppViewModel,
    profile: UserProfileDoc,
    audioPrefs: AudioPreferences,
    onPlayDailyChallenge: () -> Unit,
    onPlayTournament: (TournamentDoc) -> Unit,
    onOpenStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    var selectedTab by remember { mutableStateOf(HubTab.DAILY) }

    val dailyState by viewModel.dailyLeaderboardState.collectAsStateWithLifecycle()
    val rankingsState by viewModel.globalRankingsState.collectAsStateWithLifecycle()
    val myTournamentsState by viewModel.myTournamentsState.collectAsStateWithLifecycle()
    val publicTournamentsState by viewModel.publicTournamentsState.collectAsStateWithLifecycle()
    val entitlements by viewModel.entitlements.collectAsStateWithLifecycle()
    val hasTournaments = remember(entitlements) { viewModel.isUnlocked(StoreSkus.FEATURE_CUSTOM_TOURNAMENTS) }

    var activeTournament by remember { mutableStateOf<TournamentDoc?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 920.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Daily & Rankings", style = MaterialTheme.typography.headlineMedium, color = scheme.onSurface)
                    Text(
                        text = "Global UTC Seed • ${viewModel.todayDateKey}",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = scheme.primary
                    )
                }
                AudioQuickControls(
                    musicMuted = audioPrefs.musicMuted,
                    sfxMuted = audioPrefs.sfxMuted,
                    onToggleMusic = viewModel::toggleMusicMute,
                    onToggleSfx = viewModel::toggleSfxMute
                )
            }

            Spacer(Modifier.height(12.dp))

            // Segmented 3-tab bar
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = scheme.surfaceContainerHigh.copy(alpha = 0.75f),
                border = BorderStroke(1.dp, scheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    HubTab.entries.forEach { tab ->
                        val active = selectedTab == tab
                        Surface(
                            onClick = { selectedTab = tab },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) scheme.primary.copy(alpha = 0.24f) else Color.Transparent,
                            modifier = Modifier.weight(1f).height(42.dp).testTag("hub_tab_${tab.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) scheme.primary else scheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            when (selectedTab) {
                HubTab.DAILY -> DailyTabContent(
                    profile = profile,
                    todayDateKey = viewModel.todayDateKey,
                    dailyState = dailyState,
                    onPlayDaily = onPlayDailyChallenge
                )
                HubTab.RANKINGS -> RankingsTabContent(
                    currentUid = viewModel.userId,
                    rankingsState = rankingsState
                )
                HubTab.TOURNAMENTS -> TournamentsTabContent(
                    viewModel = viewModel,
                    hasAccess = hasTournaments,
                    myTournamentsState = myTournamentsState,
                    publicTournamentsState = publicTournamentsState,
                    onOpenStore = onOpenStore,
                    onCreateClick = { showCreateDialog = true },
                    onSelectTournament = { activeTournament = it }
                )
            }
        }

        if (showCreateDialog) {
            CreateTournamentDialog(
                viewModel = viewModel,
                hostName = profile.displayName,
                onDismiss = { showCreateDialog = false },
                onCreated = { code ->
                    showCreateDialog = false
                    viewModel.showBanner("Tournament #$code created!")
                }
            )
        }

        activeTournament?.let { tournament ->
            TournamentDetailDialog(
                tournament = tournament,
                viewModel = viewModel,
                onDismiss = { activeTournament = null },
                onPlay = {
                    val t = tournament
                    activeTournament = null
                    onPlayTournament(t)
                }
            )
        }
    }
}

@Composable
private fun DailyTabContent(
    profile: UserProfileDoc,
    todayDateKey: String,
    dailyState: UiState<List<DailyEntryDoc>>,
    onPlayDaily: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val completedToday = profile.lastDailyDate == todayDateKey
    val streak = profile.dailyStreak.toInt()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            GlassCard(
                strong = true,
                accentBrush = Brush.linearGradient(listOf(scheme.primary, ext.warning)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TagPill(
                            text = if (completedToday) "COMPLETED TODAY ✓" else "SEED $todayDateKey",
                            color = if (completedToday) ext.success else ext.warning
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = ext.warning, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "$streak Day Streak (Best ${profile.longestStreak})",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = ext.warning
                            )
                        }
                    }

                    Text("7-Day Streak Milestone", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val filled = if (streak == 0) 0 else ((streak - 1) % 7) + 1
                        for (day in 1..7) {
                            val reached = day <= filled
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (reached) ext.warning.copy(alpha = 0.24f) else scheme.surfaceContainerHigh)
                                    .border(1.dp, if (reached) ext.warning else scheme.outline.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "D$day",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (reached) ext.warning else ext.textMuted
                                )
                                Icon(
                                    imageVector = if (reached) Icons.Filled.CheckCircle else Icons.Filled.CalendarMonth,
                                    contentDescription = null,
                                    tint = if (reached) ext.warning else ext.textMuted.copy(alpha = 0.5f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    NeonGradientButton(
                        text = if (completedToday) "Replay Today's Rack (Practice)" else "Launch Today's Daily Puzzle",
                        icon = Icons.Filled.PlayArrow,
                        onClick = onPlayDaily,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "daily_launch_button"
                    )
                    if (completedToday) {
                        Text(
                            text = "Your first ranked Daily score is locked on the global board for fair play.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Today's Global Leaderboard", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = scheme.primary)
            }
        }

        when (dailyState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    Text(dailyState.message, color = scheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
            is UiState.Success -> {
                val entries = dailyState.data
                if (entries.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No ranked entries yet today", style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Complete today's Daily Challenge to claim #1!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textMuted
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(entries, key = { _, e -> e.id.ifBlank { e.userId } }) { idx, entry ->
                        val isMe = entry.userId == profile.userId
                        LeaderboardRowCard(
                            rank = idx + 1,
                            displayName = entry.displayName,
                            avatarId = entry.avatarId,
                            subtitle = "${entry.wordsFound} words • Best: ${entry.bestWord.ifBlank { "—" }}",
                            primaryValue = "${entry.score}",
                            primaryLabel = "PTS",
                            highlighted = isMe
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RankingsTabContent(
    currentUid: String,
    rankingsState: UiState<List<PlayerRankingDoc>>
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    var sortByPoints by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                onClick = { sortByPoints = false },
                shape = RoundedCornerShape(50),
                color = if (!sortByPoints) scheme.secondary.copy(alpha = 0.24f) else scheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, if (!sortByPoints) scheme.secondary else scheme.outline),
                modifier = Modifier.height(34.dp).testTag("rank_sort_elo")
            ) {
                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text("By ELO Rating", style = MaterialTheme.typography.labelSmall, color = if (!sortByPoints) scheme.secondary else scheme.onSurfaceVariant)
                }
            }
            Surface(
                onClick = { sortByPoints = true },
                shape = RoundedCornerShape(50),
                color = if (sortByPoints) scheme.primary.copy(alpha = 0.24f) else scheme.surfaceContainerHigh,
                border = BorderStroke(1.dp, if (sortByPoints) scheme.primary else scheme.outline),
                modifier = Modifier.height(34.dp).testTag("rank_sort_points")
            ) {
                Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                    Text("By Total Points", style = MaterialTheme.typography.labelSmall, color = if (sortByPoints) scheme.primary else scheme.onSurfaceVariant)
                }
            }
        }

        when (rankingsState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            is UiState.Error -> Text(rankingsState.message, color = scheme.error)
            is UiState.Success -> {
                val sorted = remember(rankingsState.data, sortByPoints) {
                    if (sortByPoints) {
                        rankingsState.data.sortedWith(compareByDescending<PlayerRankingDoc> { it.totalPoints }.thenByDescending { it.rankRating })
                    } else {
                        rankingsState.data.sortedWith(compareByDescending<PlayerRankingDoc> { it.rankRating }.thenByDescending { it.totalPoints })
                    }
                }
                if (sorted.isEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Play a match to appear in Global Rankings!", style = MaterialTheme.typography.bodyMedium, color = ext.textMuted)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 20.dp)
                    ) {
                        itemsIndexed(sorted, key = { _, p -> p.userId.ifBlank { p.id } }) { idx, player ->
                            val tier = rankTierForRating(player.rankRating.toInt())
                            LeaderboardRowCard(
                                rank = idx + 1,
                                displayName = player.displayName,
                                avatarId = player.avatarId,
                                subtitle = "LVL ${player.level} • ${tier.name} • ${player.wins}W",
                                primaryValue = if (sortByPoints) "${player.totalPoints}" else "${player.rankRating}",
                                primaryLabel = if (sortByPoints) "PTS" else tier.shortCode,
                                highlighted = player.userId == currentUid
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TournamentsTabContent(
    viewModel: AppViewModel,
    hasAccess: Boolean,
    myTournamentsState: UiState<List<TournamentDoc>>,
    publicTournamentsState: UiState<List<TournamentDoc>>,
    onOpenStore: () -> Unit,
    onCreateClick: () -> Unit,
    onSelectTournament: (TournamentDoc) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val scope = rememberCoroutineScope()
    var joinCode by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    if (!hasAccess) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth().widthIn(max = 460.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(56.dp).clip(CircleShape).background(ext.warning.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = ext.warning, modifier = Modifier.size(28.dp))
                    }
                    Text("Custom Tournaments", style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                    Text(
                        text = "Host private or public multi-player tournaments with shareable 6-character codes and live cloud standings. Try it free via the Pro Store preview!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    NeonGradientButton(
                        text = "Unlock Free Preview in Store",
                        icon = Icons.Filled.EmojiEvents,
                        onClick = onOpenStore,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "tournaments_unlock_store_button"
                    )
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp)
    ) {
        item {
            GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeonGradientButton(
                        text = "Host New Tournament",
                        icon = Icons.Filled.Add,
                        onClick = onCreateClick,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "tournament_create_button"
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { raw ->
                                joinCode = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(8)
                            },
                            label = { Text("Join code (6 chars)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("tournament_join_input")
                        )
                        OutlinedButton(
                            onClick = {
                                busy = true
                                scope.launch {
                                    val res = viewModel.repository.joinTournamentByCode(joinCode)
                                    busy = false
                                    res.onSuccess {
                                        joinCode = ""
                                        onSelectTournament(it)
                                    }.onFailure {
                                        viewModel.showBanner(it.localizedMessage ?: "Could not join tournament.")
                                    }
                                }
                            },
                            enabled = !busy && joinCode.length >= 6,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(52.dp).testTag("tournament_join_button")
                        ) {
                            Text("Join")
                        }
                    }
                }
            }
        }

        val myList = (myTournamentsState as? UiState.Success)?.data ?: emptyList()
        if (myList.isNotEmpty()) {
            item { Text("My Tournaments", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface) }
            itemsIndexed(myList, key = { _, t -> "my_${t.code}" }) { _, t ->
                TournamentCard(t, onClick = { onSelectTournament(t) })
            }
        }

        val pubList = ((publicTournamentsState as? UiState.Success)?.data ?: emptyList())
            .filter { p -> myList.none { it.code == p.code } }
        item { Text("Open Public Tournaments", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface) }
        if (pubList.isEmpty()) {
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No other public tournaments open yet. Host one above and share the code!",
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.textMuted
                    )
                }
            }
        } else {
            itemsIndexed(pubList, key = { _, t -> "pub_${t.code}" }) { _, t ->
                TournamentCard(t, onClick = {
                    scope.launch {
                        val res = viewModel.repository.joinTournamentByCode(t.code)
                        res.onSuccess { onSelectTournament(it) }
                            .onFailure { viewModel.showBanner(it.localizedMessage ?: "Failed to open tournament.") }
                    }
                })
            }
        }
    }
}

@Composable
private fun TournamentCard(
    t: TournamentDoc,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    GlassCard(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag("tournament_card_${t.code}")) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(t.title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TagPill(t.status, if (t.status == "OPEN") ext.success else ext.textMuted)
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Code #${t.code} • Host: ${t.hostName} • ${t.durationSec}s • ${t.memberUids.size} players",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
            }
            TagPill(t.visibility, if (t.visibility == "PUBLIC") scheme.primary else scheme.secondary)
        }
    }
}

@Composable
private fun CreateTournamentDialog(
    viewModel: AppViewModel,
    hostName: String,
    onDismiss: () -> Unit,
    onCreated: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("Weekend Word Cup") }
    var duration by remember { mutableIntStateOf(90) }
    var isPublic by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var saving by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Host Custom Tournament") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(40) },
                    label = { Text("Tournament Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("create_tourn_title")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 90, 120).forEach { sec ->
                        val selected = duration == sec
                        Surface(
                            onClick = { duration = sec },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.weight(1f).height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("${sec}s", fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Publicly listed", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = isPublic, onCheckedChange = { isPublic = it })
                }
                if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && title.trim().length >= 2,
                onClick = {
                    saving = true
                    error = null
                    scope.launch {
                        val code = viewModel.dictionary.generateRoomCode()
                        val rack = viewModel.dictionary.generateSolvableRack()
                        val res = viewModel.repository.createTournament(
                            code = code,
                            title = title.trim(),
                            hostName = hostName,
                            letters = rack,
                            durationSec = duration,
                            isPublic = isPublic
                        )
                        saving = false
                        res.onSuccess { onCreated(it) }
                            .onFailure { error = it.localizedMessage ?: "Failed to create tournament." }
                    }
                },
                modifier = Modifier.testTag("create_tourn_confirm")
            ) {
                Text(if (saving) "Creating…" else "Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}

@Composable
private fun TournamentDetailDialog(
    tournament: TournamentDoc,
    viewModel: AppViewModel,
    onDismiss: () -> Unit,
    onPlay: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val entriesFlow = remember(tournament.code) { viewModel.observeTournamentEntries(tournament.code) }
    val entriesState by entriesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    val isHost = tournament.hostUid == viewModel.userId

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tournament.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "CODE #${tournament.code} • ${tournament.durationSec}s",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = scheme.primary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Tournament Code", tournament.code))
                            viewModel.showBanner("Tournament code ${tournament.code} copied!")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy")
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Join my WordMaster Pro tournament '${tournament.title}'! Code: ${tournament.code}"
                                )
                            }
                            context.startActivity(Intent.createChooser(intent, "Share Tournament"))
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share")
                    }
                }

                Text("Live Standings", style = MaterialTheme.typography.titleSmall, color = scheme.onSurface)
                when (val st = entriesState) {
                    is UiState.Loading -> CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    is UiState.Error -> Text(st.message, color = scheme.error, style = MaterialTheme.typography.bodySmall)
                    is UiState.Success -> {
                        if (st.data.isEmpty()) {
                            Text("No scores submitted yet — be the first!", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                        } else {
                            st.data.take(10).forEachIndexed { idx, entry ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(scheme.surfaceContainerHigh)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("#${idx + 1} ${entry.displayName}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${entry.score} pts (${entry.wordsFound}w)",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ext.success
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (tournament.status == "OPEN") {
                NeonGradientButton(
                    text = "Play Round",
                    icon = Icons.Filled.PlayArrow,
                    onClick = onPlay,
                    height = 44.dp,
                    testTag = "tournament_play_round_button"
                )
            }
        },
        dismissButton = {
            if (isHost && tournament.status == "OPEN") {
                TextButton(
                    onClick = {
                        scope.launch {
                            viewModel.repository.closeTournament(tournament.code)
                            viewModel.showBanner("Tournament closed.")
                            onDismiss()
                        }
                    },
                    modifier = Modifier.testTag("tournament_close_host_button")
                ) {
                    Text("Close Event", color = scheme.error)
                }
            }
        }
    )
}

@Composable
private fun LeaderboardRowCard(
    rank: Int,
    displayName: String,
    avatarId: String,
    subtitle: String,
    primaryValue: String,
    primaryLabel: String,
    highlighted: Boolean
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val rankTint = when (rank) {
        1 -> Color(0xFFFFD166)
        2 -> Color(0xFFC8D5E8)
        3 -> Color(0xFFE09F67)
        else -> ext.textMuted
    }
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        strong = highlighted,
        accentBrush = if (highlighted) Brush.linearGradient(listOf(scheme.primary, scheme.secondary)) else null,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(rankTint.copy(alpha = if (rank <= 3) 0.22f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$rank",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = rankTint
                )
            }
            Spacer(Modifier.width(10.dp))
            AvatarBadge(avatarId = avatarId, size = 38.dp, ringColor = if (highlighted) scheme.primary else rankTint)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (highlighted) "$displayName (You)" else displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (highlighted) scheme.primary else scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = primaryValue,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = scheme.onSurface
                )
                Text(
                    text = primaryLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp,
                    color = scheme.primary
                )
            }
        }
    }
}
