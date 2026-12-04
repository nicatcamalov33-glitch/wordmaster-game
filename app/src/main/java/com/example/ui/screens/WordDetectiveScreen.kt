package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AudioPreferences
import com.example.domain.DetectiveDifficulty
import com.example.domain.DetectivePuzzle
import com.example.domain.GameMode
import com.example.domain.GameSessionResult
import com.example.domain.MatchOutcome
import com.example.domain.PuzzleCatalog
import com.example.domain.SolvedWordEntry
import com.example.domain.StoreSkus
import com.example.ui.AppViewModel
import com.example.ui.components.AudioQuickControls
import com.example.ui.components.CompactQwertyKeyboard
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.GlassCard
import com.example.ui.components.KeyHintState
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.TagPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WordMasterThemeExtras
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class DetectiveGuess(
    val text: String,
    val states: List<KeyHintState>
)

private const val MAX_ATTEMPTS = 5

@Composable
fun WordDetectiveScreen(
    viewModel: AppViewModel,
    audioPrefs: AudioPreferences,
    unlockedDetectiveLevel: Int,
    onOpenStore: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    var selectedPack by remember { mutableStateOf(PuzzleCatalog.PACK_STANDARD) }
    val packPuzzles = remember(selectedPack) {
        PuzzleCatalog.allDetectivePuzzles.filter { it.packId == selectedPack }
    }
    var puzzleIndex by remember(selectedPack) {
        val defaultIdx = if (selectedPack == PuzzleCatalog.PACK_STANDARD) {
            (unlockedDetectiveLevel - 1).coerceIn(0, (packPuzzles.size - 1).coerceAtLeast(0))
        } else 0
        mutableIntStateOf(defaultIdx)
    }

    val puzzle: DetectivePuzzle = packPuzzles.getOrElse(puzzleIndex) { PuzzleCatalog.allDetectivePuzzles.first() }
    val targetWord = puzzle.word.uppercase()

    var currentInput by remember(puzzle.id) { mutableStateOf("") }
    val guesses = remember(puzzle.id) { mutableStateListOf<DetectiveGuess>() }
    var hintStage by remember(puzzle.id) { mutableIntStateOf(0) } // 0..3 progressive hints
    var solved by remember(puzzle.id) { mutableStateOf(false) }
    var failed by remember(puzzle.id) { mutableStateOf(false) }
    var feedback by remember(puzzle.id) { mutableStateOf<String?>(null) }
    var shakeTrigger by remember(puzzle.id) { mutableIntStateOf(0) }
    var solveStreak by remember { mutableIntStateOf(0) }
    var earnedPoints by remember(puzzle.id) { mutableIntStateOf(0) }
    var confettiKey by remember { mutableIntStateOf(0) }
    var startTimeMs by remember(puzzle.id) { mutableStateOf(System.currentTimeMillis()) }

    val keyStates = remember(guesses.size, puzzle.id) {
        val map = mutableMapOf<Char, KeyHintState>()
        for (g in guesses) {
            g.text.forEachIndexed { i, ch ->
                val next = g.states.getOrElse(i) { KeyHintState.ABSENT }
                val prev = map[ch]
                val priority = { s: KeyHintState ->
                    when (s) {
                        KeyHintState.EXACT -> 3
                        KeyHintState.MISPLACED -> 2
                        KeyHintState.ABSENT -> 1
                        KeyHintState.DEFAULT -> 0
                    }
                }
                if (prev == null || priority(next) > priority(prev)) {
                    map[ch] = next
                }
            }
        }
        map
    }

    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            for (dx in listOf(-12f, 12f, -8f, 8f, -4f, 4f, 0f)) {
                shakeAnim.animateTo(dx, tween(32))
            }
        }
    }

    fun evaluateGuess(guess: String, target: String): List<KeyHintState> {
        val result = MutableList(target.length) { KeyHintState.ABSENT }
        val remaining = IntArray(26)
        for (i in target.indices) {
            if (guess[i] == target[i]) {
                result[i] = KeyHintState.EXACT
            } else {
                remaining[target[i] - 'A']++
            }
        }
        for (i in target.indices) {
            if (result[i] == KeyHintState.EXACT) continue
            val idx = guess[i] - 'A'
            if (idx in 0..25 && remaining[idx] > 0) {
                result[i] = KeyHintState.MISPLACED
                remaining[idx]--
            }
        }
        return result
    }

    fun submitGuess() {
        if (solved || failed) return
        if (currentInput.length < targetWord.length) {
            feedback = "Enter all ${targetWord.length} letters"
            shakeTrigger++
            viewModel.audio.playWordInvalid()
            return
        }
        val clean = currentInput.uppercase()
        val states = evaluateGuess(clean, targetWord)
        guesses.add(DetectiveGuess(clean, states))
        currentInput = ""

        if (clean == targetWord) {
            solved = true
            solveStreak++
            val hintPenalty = hintStage * 30
            val attemptBonus = (MAX_ATTEMPTS - guesses.size) * 20
            val streakBonus = (solveStreak - 1) * 15
            val total = (puzzle.difficulty.basePoints - hintPenalty + attemptBonus + streakBonus).coerceAtLeast(40)
            earnedPoints = total
            confettiKey++
            feedback = "Case cracked! +$total pts"
            viewModel.audio.playVictory()
            if (audioPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)

            val elapsed = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(2)
            scope.launch {
                viewModel.recordSession(
                    result = GameSessionResult(
                        mode = GameMode.WORD_DETECTIVE,
                        score = total,
                        wordsFound = listOf(
                            SolvedWordEntry(
                                word = targetWord,
                                points = total,
                                isRare = puzzle.difficulty == DetectiveDifficulty.GRANDMASTER ||
                                    puzzle.packId == StoreSkus.PACK_RARE_LEXICON
                            )
                        ),
                        durationSec = elapsed,
                        outcome = MatchOutcome.WIN,
                        detectiveLevelCompleted = if (puzzle.packId == PuzzleCatalog.PACK_STANDARD) {
                            puzzle.levelNumber
                        } else null
                    ),
                    maxCombo = solveStreak
                )
            }
        } else if (guesses.size >= MAX_ATTEMPTS) {
            failed = true
            solveStreak = 0
            feedback = "Out of guesses — the word was $targetWord"
            viewModel.audio.playWordInvalid()
        } else {
            val exactCount = states.count { it == KeyHintState.EXACT }
            feedback = "$exactCount exact match${if (exactCount == 1) "" else "es"} • ${MAX_ATTEMPTS - guesses.size} left"
            shakeTrigger++
            viewModel.audio.playWordInvalid()
        }
    }

    fun maskedPattern(): String = targetWord.mapIndexed { idx, ch ->
        if (idx == 0 || idx == targetWord.lastIndex || idx == targetWord.length / 2) ch else '_'
    }.joinToString(" ")

    val hasLiterary = viewModel.isUnlocked(StoreSkus.PACK_LITERARY)
    val hasRare = viewModel.isUnlocked(StoreSkus.PACK_RARE_LEXICON)

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detective_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = scheme.onSurface
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.mode_word_detective),
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Level ${puzzle.levelNumber} • ${puzzle.difficulty.label} • Streak $solveStreak",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.warning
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

            // Pack selector tabs
            LazyRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val packs = listOf(
                    Triple(PuzzleCatalog.PACK_STANDARD, "Standard (20)", true),
                    Triple(StoreSkus.PACK_LITERARY, "Literary (8)", hasLiterary),
                    Triple(StoreSkus.PACK_RARE_LEXICON, "Rare Lexicon (8)", hasRare)
                )
                itemsIndexed(packs) { _, (packId, label, unlocked) ->
                    val selected = selectedPack == packId
                    Surface(
                        onClick = {
                            if (unlocked) selectedPack = packId else onOpenStore()
                        },
                        shape = RoundedCornerShape(50),
                        color = if (selected) ext.warning.copy(alpha = 0.22f) else scheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (selected) ext.warning else scheme.outline),
                        modifier = Modifier.height(36.dp).testTag("detective_pack_$packId")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (!unlocked) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = ext.textMuted, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ext.warning else scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Level pills
            LazyRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(packPuzzles) { idx, item ->
                    val active = idx == puzzleIndex
                    val completed = selectedPack == PuzzleCatalog.PACK_STANDARD && item.levelNumber < unlockedDetectiveLevel
                    Surface(
                        onClick = { puzzleIndex = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            active -> scheme.primary.copy(alpha = 0.26f)
                            completed -> ext.successContainer
                            else -> scheme.surfaceContainerHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            when {
                                active -> scheme.primary
                                completed -> ext.success.copy(alpha = 0.6f)
                                else -> scheme.outline.copy(alpha = 0.5f)
                            }
                        ),
                        modifier = Modifier.size(34.dp).testTag("detective_level_${idx + 1}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${item.levelNumber}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    active -> scheme.primary
                                    completed -> ext.success
                                    else -> scheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main scrollable board
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Clue & Progressive Hints Card
                GlassCard(strong = true, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Search, contentDescription = null, tint = ext.warning, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "CLUE • ${targetWord.length} LETTERS",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.warning
                                )
                            }
                            Surface(
                                onClick = {
                                    if (hintStage < 3 && !solved && !failed) {
                                        hintStage++
                                        viewModel.audio.playHint()
                                    }
                                },
                                enabled = hintStage < 3 && !solved && !failed,
                                shape = RoundedCornerShape(10.dp),
                                color = ext.warning.copy(alpha = if (hintStage < 3) 0.2f else 0.08f),
                                border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.55f)),
                                modifier = Modifier.testTag("detective_hint_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = ext.warning, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (hintStage < 3) "Hint ${hintStage + 1}/3 (-30)" else "All Hints",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ext.warning
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = puzzle.primaryClue,
                            style = MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurface
                        )
                        AnimatedVisibility(visible = hintStage >= 1, enter = fadeIn()) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Hint 1 (Category): ${puzzle.categoryHint}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.primary
                                )
                                if (hintStage >= 2) {
                                    Text(
                                        text = "Hint 2 (Synonym): ${puzzle.synonymHint}  •  Starts '${targetWord.first()}', ends '${targetWord.last()}'",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.secondary
                                    )
                                }
                                if (hintStage >= 3) {
                                    Text(
                                        text = "Hint 3 (Pattern): ${maskedPattern()}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ext.warning
                                    )
                                }
                            }
                        }
                    }
                }

                // Attempt grid rows (5 attempts)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset { IntOffset(shakeAnim.value.roundToInt(), 0) },
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val slotSize = when {
                        targetWord.length >= 9 -> 34.dp
                        targetWord.length >= 8 -> 38.dp
                        targetWord.length >= 7 -> 42.dp
                        else -> 48.dp
                    }
                    for (row in 0 until MAX_ATTEMPTS) {
                        val past = guesses.getOrNull(row)
                        val isCurrent = row == guesses.size && !solved && !failed
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (col in targetWord.indices) {
                                val ch = when {
                                    past != null -> past.text[col].toString()
                                    isCurrent && col < currentInput.length -> currentInput[col].toString()
                                    else -> ""
                                }
                                val cellState = past?.states?.getOrNull(col) ?: KeyHintState.DEFAULT
                                val bg = when (cellState) {
                                    KeyHintState.EXACT -> ext.successContainer
                                    KeyHintState.MISPLACED -> ext.warningContainer
                                    KeyHintState.ABSENT -> scheme.surfaceContainerLowest
                                    KeyHintState.DEFAULT -> if (isCurrent && col == currentInput.length) {
                                        scheme.primary.copy(alpha = 0.16f)
                                    } else {
                                        ext.glassSurface
                                    }
                                }
                                val border = when (cellState) {
                                    KeyHintState.EXACT -> ext.success
                                    KeyHintState.MISPLACED -> ext.warning
                                    KeyHintState.ABSENT -> scheme.outlineVariant
                                    KeyHintState.DEFAULT -> if (isCurrent && col <= currentInput.length) {
                                        scheme.primary
                                    } else {
                                        scheme.outline.copy(alpha = 0.55f)
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .size(slotSize)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .border(if (isCurrent && col == currentInput.length) 2.dp else 1.2.dp, border, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ch,
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (targetWord.length >= 8) 17.sp else 20.sp,
                                        color = when (cellState) {
                                            KeyHintState.EXACT -> ext.success
                                            KeyHintState.MISPLACED -> ext.warning
                                            else -> scheme.onSurface
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Feedback message
                if (!feedback.isNullOrBlank()) {
                    Text(
                        text = feedback.orEmpty(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (solved) ext.success else if (failed) scheme.error else scheme.primary,
                        textAlign = TextAlign.Center
                    )
                }

                // Completion controls
                if (solved || failed) {
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                if (solved) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ext.success, modifier = Modifier.size(24.dp))
                                    Spacer(Modifier.width(8.dp))
                                }
                                Column {
                                    Text(
                                        text = if (solved) "Solved! +$earnedPoints pts" else "Answer: $targetWord",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (solved) ext.success else scheme.error
                                    )
                                    Text(
                                        text = if (puzzleIndex < packPuzzles.lastIndex) "Advance to next mystery" else "Pack finished!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ext.textMuted
                                    )
                                }
                            }
                            if (failed) {
                                OutlinedButton(
                                    onClick = {
                                        guesses.clear()
                                        currentInput = ""
                                        failed = false
                                        feedback = null
                                        startTimeMs = System.currentTimeMillis()
                                    },
                                    modifier = Modifier.testTag("detective_retry_button")
                                ) {
                                    Text(stringResource(R.string.action_retry))
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            NeonGradientButton(
                                text = if (puzzleIndex < packPuzzles.lastIndex) "Next" else "Done",
                                icon = Icons.AutoMirrored.Filled.ArrowForward,
                                onClick = {
                                    if (puzzleIndex < packPuzzles.lastIndex) {
                                        puzzleIndex++
                                    } else {
                                        onBack()
                                    }
                                },
                                height = 46.dp,
                                testTag = "detective_next_button"
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // On-screen dark QWERTY keyboard
            CompactQwertyKeyboard(
                onKeyPress = { ch ->
                    if (!solved && !failed && currentInput.length < targetWord.length) {
                        currentInput += ch
                        viewModel.audio.playTileTap()
                        if (audioPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                },
                onBackspace = {
                    if (!solved && !failed && currentInput.isNotEmpty()) {
                        currentInput = currentInput.dropLast(1)
                        viewModel.audio.playTileTap()
                    }
                },
                onEnter = { submitGuess() },
                keyStates = keyStates,
                enabled = !solved && !failed,
                enterEnabled = currentInput.length == targetWord.length,
                modifier = Modifier.widthIn(max = 640.dp).padding(bottom = 6.dp)
            )
        }

        if (solved) {
            ConfettiCelebrationOverlay(triggerKey = confettiKey)
        }
    }
}
