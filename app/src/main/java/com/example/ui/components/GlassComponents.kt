package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.domain.AvatarPresets
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WordMasterThemeExtras
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun AtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val ext = WordMasterThemeExtras.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ext.backgroundTop, ext.backgroundBottom, ext.backgroundTop)
                )
            )
            .drawBehind {
                // Top-left electric glow orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ext.glowPrimary, Color.Transparent),
                        center = Offset(size.width * 0.14f, size.height * 0.08f),
                        radius = size.maxDimension * 0.45f
                    ),
                    radius = size.maxDimension * 0.45f,
                    center = Offset(size.width * 0.14f, size.height * 0.08f)
                )
                // Bottom-right violet glow orb
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ext.glowSecondary, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.78f),
                        radius = size.maxDimension * 0.48f
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = Offset(size.width * 0.88f, size.height * 0.78f)
                )
            },
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    strong: Boolean = false,
    accentBrush: Brush? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val ext = WordMasterThemeExtras.colors
    val borderBrush = accentBrush ?: Brush.linearGradient(
        colors = listOf(ext.glassBorderStart, ext.glassBorderEnd)
    )
    val baseBg = if (strong) ext.glassSurfaceStrong else ext.glassSurface
    val cardMod = modifier
        .clip(shape)
        .background(baseBg)
        .border(width = 1.dp, brush = borderBrush, shape = shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Box(modifier = cardMod.padding(contentPadding), content = content)
}

@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    height: Dp = 52.dp,
    testTag: String? = null
) {
    val ext = WordMasterThemeExtras.colors
    val scheme = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val brush = if (enabled) {
        Brush.horizontalGradient(listOf(ext.tileSelectedStart, ext.tileSelectedEnd))
    } else {
        Brush.horizontalGradient(listOf(scheme.surfaceVariant, scheme.surfaceVariant))
    }

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = scheme.onPrimary,
            disabledContentColor = ext.textMuted
        ),
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .height(height)
            .minimumInteractiveComponentSize()
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(shape)
            .background(brush)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = if (enabled) Color.White else ext.textMuted
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = if (enabled) Color.White else ext.textMuted,
                    fontSize = 15.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AvatarBadge(
    avatarId: String,
    size: Dp = 44.dp,
    customUri: String? = null,
    ringColor: Color = MaterialTheme.colorScheme.primary,
    contentDescription: String = stringResource(R.string.cd_player_avatar)
) {
    val preset = AvatarPresets.firstOrNull { it.id == avatarId } ?: AvatarPresets.first()
    val scheme = MaterialTheme.colorScheme
    val ringBrush = Brush.linearGradient(listOf(ringColor, scheme.secondary))

    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .border(2.dp, ringBrush, CircleShape)
            .padding(2.dp)
            .clip(CircleShape)
            .background(scheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center
    ) {
        when {
            !customUri.isNullOrBlank() -> {
                AsyncImage(
                    model = customUri,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            preset.drawableRes != null -> {
                Image(
                    painter = painterResource(id = preset.drawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(scheme.primaryContainer, scheme.secondaryContainer))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = preset.monogram,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (size.value * 0.42f).sp,
                        color = scheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
fun AudioQuickControls(
    musicMuted: Boolean,
    sfxMuted: Boolean,
    onToggleMusic: () -> Unit,
    onToggleSfx: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        IconButton(
            onClick = onToggleMusic,
            modifier = Modifier.testTag("toggle_music_button")
        ) {
            Icon(
                imageVector = if (musicMuted) Icons.Filled.MusicOff else Icons.Filled.MusicNote,
                contentDescription = stringResource(R.string.cd_toggle_music),
                tint = if (musicMuted) ext.textMuted else scheme.primary
            )
        }
        IconButton(
            onClick = onToggleSfx,
            modifier = Modifier.testTag("toggle_sfx_button")
        ) {
            Icon(
                imageVector = if (sfxMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = stringResource(R.string.cd_toggle_sfx),
                tint = if (sfxMuted) ext.textMuted else scheme.secondary
            )
        }
    }
}

@Composable
fun TagPill(
    text: String,
    color: Color,
    containerColor: Color = color.copy(alpha = 0.16f),
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor,
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1
        )
    }
}

@Composable
fun StatMiniTile(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val ext = WordMasterThemeExtras.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = accent,
            maxLines = 1
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = ext.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun CountdownOverlay(
    secondsLeft: Int,
    subtitle: String = "GET READY",
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val scale = remember(secondsLeft) { Animatable(0.55f) }
    LaunchedEffect(secondsLeft) {
        scale.snapTo(0.55f)
        scale.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = 420f))
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xCC050812)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier.size(180.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = 10.dp.toPx()
                drawArc(
                    color = scheme.surfaceVariant,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = stroke)
                )
                val sweep = (secondsLeft.coerceIn(0, 3) / 3f) * 360f
                drawArc(
                    brush = Brush.sweepGradient(listOf(scheme.primary, scheme.secondary, scheme.primary)),
                    startAngle = -90f,
                    sweepAngle = if (secondsLeft <= 0) 360f else sweep,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = if (secondsLeft <= 0) "GO!" else "$secondsLeft",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 62.sp,
                    color = if (secondsLeft <= 0) scheme.tertiary else scheme.primary,
                    modifier = Modifier.scale(scale.value)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

private data class ConfettiParticle(
    val startXFrac: Float,
    val vx: Float,
    val vy: Float,
    val radiusDp: Float,
    val colorIndex: Int,
    val spin: Float
)

@Composable
fun ConfettiCelebrationOverlay(
    triggerKey: Int,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val palette = listOf(scheme.primary, scheme.secondary, ext.success, ext.warning, Color.White)
    val particles = remember(triggerKey) {
        val rng = Random(triggerKey + 1337)
        List(52) {
            val angle = rng.nextFloat() * 2f * PI.toFloat()
            val speed = 0.25f + rng.nextFloat() * 0.75f
            ConfettiParticle(
                startXFrac = 0.5f + (rng.nextFloat() - 0.5f) * 0.25f,
                vx = cos(angle) * speed,
                vy = sin(angle) * speed - 0.55f,
                radiusDp = 3f + rng.nextFloat() * 4.5f,
                colorIndex = rng.nextInt(palette.size),
                spin = (rng.nextFloat() - 0.5f) * 8f
            )
        }
    }
    val progress = remember(triggerKey) { Animatable(0f) }
    LaunchedEffect(triggerKey) {
        progress.snapTo(0f)
        progress.animateTo(1f, tween(durationMillis = 1650, easing = FastOutSlowInEasing))
    }

    if (progress.value < 0.99f) {
        Canvas(modifier = modifier.fillMaxSize()) {
            val t = progress.value
            val alpha = (1f - t).coerceIn(0f, 1f)
            val gravity = 1.4f
            for (p in particles) {
                val x = size.width * (p.startXFrac + p.vx * t * 0.58f)
                val y = size.height * (0.34f + p.vy * t * 0.55f + 0.5f * gravity * t * t)
                val r = p.radiusDp.dp.toPx() * (1f - t * 0.35f)
                drawCircle(
                    color = palette[p.colorIndex].copy(alpha = alpha),
                    radius = r,
                    center = Offset(x, y)
                )
            }
        }
    }
}

@Composable
fun RadarPulseIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val transition = rememberInfiniteTransition(label = "radar")
    val p1 by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "p1"
    )
    val p2 by transition.animateFloat(
        initialValue = 0.5f,
        targetValue = 1.5f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "p2"
    )
    Canvas(modifier = modifier.size(110.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val maxR = size.minDimension / 2f
        val r1 = (p1 % 1f) * maxR
        val r2 = (p2 % 1f) * maxR
        drawCircle(color.copy(alpha = (1f - (p1 % 1f)) * 0.55f), r1, center, style = Stroke(3.dp.toPx()))
        drawCircle(color.copy(alpha = (1f - (p2 % 1f)) * 0.55f), r2, center, style = Stroke(3.dp.toPx()))
        drawCircle(color.copy(alpha = 0.25f), maxR * 0.26f, center)
        drawCircle(color, maxR * 0.12f, center)
    }
}
