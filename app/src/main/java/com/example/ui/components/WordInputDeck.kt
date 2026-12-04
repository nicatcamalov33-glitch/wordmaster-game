package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.InputStyle
import com.example.domain.ScoringEngine
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WordMasterThemeExtras
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Dual-mode interactive letter input deck supporting BOTH:
 * 1) Tapping glowing spring-animated Scrabble-style letter tiles
 * 2) Swiping across a circular neon letter wheel with live connector trails
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordInputDeck(
    letters: List<Char>,
    selectedIndices: List<Int>,
    inputStyle: InputStyle,
    feedbackMessage: String?,
    feedbackIsError: Boolean,
    shakeTrigger: Int,
    enabled: Boolean,
    onSelectIndex: (Int) -> Unit,
    onRemoveLast: () -> Unit,
    onClear: () -> Unit,
    onShuffle: () -> Unit,
    onSubmit: () -> Unit,
    onToggleInputStyle: (InputStyle) -> Unit,
    onWheelStepAudio: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val currentWord = remember(letters, selectedIndices) {
        selectedIndices.mapNotNull { letters.getOrNull(it) }.joinToString("")
    }
    val previewBasePoints = ScoringEngine.basePointsForLength(currentWord.length)

    // Micro horizontal shake animation on invalid/duplicate submission
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeTrigger) {
        if (shakeTrigger > 0) {
            for (delta in listOf(-14f, 14f, -10f, 10f, -5f, 5f, 0f)) {
                shakeOffset.animateTo(delta, tween(34))
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Live feedback toast slot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (!feedbackMessage.isNullOrBlank()) {
                Text(
                    text = feedbackMessage,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (feedbackIsError) scheme.error else ext.success,
                    maxLines = 1
                )
            }
        }

        // Staged word bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                .clip(RoundedCornerShape(18.dp))
                .background(ext.glassSurfaceStrong)
                .border(
                    width = 1.5.dp,
                    brush = if (feedbackIsError) {
                        Brush.horizontalGradient(listOf(scheme.error, scheme.error.copy(alpha = 0.6f)))
                    } else if (currentWord.length >= 3) {
                        Brush.horizontalGradient(listOf(scheme.primary, scheme.secondary))
                    } else {
                        Brush.horizontalGradient(listOf(scheme.outline, scheme.outlineVariant))
                    },
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onClear,
                enabled = enabled && selectedIndices.isNotEmpty(),
                modifier = Modifier.size(40.dp).testTag("clear_word_button")
            ) {
                Icon(
                    Icons.Filled.Clear,
                    contentDescription = stringResource(R.string.action_clear),
                    tint = if (selectedIndices.isNotEmpty()) scheme.onSurfaceVariant else ext.textMuted.copy(alpha = 0.4f)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = currentWord.ifEmpty {
                        if (inputStyle == InputStyle.WHEEL) "SWIPE OR TAP" else "TAP LETTERS"
                    },
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (currentWord.isEmpty()) 14.sp else 26.sp,
                    letterSpacing = if (currentWord.isEmpty()) 2.sp else 4.sp,
                    color = if (currentWord.isEmpty()) ext.textMuted else scheme.onSurface,
                    maxLines = 1
                )
                if (previewBasePoints > 0) {
                    Text(
                        text = "${currentWord.length} letters • +$previewBasePoints base",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        color = scheme.primary
                    )
                }
            }

            IconButton(
                onClick = onRemoveLast,
                enabled = enabled && selectedIndices.isNotEmpty(),
                modifier = Modifier.size(40.dp).testTag("backspace_button")
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = if (selectedIndices.isNotEmpty()) scheme.onSurface else ext.textMuted.copy(alpha = 0.4f)
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Input Mode Switcher & Shuffle Controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = scheme.surfaceContainerHigh.copy(alpha = 0.7f),
                border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.6f))
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    InputModeChip(
                        label = stringResource(R.string.action_tiles),
                        icon = Icons.Filled.GridView,
                        selected = inputStyle == InputStyle.TILES,
                        onClick = { onToggleInputStyle(InputStyle.TILES) },
                        testTag = "input_mode_tiles"
                    )
                    InputModeChip(
                        label = stringResource(R.string.action_wheel),
                        icon = Icons.Filled.DonutLarge,
                        selected = inputStyle == InputStyle.WHEEL,
                        onClick = { onToggleInputStyle(InputStyle.WHEEL) },
                        testTag = "input_mode_wheel"
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = onShuffle,
                    enabled = enabled,
                    shape = RoundedCornerShape(12.dp),
                    color = scheme.surfaceContainerHigh.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, scheme.outline),
                    modifier = Modifier.height(48.dp).testTag("shuffle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Shuffle,
                            contentDescription = stringResource(R.string.cd_shuffle_letters),
                            tint = scheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.action_shuffle),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurface
                        )
                    }
                }

                NeonGradientButton(
                    text = stringResource(R.string.action_submit),
                    icon = Icons.Filled.Check,
                    onClick = onSubmit,
                    enabled = enabled && currentWord.length >= 3,
                    height = 48.dp,
                    testTag = "submit_word_button"
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        if (inputStyle == InputStyle.TILES) {
            // Interactive glowing letter tiles grid
            FlowRow(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                letters.forEachIndexed { idx, ch ->
                    val orderPos = selectedIndices.indexOf(idx)
                    val isSelected = orderPos >= 0
                    InteractiveLetterTile(
                        letter = ch,
                        isSelected = isSelected,
                        selectionOrder = if (isSelected) orderPos + 1 else null,
                        enabled = enabled,
                        onClick = {
                            if (!isSelected) {
                                onSelectIndex(idx)
                            } else if (orderPos == selectedIndices.lastIndex) {
                                onRemoveLast()
                            }
                        },
                        modifier = Modifier.testTag("letter_tile_$idx")
                    )
                }
            }
        } else {
            // Interactive circular neon swipe letter wheel
            CircularLetterWheel(
                letters = letters,
                selectedIndices = selectedIndices,
                enabled = enabled,
                onSelectIndex = onSelectIndex,
                onRemoveLast = onRemoveLast,
                onSubmit = onSubmit,
                onClear = onClear,
                onWheelStepAudio = onWheelStepAudio,
                modifier = Modifier.size(246.dp).testTag("circular_letter_wheel")
            )
        }
    }
}

@Composable
private fun InputModeChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .height(40.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) scheme.primary.copy(alpha = 0.22f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) scheme.primary else scheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) scheme.primary else scheme.onSurfaceVariant
        )
    }
}

@Composable
fun InteractiveLetterTile(
    letter: Char,
    isSelected: Boolean,
    selectionOrder: Int?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 500f),
        label = "tileScale"
    )
    val isRareChar = letter in "JQXZ"
    val bgBrush = when {
        isSelected -> Brush.linearGradient(listOf(ext.tileSelectedStart, ext.tileSelectedEnd))
        isRareChar -> Brush.linearGradient(listOf(ext.warningContainer, ext.tileSurface))
        else -> Brush.verticalGradient(listOf(ext.tileSurface, scheme.surfaceContainer))
    }
    val borderColor = when {
        isSelected -> Color.White.copy(alpha = 0.85f)
        isRareChar -> ext.warning.copy(alpha = 0.75f)
        else -> scheme.primary.copy(alpha = 0.45f)
    }

    Box(
        modifier = modifier
            .scale(scale)
            .size(width = 68.dp, height = 68.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(bgBrush)
            .border(width = if (isSelected) 2.dp else 1.2.dp, color = borderColor, shape = RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = letter.toString(),
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            color = if (isSelected) Color.White else scheme.onSurface
        )
        if (selectionOrder != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(5.dp)
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0x55000000)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$selectionOrder",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        } else if (isRareChar) {
            Text(
                text = "+10",
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = ext.warning,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 4.dp)
            )
        }
    }
}

@Composable
private fun CircularLetterWheel(
    letters: List<Char>,
    selectedIndices: List<Int>,
    enabled: Boolean,
    onSelectIndex: (Int) -> Unit,
    onRemoveLast: () -> Unit,
    onSubmit: () -> Unit,
    onClear: () -> Unit,
    onWheelStepAudio: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var dragFingerPos by remember { mutableStateOf<Offset?>(null) }

    val latestSelected by rememberUpdatedState(selectedIndices)
    val latestLetters by rememberUpdatedState(letters)
    val latestEnabled by rememberUpdatedState(enabled)

    val density = LocalDensity.current
    val nodeRadiusDp = if (letters.size >= 8) 26.dp else 29.dp
    val nodeRadiusPx = with(density) { nodeRadiusDp.toPx() }

    fun computeNodeCenters(size: IntSize, count: Int): List<Offset> {
        if (size.width == 0 || size.height == 0 || count == 0) return emptyList()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val orbitR = (minOf(size.width, size.height) / 2f) - nodeRadiusPx - 14f
        return List(count) { i ->
            val angle = -PI / 2.0 + (2.0 * PI * i) / count
            Offset(
                x = cx + (orbitR * cos(angle)).toFloat(),
                y = cy + (orbitR * sin(angle)).toFloat()
            )
        }
    }

    fun hitTestNode(pos: Offset): Int? {
        val centers = computeNodeCenters(boxSize, latestLetters.size)
        val hitR = nodeRadiusPx * 1.18f
        centers.forEachIndexed { idx, c ->
            if (hypot(pos.x - c.x, pos.y - c.y) <= hitR) return idx
        }
        return null
    }

    Box(
        modifier = modifier
            .onSizeChanged { boxSize = it }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(ext.glassSurfaceStrong, ext.glassSurface.copy(alpha = 0.65f))
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(listOf(ext.glassBorderStart, ext.glassBorderEnd)),
                shape = CircleShape
            )
            .pointerInput(letters.size) {
                detectTapGestures { offset ->
                    if (!latestEnabled) return@detectTapGestures
                    val hit = hitTestNode(offset) ?: return@detectTapGestures
                    val cur = latestSelected
                    if (hit !in cur) {
                        onSelectIndex(hit)
                        onWheelStepAudio(cur.size)
                    } else if (cur.lastOrNull() == hit) {
                        onRemoveLast()
                    }
                }
            }
            .pointerInput(letters.size) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        if (!latestEnabled) return@detectDragGestures
                        onClear()
                        dragFingerPos = startOffset
                        val hit = hitTestNode(startOffset)
                        if (hit != null) {
                            onSelectIndex(hit)
                            onWheelStepAudio(0)
                        }
                    },
                    onDrag = { change, _ ->
                        if (!latestEnabled) return@detectDragGestures
                        change.consume()
                        val pos = change.position
                        dragFingerPos = pos
                        val hit = hitTestNode(pos) ?: return@detectDragGestures
                        val cur = latestSelected
                        if (hit !in cur) {
                            onSelectIndex(hit)
                            onWheelStepAudio(cur.size)
                        } else if (cur.size >= 2 && cur[cur.size - 2] == hit) {
                            // Dragging back onto the previous node smoothly backtracks
                            onRemoveLast()
                        }
                    },
                    onDragEnd = {
                        dragFingerPos = null
                        if (!latestEnabled) return@detectDragGestures
                        if (latestSelected.size >= 3) {
                            onSubmit()
                        } else {
                            onClear()
                        }
                    },
                    onDragCancel = {
                        dragFingerPos = null
                        onClear()
                    }
                )
            }
    ) {
        val centers = computeNodeCenters(boxSize, letters.size)

        // Glowing neon connector lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle inner orbit ring
            val orbitR = (size.minDimension / 2f) - nodeRadiusPx - 14f
            if (orbitR > 0f) {
                drawCircle(
                    color = scheme.primary.copy(alpha = 0.14f),
                    radius = orbitR,
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            if (selectedIndices.isNotEmpty() && centers.size == letters.size) {
                val strokeWidth = 8.dp.toPx()
                val glowWidth = 18.dp.toPx()
                for (i in 0 until selectedIndices.lastIndex) {
                    val a = centers[selectedIndices[i]]
                    val b = centers[selectedIndices[i + 1]]
                    drawLine(
                        color = scheme.primary.copy(alpha = 0.28f),
                        start = a,
                        end = b,
                        strokeWidth = glowWidth,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        brush = Brush.linearGradient(listOf(scheme.primary, scheme.secondary), a, b),
                        start = a,
                        end = b,
                        strokeWidth = strokeWidth,
                        cap = StrokeCap.Round
                    )
                }
                val finger = dragFingerPos
                if (finger != null) {
                    val last = centers[selectedIndices.last()]
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(scheme.secondary, scheme.primary.copy(alpha = 0.5f)),
                            last,
                            finger
                        ),
                        start = last,
                        end = finger,
                        strokeWidth = 6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // Letter node badges placed around the ring
        centers.forEachIndexed { idx, center ->
            val isSelected = idx in selectedIndices
            val ch = letters[idx]
            val offsetX = (center.x - nodeRadiusPx).roundToInt()
            val offsetY = (center.y - nodeRadiusPx).roundToInt()
            Box(
                modifier = Modifier
                    .offset { IntOffset(offsetX, offsetY) }
                    .size(nodeRadiusDp * 2)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) {
                            Brush.linearGradient(listOf(ext.tileSelectedStart, ext.tileSelectedEnd))
                        } else {
                            Brush.verticalGradient(listOf(ext.tileSurface, scheme.surfaceContainer))
                        }
                    )
                    .border(
                        width = if (isSelected) 2.dp else 1.2.dp,
                        color = if (isSelected) Color.White else scheme.primary.copy(alpha = 0.55f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString(),
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (letters.size >= 8) 21.sp else 23.sp,
                    color = if (isSelected) Color.White else scheme.onSurface
                )
            }
        }
    }
}
