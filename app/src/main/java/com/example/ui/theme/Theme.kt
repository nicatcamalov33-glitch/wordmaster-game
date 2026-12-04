package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

val LocalWordMasterColors = staticCompositionLocalOf { CyberNeonThemeBundle.extended }

val WordMasterShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

object WordMasterThemeExtras {
    val colors: WordMasterExtendedColors
        @Composable
        @ReadOnlyComposable
        get() = LocalWordMasterColors.current
}

@Composable
fun WordMasterTheme(
    themeId: String = "cyber_neon",
    content: @Composable () -> Unit
) {
    val bundle = themeBundleForId(themeId)
    CompositionLocalProvider(LocalWordMasterColors provides bundle.extended) {
        MaterialTheme(
            colorScheme = bundle.colorScheme,
            typography = WordMasterTypography,
            shapes = WordMasterShapes,
            content = content
        )
    }
}
