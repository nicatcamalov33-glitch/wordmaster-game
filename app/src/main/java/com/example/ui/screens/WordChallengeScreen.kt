package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.WordMasterRepository
import com.example.domain.AudioPreferences
import com.example.domain.GameMode
import com.example.domain.GameSessionResult
import com.example.domain.InputStyle
import com.example.domain.MatchOutcome
import com.example.domain.PuzzleCatalog
import com.example.domain.ScoringEngine
import com.example.domain.SolvedWordEntry
import com.example.ui.AppViewModel
import com.example.ui.components.AudioQuickControls
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.StatMiniTile
import com.example.ui.components.TagPill
import com.example.ui.components.WordInputDeck
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WordMasterThemeExtras
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ChallengePhase {
    SETUP,
    COUNTDOWN,
    ACTIVE,
    SUMMARY
}

/**
 * Unified timed anagram arena powering:
 * - Mode 1: Word Challenge (configurable 60/90/120s + optional Rare Lexicon pack)
 * - Mode 5: Daily Challenge (deterministic UTC seed rack, 90s ranked round)
 * - Custom Tournaments (shared tournament rack & duration)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordChallengeScreen(
    mode: GameMode,
    viewModel: AppViewModel,
    audioPrefs: AudioPreferences,
    isWideScreen: Boolean,
    fixedRack: String? = null,
    fixedDurationSec: Int = 90,
    dailyDateKey: String? = null,
    tournamentCode: String? = null,
    tournamentTitle: String? = null,
    onOpenStore: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    val isSoloConfigurable = mode == GameMode.WORD_CHALLENGE
    val hasRarePack = viewModel.hasRareLexicon()

    var selectedDuration by remember(mode, fixedDurationSec) {
        mutableIntStateOf(if (isSoloConfigurable) 90 else fixedDurationSec.coerceIn(30, 180))
    }
    var useRareRack by remember { mutableStateOf(false) }

    var phase by remember(mode, fixedRack, tournamentCode) {
        mutableStateOf(if (isSoloConfigurable) ChallengePhase.SETUP else ChallengePhase.COUNTDOWN)
    }
    var countdownSeconds by remember { mutableIntStateOf(3) }
    var secondsRemaining by remember { mutableIntStateOf(selectedDuration) }
    var elapsedSec by remember { mutableIntStateOf(0) }

    var roundKey by remember { mutableIntStateOf(1) }
    var letters by remember {
        mutableStateOf(
            (fixedRack ?: if (mode == GameMode.DAILY_CHALLENGE) {
                viewModel.dictionary.generateDailyRack(dailyDateKey ?: viewModel.todayDateKey)
            } else {
                viewModel.dictionary.generateSolvableRack(useRarePack = false)
            }).uppercase().toList()
        )
    }
    var rackString by remember { mutableStateOf(letters.joinToString("")) }
    var selectedIndices by remember { mutableStateOf<List<Int>>(emptyList()) }
    var inputStyle by remember(audioPrefs.preferredInput) { mutableStateOf(audioPrefs.preferredInput) }

    val foundWords = remember { mutableStateListOf<SolvedWordEntry>() }
    val foundSet = remember { mutableSetOf<String>() }
    var score by remember { mutableIntStateOf(0) }
    var comboStreak by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var lastSubmitMs by remember { mutableLongStateOf(0L) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var feedbackIsError by remember { mutableStateOf(false) }
    var shakeTrigger by remember { mutableIntStateOf(0) }
    var summaryRecord by remember { mutableStateOf<WordMasterRepository.RecordedSessionSummary?>(null) }
    var sessionRecorded by remember { mutableStateOf(false) }
    var allPossibleWords by remember { mutableStateOf<List<String>>(emptyList()) }
    var confettiKey by remember { mutableIntStateOf(0) }

    fun prepareAndStartRound() {
        val nextRack = when {
            !fixedRack.isNullOrBlank() -> fixedRack.uppercase()
            mode == GameMode.DAILY_CHALLENGE -> viewModel.dictionary.generateDailyRack(
                dailyDateKey ?: viewModel.todayDateKey
            )
            else -> viewModel.dictionary.generateSolvableRack(
                seed = System.nanoTime(),
                useRarePack = useRareRack && hasRarePack
            )
        }
        rackString = nextRack
        letters = nextRack.toList()
        selectedIndices = emptyList()
        foundWords.clear()
        foundSet.clear()
        score = 0
        comboStreak = 0
        maxCombo = 0
        lastSubmitMs = 0L
        feedbackMessage = null
        feedbackIsError = false
        secondsRemaining = selectedDuration
        elapsedSec = 0
        summaryRecord = null
        sessionRecorded = false
        allPossibleWords = viewModel.dictionary.findAllValidWords(nextRack)
        countdownSeconds = 3
        roundKey++
        phase = ChallengePhase.COUNTDOWN
    }

    fun finishRound() {
        if (phase == ChallengePhase.SUMMARY) return
        phase = ChallengePhase.SUMMARY
        confettiKey++
        if (score > 0) viewModel.audio.playVictory()
        if (!sessionRecorded) {
            sessionRecorded = true
            val actualDuration = elapsedSec.coerceAtLeast(1)
            scope.launch {
                val res = viewModel.recordSession(
                    result = GameSessionResult(
                        mode = mode,
                        score = score,
                        wordsFound = foundWords.toList(),
                        durationSec = actualDuration,
                        outcome = MatchOutcome.SOLO,
                        dailyDateKey = if (mode == GameMode.DAILY_CHALLENGE) {
                            dailyDateKey ?: viewModel.todayDateKey
                        } else null,
                        tournamentCode = if (mode == GameMode.TOURNAMENT) tournamentCode else null
                    ),
                    maxCombo = maxCombo.coerceAtLeast(1)
                )
                summaryRecord = res.getOrNull()
            }
        }
    }

    // Compute valid words whenever starting a fixed round
    LaunchedEffect(rackString) {
        if (allPossibleWords.isEmpty()) {
            allPossibleWords = viewModel.dictionary.findAllValidWords(rackString)
        }
    }

    // Countdown loop (3 -> 2 -> 1 -> GO!)
    LaunchedEffect(phase, roundKey) {
        if (phase == ChallengePhase.COUNTDOWN) {
            for (s in listOf(3, 2, 1)) {
                countdownSeconds = s
                viewModel.audio.playCountdownTick(isGo = false)
                delay(760L)
            }
            countdownSeconds = 0
            viewModel.audio.playCountdownTick(isGo = true)
            delay(420L)
            secondsRemaining = selectedDuration
            elapsedSec = 0
            phase = ChallengePhase.ACTIVE
        }
    }

    // Active countdown timer
    LaunchedEffect(phase, roundKey) {
        if (phase == ChallengePhase.ACTIVE) {
            while (secondsRemaining > 0 && phase == ChallengePhase.ACTIVE) {
                delay(1000L)
                secondsRemaining--
                elapsedSec++
                if (secondsRemaining in 1..5) {
                    viewModel.audio.playCountdownTick(isGo = false)
                }
            }
            if (phase == ChallengePhase.ACTIVE && secondsRemaining <= 0) {
                finishRound()
            }
        }
    }

    // Auto-clear transient feedback toast
    LaunchedEffect(feedbackMessage) {
        if (feedbackMessage != null) {
            delay(1850L)
            feedbackMessage = null
        }
    }

    fun submitCurrentWord() {
        if (phase != ChallengePhase.ACTIVE) return
        val word = selectedIndices.mapNotNull { letters.getOrNull(it) }.joinToString("").uppercase()
        selectedIndices = emptyList()
        if (word.length < 3) {
            feedbackMessage = "Words must be at least 3 letters"
            feedbackIsError = true
            shakeTrigger++
            viewModel.audio.playWordInvalid()
            return
        }
        val now = System.currentTimeMillis()
        if (now - lastSubmitMs < ScoringEngine.MIN_SUBMISSION_INTERVAL_MS) {
            feedbackMessage = "Slow down slightly!"
            feedbackIsError = true
            return
        }
        if (word in foundSet) {
            feedbackMessage = "$word already found"
            feedbackIsError = true
            comboStreak = 0
            shakeTrigger++
            viewModel.audio.playWordInvalid()
            return
        }
        if (!viewModel.dictionary.canFormWord(word, rackString) || !viewModel.dictionary.isValidWord(word)) {
            feedbackMessage = "$word is not in dictionary"
            feedbackIsError = true
            comboStreak = 0
            shakeTrigger++
            viewModel.audio.playWordInvalid()
            if (audioPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            return
        }

        val isRare = viewModel.dictionary.isRareWord(word)
        comboStreak++
        if (comboStreak > maxCombo) maxCombo = comboStreak
        val deltaMs = if (lastSubmitMs == 0L) Long.MAX_VALUE else now - lastSubmitMs
        lastSubmitMs = now

        val breakdown = ScoringEngine.scoreWord(
            word = word,
            consecutiveStreak = comboStreak,
            isRareWord = isRare,
            msSincePreviousWord = deltaMs
        )
        foundSet.add(word)
        foundWords.add(
            0,
            SolvedWordEntry(
                word = word,
                points = breakdown.totalPoints,
                isRare = breakdown.isRareWord,
                comboStep = comboStreak,
                timestampMs = now
            )
        )
        score += breakdown.totalPoints
        val bonusParts = buildList {
            add("+${breakdown.totalPoints} pts")
            if (breakdown.isRareWord) add("RARE")
            breakdown.multiplierLabel?.let { add(it) }
        }
        feedbackMessage = "$word • ${bonusParts.joinToString(" • ")}"
        feedbackIsError = false
        viewModel.audio.playWordValid(isRare = breakdown.isRareWord, combo = comboStreak)
        if (audioPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    val screenTitle = when (mode) {
        GameMode.DAILY_CHALLENGE -> "Daily • ${dailyDateKey ?: viewModel.todayDateKey}"
        GameMode.TOURNAMENT -> tournamentTitle?.ifBlank { "Tournament $tournamentCode" } ?: "Tournament"
        else -> stringResource(R.string.mode_word_challenge)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Arena Header
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("challenge_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = scheme.onSurface
                        )
                    }
                    Column {
                        Text(
                            text = screenTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (mode == GameMode.TOURNAMENT && !tournamentCode.isNullOrBlank()) {
                            Text(
                                text = "ROOM #$tournamentCode",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                color = scheme.secondary
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (phase == ChallengePhase.ACTIVE) {
                        Surface(
                            onClick = { finishRound() },
                            shape = RoundedCornerShape(10.dp),
                            color = scheme.surfaceContainerHigh,
                            border = BorderStroke(1.dp, scheme.outline),
                            modifier = Modifier.padding(end = 4.dp).testTag("challenge_finish_early")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.Flag, contentDescription = null, tint = ext.warning, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Finish", style = MaterialTheme.typography.labelSmall, color = scheme.onSurface)
                            }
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

            Spacer(Modifier.height(8.dp))

            when (phase) {
                ChallengePhase.SETUP -> {
                    ChallengeSetupPane(
                        selectedDuration = selectedDuration,
                        onSelectDuration = { selectedDuration = it },
                        hasRarePack = hasRarePack,
                        useRareRack = useRareRack,
                        onToggleRareRack = { useRareRack = it },
                        bestScore = viewModel.currentProfile.bestWordChallenge.toInt(),
                        onOpenStore = onOpenStore,
                        onStart = { prepareAndStartRound() }
                    )
                }

                ChallengePhase.COUNTDOWN, ChallengePhase.ACTIVE -> {
                    val isUrgent = secondsRemaining in 1..10 && phase == ChallengePhase.ACTIVE
                    val pulse = rememberInfiniteTransition(label = "timerPulse")
                    val urgentScale by pulse.animateFloat(
                        initialValue = 1f,
                        targetValue = if (isUrgent) 1.09f else 1f,
                        animationSpec = infiniteRepeatable(tween(420), RepeatMode.Reverse),
                        label = "scale"
                    )
                    val timerColor by animateColorAsState(
                        targetValue = if (isUrgent) scheme.error else scheme.primary,
                        label = "timerColor"
                    )

                    // HUD Strip
                    GlassCard(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp),
                        strong = true,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Timer
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.scale(urgentScale)
                                ) {
                                    Icon(Icons.Filled.Timer, contentDescription = null, tint = timerColor, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = formatTime(secondsRemaining),
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 22.sp,
                                        color = timerColor,
                                        modifier = Modifier.testTag("challenge_timer_text")
                                    )
                                }

                                // Combo Pill
                                if (comboStreak >= 2) {
                                    TagPill(
                                        text = "🔥 ×$comboStreak STREAK",
                                        color = ext.warning
                                    )
                                } else {
                                    Text(
                                        text = "${foundWords.size}/${allPossibleWords.size.coerceAtLeast(foundWords.size)} words",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 12.sp,
                                        color = ext.textMuted
                                    )
                                }

                                // Score
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "$score",
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 24.sp,
                                        color = ext.success,
                                        modifier = Modifier.testTag("challenge_score_text")
                                    )
                                    Text("POINTS", style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = ext.textMuted)
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            val fraction = (secondsRemaining.toFloat() / selectedDuration.coerceAtLeast(1)).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { fraction },
                                modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                                color = timerColor,
                                trackColor = scheme.surfaceContainerHighest,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    if (isWideScreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth().widthIn(max = 980.dp).weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Left: Input deck
                            Box(
                                modifier = Modifier.weight(1.15f).fillMaxHeight().verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.Center
                            ) {
                                WordInputDeck(
                                    letters = letters,
                                    selectedIndices = selectedIndices,
                                    inputStyle = inputStyle,
                                    feedbackMessage = feedbackMessage,
                                    feedbackIsError = feedbackIsError,
                                    shakeTrigger = shakeTrigger,
                                    enabled = phase == ChallengePhase.ACTIVE,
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
                                    onSubmit = { submitCurrentWord() },
                                    onToggleInputStyle = { style ->
                                        inputStyle = style
                                        selectedIndices = emptyList()
                                        viewModel.setPreferredInput(style)
                                    },
                                    onWheelStepAudio = { step -> viewModel.audio.playWheelStep(step) }
                                )
                            }

                            // Right: Discovered words feed
                            GlassCard(
                                modifier = Modifier.weight(0.85f).fillMaxHeight(),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Text(
                                        text = "Discovered Words (${foundWords.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = scheme.onSurface
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    if (foundWords.isEmpty()) {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Text(
                                                "Tap tiles or swipe the wheel to score!\n3L=10 • 4L=20 • 5L=35 • 6L=55 • 7L+=100+",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = ext.textMuted,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    } else {
                                        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(foundWords, key = { it.word }) { entry ->
                                                FoundWordRow(entry = entry)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Compact phone vertical layout
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Horizontal discovered words ribbon
                            GlassCard(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Found (${foundWords.size})",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = scheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = "3L:10 • 4L:20 • 5L:35 • 6L:55 • 7+:100+",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 10.sp,
                                            color = ext.textMuted
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    if (foundWords.isEmpty()) {
                                        Text(
                                            text = "Form valid English words from the rack below.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ext.textMuted
                                        )
                                    } else {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(foundWords, key = { it.word }) { entry ->
                                                FoundWordChip(entry)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            WordInputDeck(
                                letters = letters,
                                selectedIndices = selectedIndices,
                                inputStyle = inputStyle,
                                feedbackMessage = feedbackMessage,
                                feedbackIsError = feedbackIsError,
                                shakeTrigger = shakeTrigger,
                                enabled = phase == ChallengePhase.ACTIVE,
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
                                onSubmit = { submitCurrentWord() },
                                onToggleInputStyle = { style ->
                                    inputStyle = style
                                    selectedIndices = emptyList()
                                    viewModel.setPreferredInput(style)
                                },
                                onWheelStepAudio = { step -> viewModel.audio.playWheelStep(step) }
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }

                ChallengePhase.SUMMARY -> {
                    val missedTopWords = remember(allPossibleWords, foundWords.size) {
                        allPossibleWords.filter { it !in foundSet }.take(14)
                    }
                    ChallengeSummaryPane(
                        mode = mode,
                        score = score,
                        foundWords = foundWords,
                        maxCombo = maxCombo,
                        missedTopWords = missedTopWords,
                        summary = summaryRecord,
                        canPlayAgain = mode == GameMode.WORD_CHALLENGE || mode == GameMode.TOURNAMENT,
                        onPlayAgain = { prepareAndStartRound() },
                        onDone = onBack
                    )
                }
            }
        }

        if (phase == ChallengePhase.COUNTDOWN) {
            CountdownOverlay(
                secondsLeft = countdownSeconds,
                subtitle = when (mode) {
                    GameMode.DAILY_CHALLENGE -> "DAILY SEED LOCKED"
                    GameMode.TOURNAMENT -> "TOURNAMENT ROUND"
                    else -> "WORD CHALLENGE"
                }
            )
        }

        if (phase == ChallengePhase.SUMMARY && score > 0) {
            ConfettiCelebrationOverlay(triggerKey = confettiKey)
        }
    }
}

@Composable
private fun ChallengeSetupPane(
    selectedDuration: Int,
    onSelectDuration: (Int) -> Unit,
    hasRarePack: Boolean,
    useRareRack: Boolean,
    onToggleRareRack: (Boolean) -> Unit,
    bestScore: Int,
    onOpenStore: () -> Unit,
    onStart: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 560.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TagPill(text = "PERSONAL BEST • $bestScore", color = scheme.primary)
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = scheme.primary)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Classic Anagram Sprint",
                    style = MaterialTheme.typography.headlineMedium,
                    color = scheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Discover as many valid English words as you can using tap tiles or the circular swipe wheel. Chain consecutive words for streak multipliers and hunt rare vocabulary!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                Text("Round Timer", style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(60, 90, 120).forEach { sec ->
                        val selected = selectedDuration == sec
                        Surface(
                            onClick = { onSelectDuration(sec) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) scheme.primary.copy(alpha = 0.22f) else scheme.surfaceContainerHigh,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) scheme.primary else scheme.outline
                            ),
                            modifier = Modifier.weight(1f).height(52.dp).testTag("duration_${sec}_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${sec}s",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = if (selected) scheme.primary else scheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Scoring Reference Card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Scoring Table", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("3L" to "10", "4L" to "20", "5L" to "35", "6L" to "55", "7L+" to "100+").forEach { (len, pts) ->
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(scheme.surfaceContainerHigh)
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(len, style = MaterialTheme.typography.labelSmall, color = ext.textMuted)
                            Text(
                                pts,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (len == "7L+") ext.warning else scheme.primary
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "+ Streak combo multiplier (up to ×2.0)  •  +25 Rare dictionary bonus  •  +10 J/Q/X/Z tiles",
                    style = MaterialTheme.typography.bodySmall,
                    color = ext.textMuted
                )
            }
        }

        // Rare Lexicon Pack toggle (Pro Store preview integration)
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            onClick = if (!hasRarePack) onOpenStore else null
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = if (hasRarePack) Icons.Filled.AutoAwesome else Icons.Filled.Lock,
                        contentDescription = null,
                        tint = ext.warning,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Rare Lexicon Racks",
                            style = MaterialTheme.typography.titleSmall,
                            color = scheme.onSurface
                        )
                        Text(
                            text = if (hasRarePack) "High-value J/Q/X/Z letter pools"
                            else "Unlock free preview in Pro Store",
                            style = MaterialTheme.typography.bodySmall,
                            color = ext.textMuted
                        )
                    }
                }
                if (hasRarePack) {
                    Switch(
                        checked = useRareRack,
                        onCheckedChange = onToggleRareRack,
                        modifier = Modifier.testTag("rare_rack_switch")
                    )
                } else {
                    TagPill(text = "STORE", color = ext.warning)
                }
            }
        }

        NeonGradientButton(
            text = "Start Word Challenge",
            icon = Icons.Filled.PlayArrow,
            onClick = onStart,
            modifier = Modifier.fillMaxWidth(),
            height = 56.dp,
            testTag = "start_challenge_button"
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChallengeSummaryPane(
    mode: GameMode,
    score: Int,
    foundWords: List<SolvedWordEntry>,
    maxCombo: Int,
    missedTopWords: List<String>,
    summary: WordMasterRepository.RecordedSessionSummary?,
    canPlayAgain: Boolean,
    onPlayAgain: () -> Unit,
    onDone: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val bestWord = foundWords.maxWithOrNull(compareBy<SolvedWordEntry> { it.word.length }.thenBy { it.points })

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(scheme.primary, scheme.secondary))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = when (mode) {
                        GameMode.DAILY_CHALLENGE -> "Daily Challenge Complete!"
                        GameMode.TOURNAMENT -> "Tournament Score Submitted!"
                        else -> "Round Complete!"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$score PTS",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 42.sp,
                    color = ext.success
                )
                if (summary != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TagPill(text = "+${summary.xpGained} XP", color = scheme.primary)
                        if (summary.leveledUp) {
                            TagPill(text = "LEVEL UP → ${summary.newLevel}!", color = ext.warning)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMiniTile("Words", "${foundWords.size}", scheme.primary, Modifier.weight(1f))
                    StatMiniTile("Max Streak", "×$maxCombo", ext.warning, Modifier.weight(1f))
                    StatMiniTile("Best Word", bestWord?.word ?: "—", scheme.secondary, Modifier.weight(1f))
                }
            }
        }

        if (summary != null && summary.newlyUnlockedAchievements.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Achievements Unlocked!", style = MaterialTheme.typography.titleMedium, color = ext.warning)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        summary.newlyUnlockedAchievements.forEach { id ->
                            val title = PuzzleCatalog.achievements.firstOrNull { it.id == id }?.title ?: id
                            TagPill(text = "★ $title", color = ext.warning)
                        }
                    }
                }
            }
        }

        if (missedTopWords.isNotEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text("Top Missed Words", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        missedTopWords.forEach { w ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = scheme.surfaceContainerHigh,
                                border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.6f))
                            ) {
                                Text(
                                    text = w,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 12.sp,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onDone,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.weight(1f).height(52.dp).testTag("summary_done_button")
            ) {
                Text(stringResource(R.string.action_done))
            }
            if (canPlayAgain) {
                NeonGradientButton(
                    text = stringResource(R.string.action_play_again),
                    icon = Icons.Filled.Refresh,
                    onClick = onPlayAgain,
                    modifier = Modifier.weight(1f),
                    height = 52.dp,
                    testTag = "summary_play_again_button"
                )
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun FoundWordChip(entry: SolvedWordEntry) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val tint = if (entry.isRare) ext.warning else scheme.primary
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text(
                text = entry.word,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = scheme.onSurface
            )
            Text(
                text = "+${entry.points}",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = tint
            )
        }
    }
}

@Composable
private fun FoundWordRow(entry: SolvedWordEntry) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceContainerHigh.copy(alpha = 0.7f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = entry.word,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = scheme.onSurface
            )
            if (entry.isRare) {
                TagPill("RARE", ext.warning)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            if (entry.comboStep >= 3) {
                Icon(Icons.Filled.LocalFireDepartment, contentDescription = null, tint = ext.warning, modifier = Modifier.size(14.dp))
            }
            Text(
                text = "+${entry.points}",
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = ext.success
            )
        }
    }
}

private fun formatTime(seconds: Int): String {
    val s = seconds.coerceAtLeast(0)
    val min = s / 60
    val rem = s % 60
    return if (min > 0) "%d:%02d".format(min, rem) else "${rem}s"
}
