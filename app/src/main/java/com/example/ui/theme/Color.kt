package com.example.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Base Obsidian & Midnight Dark Tokens
val ObsidianDeep = Color(0xFF070B14)
val ObsidianMid = Color(0xFF0C1222)
val SlateSurface = Color(0xFF10182B)
val SlateElevated = Color(0xFF17223B)
val SlateHighest = Color(0xFF202E4F)

// Default: Cyber Neon (Electric Blue + Luminous Violet)
val ElectricBlue = Color(0xFF29B6FF)
val ElectricBlueDark = Color(0xFF003552)
val ElectricBlueSoft = Color(0xFF8CD9FF)
val LuminousViolet = Color(0xFF9B5CFF)
val LuminousVioletDark = Color(0xFF2D1260)
val LuminousVioletSoft = Color(0xFFCDB0FF)

// Semantic Accents
val MintEmerald = Color(0xFF22E3A0)
val MintEmeraldDark = Color(0xFF083A2A)
val SolarAmber = Color(0xFFFFB547)
val SolarAmberDark = Color(0xFF432A05)
val CoralPulse = Color(0xFFFF5470)
val CoralPulseDark = Color(0xFF4C0D1B)

// Text On Dark
val InkPrimary = Color(0xFFF3F6FF)
val InkSecondary = Color(0xFFB1BED9)
val InkMuted = Color(0xFF7382A3)
val HairlineDark = Color(0xFF28365A)

// Unlockable Theme: Aurora Emerald
val AuroraBg = Color(0xFF06100E)
val AuroraSurface = Color(0xFF0C1D1A)
val AuroraElevated = Color(0xFF132B26)
val AuroraPrimary = Color(0xFF1DF2B0)
val AuroraSecondary = Color(0xFF38BDF8)

// Unlockable Theme: Solar Obsidian
val SolarBg = Color(0xFF100C07)
val SolarSurface = Color(0xFF1C160E)
val SolarElevated = Color(0xFF2A2115)
val SolarPrimary = Color(0xFFFFB838)
val SolarSecondary = Color(0xFFFF6B4A)

// Unlockable Theme: Crimson Pulse
val CrimsonBg = Color(0xFF11070C)
val CrimsonSurface = Color(0xFF1D0D15)
val CrimsonElevated = Color(0xFF2C1420)
val CrimsonPrimary = Color(0xFFFF4D7E)
val CrimsonSecondary = Color(0xFFA855F7)

@Immutable
data class WordMasterExtendedColors(
    val backgroundTop: Color,
    val backgroundBottom: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassBorderStart: Color,
    val glassBorderEnd: Color,
    val glowPrimary: Color,
    val glowSecondary: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val tileSurface: Color,
    val tileSelectedStart: Color,
    val tileSelectedEnd: Color,
    val textMuted: Color
)

data class ThemeBundle(
    val id: String,
    val name: String,
    val colorScheme: ColorScheme,
    val extended: WordMasterExtendedColors
)

val CyberNeonThemeBundle = ThemeBundle(
    id = "cyber_neon",
    name = "Cyber Neon",
    colorScheme = darkColorScheme(
        primary = ElectricBlue,
        onPrimary = Color(0xFF031826),
        primaryContainer = ElectricBlueDark,
        onPrimaryContainer = ElectricBlueSoft,
        secondary = LuminousViolet,
        onSecondary = Color(0xFF160434),
        secondaryContainer = LuminousVioletDark,
        onSecondaryContainer = LuminousVioletSoft,
        tertiary = MintEmerald,
        onTertiary = Color(0xFF032117),
        tertiaryContainer = MintEmeraldDark,
        onTertiaryContainer = Color(0xFF9AF7D3),
        background = ObsidianDeep,
        onBackground = InkPrimary,
        surface = SlateSurface,
        onSurface = InkPrimary,
        surfaceVariant = SlateElevated,
        onSurfaceVariant = InkSecondary,
        surfaceContainerLowest = ObsidianDeep,
        surfaceContainerLow = ObsidianMid,
        surfaceContainer = SlateSurface,
        surfaceContainerHigh = SlateElevated,
        surfaceContainerHighest = SlateHighest,
        outline = HairlineDark,
        outlineVariant = Color(0xFF1D2945),
        error = CoralPulse,
        onError = Color(0xFF2D040D),
        errorContainer = CoralPulseDark,
        onErrorContainer = Color(0xFFFFB2BE)
    ),
    extended = WordMasterExtendedColors(
        backgroundTop = Color(0xFF060A13),
        backgroundBottom = Color(0xFF0B1124),
        glassSurface = Color(0xB8121B31),
        glassSurfaceStrong = Color(0xDB17233E),
        glassBorderStart = Color(0x8829B6FF),
        glassBorderEnd = Color(0x669B5CFF),
        glowPrimary = Color(0x3329B6FF),
        glowSecondary = Color(0x2E9B5CFF),
        success = MintEmerald,
        successContainer = MintEmeraldDark,
        warning = SolarAmber,
        warningContainer = SolarAmberDark,
        tileSurface = Color(0xFF192644),
        tileSelectedStart = ElectricBlue,
        tileSelectedEnd = LuminousViolet,
        textMuted = InkMuted
    )
)

val AuroraEmeraldThemeBundle = ThemeBundle(
    id = "theme_aurora",
    name = "Aurora Emerald",
    colorScheme = darkColorScheme(
        primary = AuroraPrimary,
        onPrimary = Color(0xFF02241A),
        primaryContainer = Color(0xFF084231),
        onPrimaryContainer = Color(0xFF9DFCE0),
        secondary = AuroraSecondary,
        onSecondary = Color(0xFF041D2E),
        secondaryContainer = Color(0xFF0C3B57),
        onSecondaryContainer = Color(0xFFBAE6FD),
        tertiary = SolarAmber,
        onTertiary = Color(0xFF2B1B02),
        background = AuroraBg,
        onBackground = Color(0xFFECFDF7),
        surface = AuroraSurface,
        onSurface = Color(0xFFECFDF7),
        surfaceVariant = AuroraElevated,
        onSurfaceVariant = Color(0xFFA7D3C7),
        surfaceContainer = AuroraSurface,
        surfaceContainerHigh = AuroraElevated,
        outline = Color(0xFF1F453D),
        error = CoralPulse,
        onError = Color(0xFF2D040D),
        errorContainer = CoralPulseDark,
        onErrorContainer = Color(0xFFFFB2BE)
    ),
    extended = WordMasterExtendedColors(
        backgroundTop = Color(0xFF040D0B),
        backgroundBottom = Color(0xFF091B19),
        glassSurface = Color(0xB80E231F),
        glassSurfaceStrong = Color(0xDB132E29),
        glassBorderStart = Color(0x881DF2B0),
        glassBorderEnd = Color(0x6638BDF8),
        glowPrimary = Color(0x301DF2B0),
        glowSecondary = Color(0x2A38BDF8),
        success = AuroraPrimary,
        successContainer = Color(0xFF084231),
        warning = SolarAmber,
        warningContainer = SolarAmberDark,
        tileSurface = Color(0xFF15322C),
        tileSelectedStart = AuroraPrimary,
        tileSelectedEnd = AuroraSecondary,
        textMuted = Color(0xFF6B9E91)
    )
)

val SolarObsidianThemeBundle = ThemeBundle(
    id = "theme_solar",
    name = "Solar Obsidian",
    colorScheme = darkColorScheme(
        primary = SolarPrimary,
        onPrimary = Color(0xFF291800),
        primaryContainer = Color(0xFF4D3104),
        onPrimaryContainer = Color(0xFFFFE0A6),
        secondary = SolarSecondary,
        onSecondary = Color(0xFF2E0B03),
        secondaryContainer = Color(0xFF5A1D0E),
        onSecondaryContainer = Color(0xFFFFC1B3),
        tertiary = MintEmerald,
        onTertiary = Color(0xFF032117),
        background = SolarBg,
        onBackground = Color(0xFFFFF8EE),
        surface = SolarSurface,
        onSurface = Color(0xFFFFF8EE),
        surfaceVariant = SolarElevated,
        onSurfaceVariant = Color(0xFFD8C4A8),
        surfaceContainer = SolarSurface,
        surfaceContainerHigh = SolarElevated,
        outline = Color(0xFF483721),
        error = CoralPulse,
        onError = Color(0xFF2D040D),
        errorContainer = CoralPulseDark,
        onErrorContainer = Color(0xFFFFB2BE)
    ),
    extended = WordMasterExtendedColors(
        backgroundTop = Color(0xFF0E0A05),
        backgroundBottom = Color(0xFF1B130A),
        glassSurface = Color(0xBA21190F),
        glassSurfaceStrong = Color(0xDB2D2215),
        glassBorderStart = Color(0x88FFB838),
        glassBorderEnd = Color(0x66FF6B4A),
        glowPrimary = Color(0x2EFFB838),
        glowSecondary = Color(0x28FF6B4A),
        success = MintEmerald,
        successContainer = MintEmeraldDark,
        warning = SolarPrimary,
        warningContainer = Color(0xFF4D3104),
        tileSurface = Color(0xFF312516),
        tileSelectedStart = SolarPrimary,
        tileSelectedEnd = SolarSecondary,
        textMuted = Color(0xFFA08B6D)
    )
)

val CrimsonPulseThemeBundle = ThemeBundle(
    id = "theme_crimson",
    name = "Crimson Pulse",
    colorScheme = darkColorScheme(
        primary = CrimsonPrimary,
        onPrimary = Color(0xFF2B0310),
        primaryContainer = Color(0xFF560E25),
        onPrimaryContainer = Color(0xFFFFB8CC),
        secondary = CrimsonSecondary,
        onSecondary = Color(0xFF1E0436),
        secondaryContainer = Color(0xFF3A135F),
        onSecondaryContainer = Color(0xFFE3C2FF),
        tertiary = MintEmerald,
        onTertiary = Color(0xFF032117),
        background = CrimsonBg,
        onBackground = Color(0xFFFFF2F6),
        surface = CrimsonSurface,
        onSurface = Color(0xFFFFF2F6),
        surfaceVariant = CrimsonElevated,
        onSurfaceVariant = Color(0xFFDAB4C2),
        surfaceContainer = CrimsonSurface,
        surfaceContainerHigh = CrimsonElevated,
        outline = Color(0xFF4A2233),
        error = Color(0xFFFF7A6B),
        onError = Color(0xFF2D040D),
        errorContainer = CoralPulseDark,
        onErrorContainer = Color(0xFFFFB2BE)
    ),
    extended = WordMasterExtendedColors(
        backgroundTop = Color(0xFF0F060A),
        backgroundBottom = Color(0xFF1C0C18),
        glassSurface = Color(0xBA24111B),
        glassSurfaceStrong = Color(0xDB301624),
        glassBorderStart = Color(0x88FF4D7E),
        glassBorderEnd = Color(0x66A855F7),
        glowPrimary = Color(0x30FF4D7E),
        glowSecondary = Color(0x2BA855F7),
        success = MintEmerald,
        successContainer = MintEmeraldDark,
        warning = SolarAmber,
        warningContainer = SolarAmberDark,
        tileSurface = Color(0xFF331826),
        tileSelectedStart = CrimsonPrimary,
        tileSelectedEnd = CrimsonSecondary,
        textMuted = Color(0xFFA27788)
    )
)

val AllThemeBundles = listOf(
    CyberNeonThemeBundle,
    AuroraEmeraldThemeBundle,
    SolarObsidianThemeBundle,
    CrimsonPulseThemeBundle
)

fun themeBundleForId(themeId: String): ThemeBundle =
    AllThemeBundles.firstOrNull { it.id == themeId } ?: CyberNeonThemeBundle
