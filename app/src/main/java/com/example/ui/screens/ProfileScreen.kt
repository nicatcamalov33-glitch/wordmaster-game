package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.GoogleAuthHelper
import com.example.data.UiState
import com.example.data.UserProfileDoc
import com.example.domain.AudioPreferences
import com.example.domain.AvatarPresets
import com.example.domain.GameMode
import com.example.domain.InputStyle
import com.example.domain.PuzzleCatalog
import com.example.domain.ScoringEngine
import com.example.domain.StoreSkus
import com.example.domain.rankTierForRating
import com.example.ui.AppViewModel
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatMiniTile
import com.example.ui.components.TagPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WordMasterThemeExtras

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    viewModel: AppViewModel,
    profile: UserProfileDoc,
    audioPrefs: AudioPreferences,
    onOpenStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors

    val matchHistoryState by viewModel.matchHistoryState.collectAsStateWithLifecycle()
    val entitlements by viewModel.entitlements.collectAsStateWithLifecycle()
    val hasAdvancedStats = remember(entitlements) { viewModel.isUnlocked(StoreSkus.FEATURE_ADVANCED_STATS) }

    var showEditDialog by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomAvatarUri(uri.toString())
            viewModel.showBanner("Custom avatar photo selected!")
        }
    }

    val tier = rankTierForRating(profile.rankRating.toInt())
    val levelFrac = ScoringEngine.levelProgressFraction(profile.xp.toInt())
    val nextLvlXp = ScoringEngine.xpForLevel(profile.level.toInt() + 1)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 920.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Identity Hero Card
            item {
                GlassCard(
                    strong = true,
                    accentBrush = Brush.linearGradient(listOf(scheme.primary, scheme.secondary)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AvatarBadge(
                                avatarId = profile.avatarId,
                                customUri = audioPrefs.customAvatarUri,
                                size = 70.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = profile.displayName.ifBlank { "WordPlayer" },
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = scheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    IconButton(
                                        onClick = { showEditDialog = true },
                                        modifier = Modifier.testTag("profile_edit_button")
                                    ) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit username and avatar", tint = scheme.primary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TagPill("LVL ${profile.level}", scheme.primary)
                                    TagPill("${tier.name} • ${profile.rankRating}", ext.warning)
                                }
                            }
                        }

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Level Progress", style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                                Text(
                                    "${profile.xp} / $nextLvlXp XP",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = scheme.primary
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { levelFrac },
                                modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                                color = scheme.primary,
                                trackColor = scheme.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            StatMiniTile("Total Pts", "${profile.totalPoints}", scheme.primary, Modifier.weight(1f))
                            StatMiniTile("Games", "${profile.gamesPlayed}", scheme.secondary, Modifier.weight(1f))
                            StatMiniTile("W / L / D", "${profile.wins}/${profile.losses}/${profile.draws}", ext.success, Modifier.weight(1f))
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(44.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Avatar & Name", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(44.dp).testTag("profile_photo_picker_button")
                            ) {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick Photo", maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Personal Bests Across All 5 Modes
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Personal Bests", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                        val rows = listOf(
                            "Word Challenge" to "${profile.bestWordChallenge} pts",
                            "Speed Battle" to "${profile.bestSpeedBattle} pts",
                            "Word Detective" to "${profile.bestWordDetective} pts (Lvl ${profile.detectiveLevel})",
                            "Word Master" to "${profile.bestWordMaster} pts (${profile.crosswordSolvedIds.size} grids)",
                            "Daily Challenge" to "${profile.bestDailyChallenge} pts (${profile.longestStreak}d best streak)",
                            "Longest / Best Word" to profile.bestWord.ifBlank { "—" }
                        )
                        rows.forEach { (label, value) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(scheme.surfaceContainerHigh.copy(alpha = 0.55f))
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(label, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                                Text(
                                    value,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = scheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Advanced Statistics (Unlockable Pro Feature with native Canvas histogram)
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.BarChart, contentDescription = null, tint = scheme.primary)
                                Text("Advanced Statistics", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                            }
                            if (!hasAdvancedStats) TagPill("PRO", ext.warning)
                        }

                        if (!hasAdvancedStats) {
                            Text(
                                text = "Unlock your word-length distribution bar chart, rare vocabulary ratio, and competitive win-rate analytics for free in the Pro Store preview.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = onOpenStore,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ext.warning),
                                modifier = Modifier.fillMaxWidth().height(46.dp).testTag("profile_unlock_stats_button")
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = ext.warning, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Unlock Free Preview in Store", color = ext.warning)
                            }
                        } else {
                            val totalW = profile.totalWordsFound.coerceAtLeast(1)
                            val rarePct = ((profile.rareWordsFound * 100.0) / totalW).toInt()
                            val duelTotal = (profile.wins + profile.losses + profile.draws).coerceAtLeast(1)
                            val winRate = ((profile.wins * 100.0) / duelTotal).toInt()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatMiniTile("Total Words", "${profile.totalWordsFound}", scheme.primary, Modifier.weight(1f))
                                StatMiniTile("Rare Vocab", "$rarePct%", ext.warning, Modifier.weight(1f))
                                StatMiniTile("Win Rate", "$winRate%", ext.success, Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(4.dp))
                            Text("Word Length Histogram", style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                            WordLengthHistogram(
                                counts = listOf(
                                    "3L" to profile.words3Count.toInt(),
                                    "4L" to profile.words4Count.toInt(),
                                    "5L" to profile.words5Count.toInt(),
                                    "6L" to profile.words6Count.toInt(),
                                    "7L+" to profile.words7PlusCount.toInt()
                                )
                            )
                        }
                    }
                }
            }

            // 14 Achievements & Badges Grid
            item {
                val owned = profile.unlockedAchievements.toSet()
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ext.warning)
                                Text("Achievements & Badges", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                            }
                            Text(
                                "${owned.size}/${PuzzleCatalog.achievements.size}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = ext.warning
                            )
                        }
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PuzzleCatalog.achievements.forEach { badge ->
                                val isUnlocked = badge.id in owned
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isUnlocked) ext.warning.copy(alpha = 0.16f) else scheme.surfaceContainerLowest,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isUnlocked) ext.warning.copy(alpha = 0.65f) else scheme.outlineVariant.copy(alpha = 0.45f)
                                    ),
                                    modifier = Modifier.width(152.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(if (isUnlocked) ext.warning else scheme.surfaceContainerHigh),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = badge.badgeCode,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp,
                                                color = if (isUnlocked) Color(0xFF1A1000) else ext.textMuted
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = badge.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (isUnlocked) scheme.onSurface else ext.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = badge.description,
                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                                                color = ext.textMuted,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Audio & Gameplay Settings
            item {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Audio & Gameplay", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                        SettingSwitchRow(
                            label = "Background Music",
                            subtitle = "Subtle dark ambient synth loop",
                            checked = !audioPrefs.musicMuted,
                            onToggle = viewModel::toggleMusicMute,
                            testTag = "setting_music_switch"
                        )
                        SettingSwitchRow(
                            label = "Sound Effects",
                            subtitle = "Tile taps, wheel notes, celebration chimes",
                            checked = !audioPrefs.sfxMuted,
                            onToggle = viewModel::toggleSfxMute,
                            testTag = "setting_sfx_switch"
                        )
                        SettingSwitchRow(
                            label = "Haptic Feedback",
                            subtitle = "Tactile vibration on word entry & solves",
                            checked = audioPrefs.hapticsEnabled,
                            onToggle = viewModel::toggleHaptics,
                            testTag = "setting_haptics_switch"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Default Word Input", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
                                Text("Switchable live inside any game", style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                InputStyle.entries.forEach { st ->
                                    val selected = audioPrefs.preferredInput == st
                                    Surface(
                                        onClick = { viewModel.setPreferredInput(st) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) scheme.primary.copy(alpha = 0.24f) else scheme.surfaceContainerHigh,
                                        border = BorderStroke(1.dp, if (selected) scheme.primary else scheme.outline)
                                    ) {
                                        Text(
                                            text = if (st == InputStyle.TILES) "Tiles" else "Wheel",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) scheme.primary else scheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Recent Match History
            val history = (matchHistoryState as? UiState.Success)?.data ?: emptyList()
            if (history.isNotEmpty()) {
                item { Text("Match History", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface) }
                items(history.take(15), key = { it.id.ifBlank { "${it.mode}_${it.score}_${it.createdAt}" } }) { rec ->
                    val modeTitle = GameMode.fromRaw(rec.mode).title
                    val tint = when (rec.outcome) {
                        "WIN" -> ext.success
                        "LOSS" -> scheme.error
                        "DRAW" -> ext.warning
                        else -> scheme.primary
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
                                Text(
                                    text = if (rec.opponentName.isNotBlank()) "$modeTitle vs ${rec.opponentName}" else modeTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = scheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${rec.wordsFoundCount} words • ${rec.durationSec}s" +
                                        if (rec.bestWord.isNotBlank()) " • Best: ${rec.bestWord}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.textMuted
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${rec.score} pts",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = scheme.onSurface
                                )
                                TagPill(if (rec.botMatch) "BOT ${rec.outcome}" else rec.outcome, tint)
                            }
                        }
                    }
                }
            }

            // Google Sign Out
            item {
                OutlinedButton(
                    onClick = {
                        GoogleAuthHelper.signOut(
                            credentialManager = credentialManager,
                            scope = scope,
                            beforeSignOut = { viewModel.cleanupBeforeSignOut() }
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("profile_sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = scheme.error, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_sign_out), color = scheme.error, style = MaterialTheme.typography.labelLarge)
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }

        if (showEditDialog) {
            EditIdentityDialog(
                initialName = profile.displayName,
                initialAvatarId = profile.avatarId,
                hasCustomPhoto = !audioPrefs.customAvatarUri.isNullOrBlank(),
                onClearCustomPhoto = { viewModel.setCustomAvatarUri(null) },
                onDismiss = { showEditDialog = false },
                onSave = { name, avatarId ->
                    viewModel.updateProfileIdentity(name, avatarId) { ok ->
                        if (ok) showEditDialog = false
                    }
                }
            )
        }
    }
}

@Composable
private fun WordLengthHistogram(counts: List<Pair<String, Int>>) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val maxVal = counts.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            val barCount = counts.size.coerceAtLeast(1)
            val slotW = size.width / barCount
            val barW = slotW * 0.54f
            counts.forEachIndexed { idx, (_, count) ->
                val frac = (count.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                val barH = size.height * frac
                val left = idx * slotW + (slotW - barW) / 2f
                val top = size.height - barH
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            if (idx == barCount - 1) ext.warning else scheme.primary,
                            scheme.secondary.copy(alpha = 0.7f)
                        ),
                        startY = top,
                        endY = size.height
                    ),
                    topLeft = Offset(left, top),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            counts.forEach { (label, count) ->
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$count",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = ext.textMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = ext.textMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            modifier = Modifier.testTag(testTag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditIdentityDialog(
    initialName: String,
    initialAvatarId: String,
    hasCustomPhoto: Boolean,
    onClearCustomPhoto: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedAvatar by remember { mutableStateOf(initialAvatarId) }
    val valid = name.trim().length in 2..24

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { raw -> name = raw.take(24) },
                    label = { Text("Username (2–24 chars)") },
                    singleLine = true,
                    isError = !valid,
                    modifier = Modifier.fillMaxWidth().testTag("edit_username_input")
                )
                Text("Preset Avatar", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AvatarPresets.forEach { preset ->
                        val picked = selectedAvatar == preset.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (picked) 2.dp else 1.dp,
                                    color = if (picked) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    selectedAvatar = preset.id
                                    if (hasCustomPhoto) onClearCustomPhoto()
                                }
                                .padding(6.dp)
                                .testTag("avatar_preset_${preset.id}")
                        ) {
                            AvatarBadge(avatarId = preset.id, size = 48.dp)
                            Spacer(Modifier.height(3.dp))
                            Text(preset.label, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { onSave(name.trim(), selectedAvatar) },
                modifier = Modifier.testTag("edit_profile_save_button")
            ) {
                Text(stringResource(R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        }
    )
}
