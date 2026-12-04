package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WordMasterThemeExtras

enum class KeyHintState {
    DEFAULT,
    ABSENT,
    MISPLACED,
    EXACT
}

private val KEYBOARD_ROWS = listOf(
    listOf('Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P'),
    listOf('A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L'),
    listOf('Z', 'X', 'C', 'V', 'B', 'N', 'M')
)

@Composable
fun CompactQwertyKeyboard(
    onKeyPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onEnter: (() -> Unit)? = null,
    keyStates: Map<Char, KeyHintState> = emptyMap(),
    enabled: Boolean = true,
    enterEnabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Row 1
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KEYBOARD_ROWS[0].forEach { ch ->
                KeyCap(
                    label = ch.toString(),
                    state = keyStates[ch] ?: KeyHintState.DEFAULT,
                    enabled = enabled,
                    onClick = { onKeyPress(ch) },
                    modifier = Modifier.weight(1f).testTag("key_$ch")
                )
            }
        }

        // Row 2
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            KEYBOARD_ROWS[1].forEach { ch ->
                KeyCap(
                    label = ch.toString(),
                    state = keyStates[ch] ?: KeyHintState.DEFAULT,
                    enabled = enabled,
                    onClick = { onKeyPress(ch) },
                    modifier = Modifier.weight(1f).testTag("key_$ch")
                )
            }
        }

        // Row 3 (optional Enter + letters + Backspace)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (onEnter != null) {
                Box(
                    modifier = Modifier
                        .weight(1.45f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (enabled && enterEnabled) scheme.primary.copy(alpha = 0.28f)
                            else scheme.surfaceContainerHigh.copy(alpha = 0.5f)
                        )
                        .border(
                            1.dp,
                            if (enabled && enterEnabled) scheme.primary else scheme.outline.copy(alpha = 0.45f),
                            RoundedCornerShape(10.dp)
                        )
                        .clickable(enabled = enabled && enterEnabled, onClick = onEnter)
                        .testTag("key_enter"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = stringResource(R.string.action_submit),
                        tint = if (enabled && enterEnabled) scheme.primary else ext.textMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            KEYBOARD_ROWS[2].forEach { ch ->
                KeyCap(
                    label = ch.toString(),
                    state = keyStates[ch] ?: KeyHintState.DEFAULT,
                    enabled = enabled,
                    onClick = { onKeyPress(ch) },
                    modifier = Modifier.weight(1f).testTag("key_$ch")
                )
            }

            Box(
                modifier = Modifier
                    .weight(if (onEnter != null) 1.45f else 1.7f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(scheme.surfaceContainerHigh)
                    .border(1.dp, scheme.outline.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .clickable(enabled = enabled, onClick = onBackspace)
                    .testTag("key_backspace"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = stringResource(R.string.cd_backspace),
                    tint = scheme.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun KeyCap(
    label: String,
    state: KeyHintState,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors

    val bgColor = when (state) {
        KeyHintState.EXACT -> ext.successContainer
        KeyHintState.MISPLACED -> ext.warningContainer
        KeyHintState.ABSENT -> scheme.surfaceContainerLowest.copy(alpha = 0.85f)
        KeyHintState.DEFAULT -> ext.tileSurface
    }
    val borderColor = when (state) {
        KeyHintState.EXACT -> ext.success
        KeyHintState.MISPLACED -> ext.warning
        KeyHintState.ABSENT -> scheme.outlineVariant.copy(alpha = 0.45f)
        KeyHintState.DEFAULT -> scheme.outline.copy(alpha = 0.75f)
    }
    val textColor = when (state) {
        KeyHintState.EXACT -> ext.success
        KeyHintState.MISPLACED -> ext.warning
        KeyHintState.ABSENT -> ext.textMuted.copy(alpha = 0.5f)
        KeyHintState.DEFAULT -> scheme.onSurface
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = textColor,
            maxLines = 1
        )
    }
}
