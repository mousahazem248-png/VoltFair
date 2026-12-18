package com.voltfair.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.voltfair.app.ui.localization.ArabicStrings
import com.voltfair.app.ui.localization.EnglishStrings
import com.voltfair.app.ui.localization.LocalAppStrings

private val VoltFairDarkColorScheme = darkColorScheme(
    primary = Cyan500,
    onPrimary = Slate950,
    primaryContainer = Cyan900,
    onPrimaryContainer = Slate100,
    secondary = Emerald500,
    onSecondary = Slate950,
    secondaryContainer = Emerald900,
    onSecondaryContainer = Slate100,
    tertiary = Amber500,
    onTertiary = Slate950,
    tertiaryContainer = Amber900,
    onTertiaryContainer = Slate100,
    error = Rose500,
    onError = Slate100,
    errorContainer = Rose900,
    onErrorContainer = Slate100,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate850,
    onSurfaceVariant = Slate300,
    outline = Slate700,
    outlineVariant = Slate800
)

@Composable
fun VoltFairTheme(
    languageCode: String = "ar",
    content: @Composable () -> Unit
) {
    val isArabic = languageCode == "ar"
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = if (isArabic) ArabicStrings else EnglishStrings

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = VoltFairDarkColorScheme,
            typography = VoltFairTypography,
            content = content
        )
    }
}
