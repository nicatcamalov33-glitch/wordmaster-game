package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.UserProfileDoc
import com.example.domain.AudioPreferences
import com.example.domain.ScoringEngine
import com.example.domain.rankTierForRating
import com.example.ui.components.AudioQuickControls
import com.example.ui.components.AvatarBadge
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.TagPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WordMasterThemeExtras

@Composable
fun HomeScreen(
    profile: UserProfileDoc,
    audioPrefs: AudioPreferences,
    todayDateKey: String,
    dictionaryCount: Int,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    onLaunchWordChallenge: () -> Unit,
    onLaunchWordDetective: () -> Unit,
    onLaunchWordMaster: () -> Unit,
    onLaunchSpeedBattle: () -> Unit,
    onLaunchDailyChallenge: () -> Unit,
    onOpenProfile: () -> Unit,
    isWideScreen: Boolean,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val tier = rankTierForRating(profile.rankRating.toInt())
    val levelProgress = ScoringEngine.levelProgressFraction(profile.xp.toInt())
    val dailyCompleted = profile.lastDailyDate == todayDateKey

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar: player identity + independent audio toggles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.testTag("home_profile_avatar")) {
                            AvatarBadge(
                                avatarId = profile.avatarId,
                                customUri = audioPrefs.customAvatarUri,
                                size = 46.dp
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.displayName.ifBlank { "WordPlayer" },
                                style = MaterialTheme.typography.titleLarge,
                                color = scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "LVL ${profile.level}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.primary
                                )
                                Text("•", color = ext.textMuted, fontSize = 11.sp)
                                Text(
                                    text = "${tier.name} ${profile.rankRating}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = ext.warning
                                )
                            }
                        }
                    }

                    AudioQuickControls(
                        musicMuted = audioPrefs.musicMuted,
                        sfxMuted = audioPrefs.sfxMuted,
                        onToggleMusic = onToggleMusic,
                        onToggleSfx = onToggleSfx
                    )
                }
            }

            // Hero Daily & WordMaster Arena Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .border(
                            width = 1.4.dp,
                            brush = Brush.linearGradient(listOf(ext.glassBorderStart, ext.glassBorderEnd)),
                            shape = RoundedCornerShape(26.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_arena_1796408363406),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xEE070B14), Color(0x99070B14), Color(0x22070B14))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TagPill(
                                text = if (dailyCompleted) "DAILY DONE ✓" else "DAILY PUZZLE LIVE",
                                color = if (dailyCompleted) ext.success else ext.warning
                            )
                            if (profile.dailyStreak > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(ext.warningContainer.copy(alpha = 0.85f))
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = ext.warning,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "${profile.dailyStreak}d",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ext.warning
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = stringResource(R.string.brand_wordmark),
                                style = MaterialTheme.typography.headlineLarge.copy(letterSpacing = 1.sp),
                                color = Color.White
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (dailyCompleted) {
                                    "You ranked today! Check the global leaderboard or duel live."
                                } else {
                                    "Today's global seed ($todayDateKey) is live. Keep your streak alive!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFD5E0F7),
                                maxLines = 2
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeonGradientButton(
                                text = if (dailyCompleted) "View Daily Rank" else "Play Daily",
                                icon = Icons.Filled.CalendarMonth,
                                onClick = onLaunchDailyChallenge,
                                height = 44.dp,
                                testTag = "hero_daily_button"
                            )
                        }
                    }
                }
            }

            // Compact XP / Lifetime Points strip
            item {
                GlassCard(
                    onClick = onOpenProfile,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("home_stats_strip")
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${profile.totalPoints} PTS  •  ${profile.totalWordsFound} WORDS",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "${profile.wins}W - ${profile.losses}L",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = ext.success
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { levelProgress },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)),
                            color = scheme.primary,
                            trackColor = scheme.surfaceContainerHighest,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }

            // Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Game Modes",
                        style = MaterialTheme.typography.headlineMedium,
                        color = scheme.onSurface
                    )
                    if (dictionaryCount > 0) {
                        Text(
                            text = "${dictionaryCount}+ words ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.textMuted
                        )
                    }
                }
            }

            // 5 Playable Game Mode Cards (adaptive 2-column on wide screens!)
            item {
                val cards = listOf(
                    ModeCardSpec(
                        title = stringResource(R.string.mode_word_challenge),
                        subtitle = stringResource(R.string.mode_word_challenge_desc),
                        badge = "TIMED • BEST ${profile.bestWordChallenge}",
                        accent = scheme.primary,
                        icon = Icons.Filled.Timer,
                        testTag = "mode_card_word_challenge",
                        onClick = onLaunchWordChallenge
                    ),
                    ModeCardSpec(
                        title = stringResource(R.string.mode_speed_battle),
                        subtitle = stringResource(R.string.mode_speed_battle_desc),
                        badge = "LIVE 1V1 • BOT PRACTICE",
                        accent = scheme.secondary,
                        icon = Icons.Filled.Bolt,
                        testTag = "mode_card_speed_battle",
                        onClick = onLaunchSpeedBattle
                    ),
                    ModeCardSpec(
                        title = stringResource(R.string.mode_word_detective),
                        subtitle = stringResource(R.string.mode_word_detective_desc),
                        badge = "LEVEL ${profile.detectiveLevel} • HINTS",
                        accent = ext.warning,
                        icon = Icons.Filled.Search,
                        testTag = "mode_card_word_detective",
                        onClick = onLaunchWordDetective
                    ),
                    ModeCardSpec(
                        title = stringResource(R.string.mode_word_master),
                        subtitle = stringResource(R.string.mode_word_master_desc),
                        badge = "${profile.crosswordSolvedIds.size} GRIDS SOLVED",
                        accent = ext.success,
                        icon = Icons.Filled.GridOn,
                        testTag = "mode_card_word_master",
                        onClick = onLaunchWordMaster
                    ),
                    ModeCardSpec(
                        title = stringResource(R.string.mode_daily_challenge),
                        subtitle = stringResource(R.string.mode_daily_challenge_desc),
                        badge = if (dailyCompleted) "COMPLETED • STREAK ${profile.dailyStreak}" else "STREAK ${profile.dailyStreak} • RANKED",
                        accent = Color(0xFF38BDF8),
                        icon = Icons.Filled.CalendarMonth,
                        testTag = "mode_card_daily_challenge",
                        onClick = onLaunchDailyChallenge
                    )
                )

                if (isWideScreen) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        cards.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                pair.forEach { spec ->
                                    GameModeCard(spec = spec, modifier = Modifier.weight(1f))
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        cards.forEach { spec ->
                            GameModeCard(spec = spec, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

private data class ModeCardSpec(
    val title: String,
    val subtitle: String,
    val badge: String,
    val accent: Color,
    val icon: ImageVector,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
private fun GameModeCard(
    spec: ModeCardSpec,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    GlassCard(
        onClick = spec.onClick,
        accentBrush = Brush.linearGradient(
            listOf(spec.accent.copy(alpha = 0.7f), spec.accent.copy(alpha = 0.18f))
        ),
        modifier = modifier.testTag(spec.testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(spec.accent.copy(alpha = 0.18f))
                    .border(1.dp, spec.accent.copy(alpha = 0.48f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = null,
                    tint = spec.accent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.badge,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = spec.accent,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = spec.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(spec.accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = spec.accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
