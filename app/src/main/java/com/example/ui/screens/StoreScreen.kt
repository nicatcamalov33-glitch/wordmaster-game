package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.AudioPreferences
import com.example.domain.ProductCategory
import com.example.domain.PuzzleCatalog
import com.example.domain.StoreProduct
import com.example.ui.AppViewModel
import com.example.ui.components.AudioQuickControls
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.TagPill
import com.example.ui.theme.CyberNeonThemeBundle
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.WordMasterThemeExtras
import com.example.ui.theme.themeBundleForId

@Composable
fun StoreScreen(
    viewModel: AppViewModel,
    audioPrefs: AudioPreferences,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    val entitlements by viewModel.entitlements.collectAsStateWithLifecycle()
    val activeThemeId by viewModel.activeThemeId.collectAsStateWithLifecycle()

    val subscription = PuzzleCatalog.storeProducts.first { it.category == ProductCategory.SUBSCRIPTION }
    val packs = PuzzleCatalog.storeProducts.filter { it.category == ProductCategory.PUZZLE_PACK }
    val features = PuzzleCatalog.storeProducts.filter { it.category == ProductCategory.FEATURE }
    val themes = PuzzleCatalog.storeProducts.filter { it.category == ProductCategory.THEME }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 920.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(stringResource(R.string.store_title), style = MaterialTheme.typography.headlineMedium, color = scheme.onSurface)
                        Text(
                            text = "Subscription-ready preview • Free test unlock",
                            style = MaterialTheme.typography.labelSmall,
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
            }

            // Free Test Unlock Preview Notice & Fair Play Promise
            item {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = scheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(R.string.store_preview_notice),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.primary
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ext.success, modifier = Modifier.size(16.dp))
                            Text(
                                text = stringResource(R.string.store_fair_play),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Featured WordMaster Pro Pass
            item {
                val proUnlocked = viewModel.billingRepository.isProductUnlocked(subscription.id, entitlements)
                GlassCard(
                    strong = true,
                    accentBrush = Brush.linearGradient(listOf(scheme.primary, scheme.secondary, ext.warning)),
                    modifier = Modifier.fillMaxWidth().testTag("store_pro_pass_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TagPill(subscription.highlightTag ?: "PRO PASS", ext.warning)
                            Text(
                                text = subscription.displayPrice,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = scheme.onSurface
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = ext.warning, modifier = Modifier.size(30.dp))
                            Text(subscription.title, style = MaterialTheme.typography.headlineSmall, color = scheme.onSurface)
                        }
                        Text(subscription.subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)

                        if (proUnlocked) {
                            UnlockedPillBar("Pro Pass Active (Preview Unlocked)")
                        } else {
                            NeonGradientButton(
                                text = stringResource(R.string.action_unlock_preview),
                                icon = Icons.Filled.WorkspacePremium,
                                onClick = { viewModel.unlockStoreProduct(subscription.id) },
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "unlock_${subscription.id}"
                            )
                        }
                    }
                }
            }

            // Puzzle Packs
            item { Text("Puzzle Packs", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface) }
            items(packs, key = { it.id }) { product ->
                StoreItemCard(
                    product = product,
                    unlocked = viewModel.billingRepository.isProductUnlocked(product.id, entitlements),
                    onUnlock = { viewModel.unlockStoreProduct(product.id) }
                )
            }

            // Pro Features
            item { Text("Pro Features", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface) }
            items(features, key = { it.id }) { product ->
                StoreItemCard(
                    product = product,
                    unlocked = viewModel.billingRepository.isProductUnlocked(product.id, entitlements),
                    onUnlock = { viewModel.unlockStoreProduct(product.id) }
                )
            }

            // Dark Themes (including default Cyber Neon + 3 unlockable dark themes)
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Palette, contentDescription = null, tint = scheme.secondary)
                    Text("Dark Themes", style = MaterialTheme.typography.titleLarge, color = scheme.onSurface)
                }
            }
            item {
                val isDefaultActive = activeThemeId == CyberNeonThemeBundle.id
                ThemeSwatchCard(
                    title = "Cyber Neon (Default)",
                    subtitle = "Deep obsidian glass lit by electric blue and luminous violet accents.",
                    priceLabel = "FREE",
                    primaryColor = CyberNeonThemeBundle.colorScheme.primary,
                    secondaryColor = CyberNeonThemeBundle.colorScheme.secondary,
                    bgColor = CyberNeonThemeBundle.colorScheme.background,
                    unlocked = true,
                    isActive = isDefaultActive,
                    onUnlock = {},
                    onApply = { viewModel.applyTheme(CyberNeonThemeBundle.id) },
                    testTag = "theme_card_cyber_neon"
                )
            }
            items(themes, key = { it.id }) { product ->
                val themeId = product.themeId ?: product.id
                val bundle = themeBundleForId(themeId)
                val unlocked = viewModel.billingRepository.isProductUnlocked(product.id, entitlements)
                ThemeSwatchCard(
                    title = product.title,
                    subtitle = product.subtitle,
                    priceLabel = product.displayPrice,
                    primaryColor = bundle.colorScheme.primary,
                    secondaryColor = bundle.colorScheme.secondary,
                    bgColor = bundle.colorScheme.background,
                    unlocked = unlocked,
                    isActive = activeThemeId == themeId,
                    onUnlock = { viewModel.unlockStoreProduct(product.id) },
                    onApply = { viewModel.applyTheme(themeId) },
                    testTag = "theme_card_$themeId"
                )
            }

            // Reset Preview Unlocks helper
            if (entitlements.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = { viewModel.resetPreviewUnlocks() },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("store_reset_preview_button")
                    ) {
                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Preview Unlocks")
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StoreItemCard(
    product: StoreProduct,
    unlocked: Boolean,
    onUnlock: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    GlassCard(modifier = Modifier.fillMaxWidth().testTag("store_item_${product.id}")) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Text(product.title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                }
                Text(
                    text = product.displayPrice,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = scheme.primary
                )
            }
            if (!product.highlightTag.isNullOrBlank()) {
                TagPill(product.highlightTag, scheme.secondary)
            }
            Text(product.subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            if (unlocked) {
                UnlockedPillBar(stringResource(R.string.action_unlocked))
            } else {
                OutlinedButton(
                    onClick = onUnlock,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, scheme.primary),
                    modifier = Modifier.fillMaxWidth().height(46.dp).testTag("unlock_${product.id}")
                ) {
                    Text(stringResource(R.string.action_unlock_preview), color = scheme.primary)
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchCard(
    title: String,
    subtitle: String,
    priceLabel: String,
    primaryColor: Color,
    secondaryColor: Color,
    bgColor: Color,
    unlocked: Boolean,
    isActive: Boolean,
    onUnlock: () -> Unit,
    onApply: () -> Unit,
    testTag: String
) {
    val scheme = MaterialTheme.colorScheme
    val ext = WordMasterThemeExtras.colors
    GlassCard(
        modifier = Modifier.fillMaxWidth().testTag(testTag),
        accentBrush = if (isActive) Brush.linearGradient(listOf(primaryColor, secondaryColor)) else null
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    // Live triple color swatch circles
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(bgColor, primaryColor, secondaryColor).forEach { col ->
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(1.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                }
                Text(
                    text = priceLabel,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
            when {
                isActive -> UnlockedPillBar(stringResource(R.string.action_active_theme))
                unlocked -> {
                    NeonGradientButton(
                        text = stringResource(R.string.action_apply_theme),
                        onClick = onApply,
                        height = 46.dp,
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "${testTag}_apply"
                    )
                }
                else -> {
                    OutlinedButton(
                        onClick = onUnlock,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, primaryColor),
                        modifier = Modifier.fillMaxWidth().height(46.dp).testTag("${testTag}_unlock")
                    ) {
                        Text(stringResource(R.string.action_unlock_preview), color = primaryColor)
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockedPillBar(label: String) {
    val ext = WordMasterThemeExtras.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ext.successContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, ext.success.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth().height(42.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ext.success, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = ext.success)
        }
    }
}
