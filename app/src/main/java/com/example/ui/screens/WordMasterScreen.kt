package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.AudioPreferences
import com.example.domain.CrosswordDifficulty
import com.example.domain.CrosswordDirection
import com.example.domain.CrosswordPuzzle
import com.example.domain.CrosswordWord
import com.example.domain.GameMode
import com.example.domain.GameSessionResult
import com.example.domain.MatchOutcome
import com.example.domain.PuzzleCatalog
import com.example.domain.ScoringEngine
import com.example.domain.SolvedWordEntry
import com.example.domain.StoreSkus
import com.example.ui.AppViewModel
import com.example.ui.components.AudioQuickControls
import com.example.ui.components.CompactQwertyKeyboard
import com.example.ui.components.ConfettiCelebrationOverlay
import com.example.ui.components.GlassCard
import com.example.ui.components.TagPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WordMasterThemeExtras
import kotlinx.coroutines.launch

private enum class CrosswordFilterTab(val label: String) {
    EASY("Easy • 5×5"),
    MEDIUM("Medium • 7×7"),
    HARD("Hard • 9×9"),
    SCIFI("Sci-Fi Pro")
}

@Composable
fun WordMasterScreen(
    viewModel: AppViewModel,
    audioPrefs: AudioPreferences,
    solvedIds: List<String>,
    isWideScreen: Boolean,
    onOpenStore: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    val hasSciFi = viewModel.isUnlocked(StoreSkus.PACK_SCIFI_CROSSWORD)

    var activeTab by remember { mutableStateOf(CrosswordFilterTab.EASY) }
    val filteredPuzzles = remember(activeTab) {
        when (activeTab) {
            CrosswordFilterTab.EASY -> PuzzleCatalog.allCrosswordPuzzles.filter {
                it.packId == PuzzleCatalog.PACK_STANDARD && it.difficulty == CrosswordDifficulty.EASY
            }
            CrosswordFilterTab.MEDIUM -> PuzzleCatalog.allCrosswordPuzzles.filter {
                it.packId == PuzzleCatalog.PACK_STANDARD && it.difficulty == CrosswordDifficulty.MEDIUM
            }
            CrosswordFilterTab.HARD -> PuzzleCatalog.allCrosswordPuzzles.filter {
                it.packId == PuzzleCatalog.PACK_STANDARD && it.difficulty == CrosswordDifficulty.HARD
            }
            CrosswordFilterTab.SCIFI -> PuzzleCatalog.allCrosswordPuzzles.filter {
                it.packId == StoreSkus.PACK_SCIFI_CROSSWORD
            }
        }
    }

    var selectedPuzzleId by remember(activeTab) {
        mutableStateOf(filteredPuzzles.firstOrNull()?.id ?: PuzzleCatalog.allCrosswordPuzzles.first().id)
    }
    val puzzle: CrosswordPuzzle = remember(selectedPuzzleId) {
        PuzzleCatalog.allCrosswordPuzzles.firstOrNull { it.id == selectedPuzzleId }
            ?: PuzzleCatalog.allCrosswordPuzzles.first()
    }
    val solution = remember(puzzle.id) { puzzle.solutionGrid() }
    val cellNumbers = remember(puzzle.id) {
        val map = mutableMapOf<Pair<Int, Int>, Int>()
        puzzle.words.forEach { w ->
            val key = w.row to w.col
            val existing = map[key]
            if (existing == null || w.number < existing) map[key] = w.number
        }
        map
    }

    val userEntries = remember(puzzle.id) { mutableStateMapOf<Pair<Int, Int>, Char>() }
    val revealedCells = remember(puzzle.id) { mutableStateMapOf<Pair<Int, Int>, Boolean>() }
    val wrongCells = remember(puzzle.id) { mutableStateMapOf<Pair<Int, Int>, Boolean>() }

    var activeWord by remember(puzzle.id) { mutableStateOf(puzzle.words.first()) }
    var selectedCell by remember(puzzle.id) { mutableStateOf(puzzle.words.first().row to puzzle.words.first().col) }
    var revealsUsed by remember(puzzle.id) { mutableIntStateOf(0) }
    var isSolved by remember(puzzle.id) { mutableStateOf(false) }
    var earnedScore by remember(puzzle.id) { mutableIntStateOf(0) }
    var statusBanner by remember(puzzle.id) { mutableStateOf<String?>(null) }
    var confettiKey by remember(puzzle.id) { mutableIntStateOf(0) }
    var startTimeMs by remember(puzzle.id) { mutableStateOf(System.currentTimeMillis()) }

    fun cellsOf(word: CrosswordWord): List<Pair<Int, Int>> = List(word.word.length) { i ->
        if (word.direction == CrosswordDirection.ACROSS) word.row to (word.col + i)
        else (word.row + i) to word.col
    }

    fun wordsContaining(r: Int, c: Int): List<CrosswordWord> =
        puzzle.words.filter { (r to c) in cellsOf(it) }

    fun checkCompletion(showErrors: Boolean) {
        wrongCells.clear()
        var totalLetters = 0
        var filledCorrect = 0
        var wrongCount = 0
        for (r in 0 until puzzle.rows) {
            for (c in 0 until puzzle.cols) {
                val sol = solution[r][c]
                if (sol != '#') {
                    totalLetters++
                    val entered = userEntries[r to c]
                    if (entered == sol) {
                        filledCorrect++
                    } else if (showErrors && entered != null) {
                        wrongCells[r to c] = true
                        wrongCount++
                    }
                }
            }
        }
        if (filledCorrect == totalLetters && totalLetters > 0 && !isSolved) {
            isSolved = true
            val wordSum = puzzle.words.sumOf { ScoringEngine.basePointsForLength(it.word.length) }
            val penalty = revealsUsed * 25
            val total = (puzzle.difficulty.bonusPoints + wordSum - penalty).coerceAtLeast(80)
            earnedScore = total
            confettiKey++
            statusBanner = "Crossword Mastered! +$total pts"
            viewModel.audio.playVictory()
            if (audioPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.LongPress)

            val elapsed = ((System.currentTimeMillis() - startTimeMs) / 1000L).toInt().coerceAtLeast(5)
            scope.launch {
                viewModel.recordSession(
                    result = GameSessionResult(
                        mode = GameMode.WORD_MASTER,
                        score = total,
                        wordsFound = puzzle.words.map { w ->
                            SolvedWordEntry(
                                word = w.word.uppercase(),
                                points = ScoringEngine.basePointsForLength(w.word.length),
                                isRare = viewModel.dictionary.isRareWord(w.word)
                            )
                        },
                        durationSec = elapsed,
                        outcome = MatchOutcome.WIN,
                        crosswordSolvedId = puzzle.id
                    ),
                    maxCombo = puzzle.words.size.coerceAtMost(10)
                )
            }
        } else if (showErrors) {
            statusBanner = if (wrongCount > 0) {
                "$wrongCount incorrect letter${if (wrongCount == 1) "" else "s"} highlighted"
            } else {
                "$filledCorrect / $totalLetters correct so far — keep going!"
            }
            if (wrongCount > 0) viewModel.audio.playWordInvalid() else viewModel.audio.playHint()
        }
    }

    fun selectCell(r: Int, c: Int) {
        if (solution[r][c] == '#') return
        val candidates = wordsContaining(r, c)
        if (candidates.isEmpty()) return
        if (selectedCell == (r to c) && candidates.size > 1) {
            activeWord = candidates.firstOrNull { it.direction != activeWord.direction } ?: candidates.first()
        } else if (activeWord !in candidates) {
            activeWord = candidates.firstOrNull { it.direction == activeWord.direction } ?: candidates.first()
        }
        selectedCell = r to c
        viewModel.audio.playTileTap()
    }

    fun typeLetter(ch: Char) {
        if (isSolved) return
        val (r, c) = selectedCell
        if (solution[r][c] == '#') return
        userEntries[r to c] = ch.uppercaseChar()
        wrongCells.remove(r to c)
        statusBanner = null
        viewModel.audio.playTileTap()
        if (audioPrefs.hapticsEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)

        val span = cellsOf(activeWord)
        val idx = span.indexOf(selectedCell)
        if (idx in 0 until span.lastIndex) {
            selectedCell = span[idx + 1]
        }
        checkCompletion(showErrors = false)
    }

    fun backspace() {
        if (isSolved) return
        val current = userEntries[selectedCell]
        if (current != null && revealedCells[selectedCell] != true) {
            userEntries.remove(selectedCell)
            wrongCells.remove(selectedCell)
        } else {
            val span = cellsOf(activeWord)
            val idx = span.indexOf(selectedCell)
            if (idx > 0) {
                val prev = span[idx - 1]
                selectedCell = prev
                if (revealedCells[prev] != true) {
                    userEntries.remove(prev)
                    wrongCells.remove(prev)
                }
            }
        }
        viewModel.audio.playTileTap()
    }

    fun revealSelectedLetter() {
        if (isSolved) return
        val (r, c) = selectedCell
        val sol = solution[r][c]
        if (sol == '#') return
        if (userEntries[r to c] != sol) {
            userEntries[r to c] = sol
            revealedCells[r to c] = true
            wrongCells.remove(r to c)
            revealsUsed++
            viewModel.audio.playHint()
            checkCompletion(showErrors = false)
        }
    }

    fun stepClue(delta: Int) {
        val idx = puzzle.words.indexOf(activeWord).coerceAtLeast(0)
        val next = puzzle.words[(idx + delta + puzzle.words.size) % puzzle.words.size]
        activeWord = next
        selectedCell = next.row to next.col
        viewModel.audio.playTileTap()
    }

    val activeSpan = remember(activeWord) { cellsOf(activeWord).toSet() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().widthIn(max = 1000.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("master_back_button")) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = scheme.onSurface
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.mode_word_master),
                            style = MaterialTheme.typography.titleLarge,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "${puzzle.title} • ${puzzle.difficulty.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = ext.success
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

            // Difficulty / Pack tabs
            LazyRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 1000.dp).padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CrosswordFilterTab.entries) { tab ->
                    val locked = tab == CrosswordFilterTab.SCIFI && !hasSciFi
                    val selected = activeTab == tab
                    Surface(
                        onClick = { if (locked) onOpenStore() else activeTab = tab },
                        shape = RoundedCornerShape(50),
                        color = if (selected) ext.success.copy(alpha = 0.22f) else scheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, if (selected) ext.success else scheme.outline),
                        modifier = Modifier.height(34.dp).testTag("cw_tab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (locked) {
                                Icon(Icons.Filled.Lock, contentDescription = null, tint = ext.textMuted, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ext.success else scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Puzzle selector pills within tab
            LazyRow(
                modifier = Modifier.fillMaxWidth().widthIn(max = 1000.dp).padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredPuzzles, key = { it.id }) { p ->
                    val selected = p.id == puzzle.id
                    val done = p.id in solvedIds
                    Surface(
                        onClick = { selectedPuzzleId = p.id },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) scheme.primary.copy(alpha = 0.22f) else scheme.surfaceContainer,
                        border = BorderStroke(1.dp, if (selected) scheme.primary else scheme.outline.copy(alpha = 0.6f)),
                        modifier = Modifier.height(32.dp).testTag("cw_puzzle_${p.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (done) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ext.success, modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = p.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) scheme.primary else scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Main adaptive workspace
            if (isWideScreen) {
                Row(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 1000.dp).weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1.1f).fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        CrosswordGridBoard(
                            puzzle = puzzle,
                            solution = solution,
                            cellNumbers = cellNumbers,
                            userEntries = userEntries,
                            revealedCells = revealedCells,
                            wrongCells = wrongCells,
                            selectedCell = selectedCell,
                            activeSpan = activeSpan,
                            onSelectCell = ::selectCell,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        )
                        Spacer(Modifier.height(6.dp))
                        CompactQwertyKeyboard(
                            onKeyPress = ::typeLetter,
                            onBackspace = ::backspace,
                            enabled = !isSolved
                        )
                    }

                    GlassCard(
                        modifier = Modifier.weight(0.9f).fillMaxHeight(),
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            CrosswordActionBar(
                                isSolved = isSolved,
                                revealsUsed = revealsUsed,
                                onCheck = { checkCompletion(showErrors = true) },
                                onReveal = ::revealSelectedLetter,
                                onClear = {
                                    userEntries.clear()
                                    revealedCells.clear()
                                    wrongCells.clear()
                                    statusBanner = null
                                }
                            )
                            if (!statusBanner.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = statusBanner.orEmpty(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isSolved) ext.success else ext.warning
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Clues", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                            Spacer(Modifier.height(6.dp))
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(puzzle.words) { w ->
                                    val isCurrent = w == activeWord
                                    val dirTag = if (w.direction == CrosswordDirection.ACROSS) "A" else "D"
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isCurrent) scheme.primary.copy(alpha = 0.2f) else scheme.surfaceContainerHigh.copy(alpha = 0.5f))
                                            .clickable {
                                                activeWord = w
                                                selectedCell = w.row to w.col
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "${w.number}$dirTag",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            color = if (isCurrent) scheme.primary else ext.warning,
                                            modifier = Modifier.width(30.dp)
                                        )
                                        Text(
                                            text = "${w.clue} (${w.word.length})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (isCurrent) scheme.onSurface else scheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // Compact phone vertical layout
                Column(
                    modifier = Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CrosswordActionBar(
                        isSolved = isSolved,
                        revealsUsed = revealsUsed,
                        onCheck = { checkCompletion(showErrors = true) },
                        onReveal = ::revealSelectedLetter,
                        onClear = {
                            userEntries.clear()
                            revealedCells.clear()
                            wrongCells.clear()
                            statusBanner = null
                        }
                    )

                    if (!statusBanner.isNullOrBlank()) {
                        TagPill(
                            text = statusBanner.orEmpty(),
                            color = if (isSolved) ext.success else ext.warning
                        )
                    }

                    CrosswordGridBoard(
                        puzzle = puzzle,
                        solution = solution,
                        cellNumbers = cellNumbers,
                        userEntries = userEntries,
                        revealedCells = revealedCells,
                        wrongCells = wrongCells,
                        selectedCell = selectedCell,
                        activeSpan = activeSpan,
                        onSelectCell = ::selectCell,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Active Clue Banner with Prev/Next navigation
                    GlassCard(
                        strong = true,
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { stepClue(-1) }, modifier = Modifier.testTag("cw_prev_clue")) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous clue", tint = scheme.primary)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                val dirLabel = if (activeWord.direction == CrosswordDirection.ACROSS) "ACROSS" else "DOWN"
                                Text(
                                    text = "${activeWord.number} $dirLabel • ${activeWord.word.length} LETTERS",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.primary
                                )
                                Text(
                                    text = activeWord.clue,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { stepClue(1) }, modifier = Modifier.testTag("cw_next_clue")) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next clue", tint = scheme.primary)
                            }
                        }
                    }

                    if (isSolved) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ext.success)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Grid Complete! +$earnedScore pts", style = MaterialTheme.typography.titleMedium, color = ext.success)
                                }
                                Text(
                                    text = "SOLVED",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ext.success
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                CompactQwertyKeyboard(
                    onKeyPress = ::typeLetter,
                    onBackspace = ::backspace,
                    enabled = !isSolved,
                    modifier = Modifier.widthIn(max = 640.dp).padding(bottom = 4.dp)
                )
            }
        }

        if (isSolved) {
            ConfettiCelebrationOverlay(triggerKey = confettiKey)
        }
    }
}

@Composable
private fun CrosswordActionBar(
    isSolved: Boolean,
    revealsUsed: Int,
    onCheck: () -> Unit,
    onReveal: () -> Unit,
    onClear: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onCheck,
            enabled = !isSolved,
            shape = RoundedCornerShape(10.dp),
            color = ext.success.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, ext.success.copy(alpha = 0.55f)),
            modifier = Modifier.weight(1f).height(40.dp).testTag("cw_check_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = ext.success, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Check", style = MaterialTheme.typography.labelSmall, color = ext.success)
            }
        }
        Surface(
            onClick = onReveal,
            enabled = !isSolved,
            shape = RoundedCornerShape(10.dp),
            color = ext.warning.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, ext.warning.copy(alpha = 0.55f)),
            modifier = Modifier.weight(1.2f).height(40.dp).testTag("cw_reveal_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = ext.warning, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    if (revealsUsed > 0) "Reveal ($revealsUsed)" else "Reveal -25",
                    style = MaterialTheme.typography.labelSmall,
                    color = ext.warning
                )
            }
        }
        Surface(
            onClick = onClear,
            enabled = !isSolved,
            shape = RoundedCornerShape(10.dp),
            color = scheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, scheme.outline),
            modifier = Modifier.weight(0.9f).height(40.dp).testTag("cw_clear_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Clear", style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun CrosswordGridBoard(
    puzzle: CrosswordPuzzle,
    solution: Array<CharArray>,
    cellNumbers: Map<Pair<Int, Int>, Int>,
    userEntries: Map<Pair<Int, Int>, Char>,
    revealedCells: Map<Pair<Int, Int>, Boolean>,
    wrongCells: Map<Pair<Int, Int>, Boolean>,
    selectedCell: Pair<Int, Int>,
    activeSpan: Set<Pair<Int, Int>>,
    onSelectCell: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val gap = if (puzzle.cols >= 9) 2.dp else 3.dp
        val maxGridWidth = maxWidth.coerceAtMost(360.dp)
        val cellSize = ((maxGridWidth - gap * (puzzle.cols - 1)) / puzzle.cols).coerceIn(28.dp, 56.dp)
        val letterFontSize = when {
            puzzle.cols >= 9 -> 14.sp
            puzzle.cols >= 7 -> 17.sp
            else -> 21.sp
        }
        val numFontSize = if (puzzle.cols >= 9) 7.sp else 8.5.sp

        Column(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(scheme.surfaceContainerLowest.copy(alpha = 0.85f))
                .border(1.dp, scheme.outline.copy(alpha = 0.7f), RoundedCornerShape(16.dp))
                .padding(6.dp),
            verticalArrangement = Arrangement.spacedBy(gap)
        ) {
            for (r in 0 until puzzle.rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (c in 0 until puzzle.cols) {
                        val isBlock = solution[r][c] == '#'
                        if (isBlock) {
                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0xFF04070E))
                            )
                        } else {
                            val coord = r to c
                            val isSelected = coord == selectedCell
                            val isInWord = coord in activeSpan
                            val isWrong = wrongCells[coord] == true
                            val isRevealed = revealedCells[coord] == true
                            val ch = userEntries[coord]?.toString().orEmpty()
                            val clueNum = cellNumbers[coord]

                            val bg = when {
                                isSelected -> scheme.primary.copy(alpha = 0.38f)
                                isWrong -> scheme.errorContainer
                                isInWord -> scheme.primary.copy(alpha = 0.14f)
                                else -> ext.tileSurface
                            }
                            val border = when {
                                isSelected -> scheme.primary
                                isWrong -> scheme.error
                                isInWord -> scheme.primary.copy(alpha = 0.6f)
                                else -> scheme.outline.copy(alpha = 0.65f)
                            }

                            Box(
                                modifier = Modifier
                                    .size(cellSize)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(bg)
                                    .border(if (isSelected) 2.dp else 1.dp, border, RoundedCornerShape(6.dp))
                                    .clickable { onSelectCell(r, c) }
                                    .testTag("cw_cell_${r}_$c")
                            ) {
                                if (clueNum != null) {
                                    Text(
                                        text = "$clueNum",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontSize = numFontSize,
                                        fontWeight = FontWeight.Bold,
                                        color = scheme.onSurfaceVariant,
                                        modifier = Modifier.align(Alignment.TopStart).padding(start = 2.dp, top = 1.dp)
                                    )
                                }
                                Text(
                                    text = ch,
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = letterFontSize,
                                    color = when {
                                        isWrong -> scheme.error
                                        isRevealed -> ext.warning
                                        else -> scheme.onSurface
                                    },
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
