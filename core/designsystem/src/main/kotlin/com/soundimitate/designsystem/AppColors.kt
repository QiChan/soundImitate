package com.soundimitate.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/** Dark-mode flag provided by SoundImitateTheme. Defaults to true (app default). */
val LocalAppDarkTheme = staticCompositionLocalOf { true }

// Brand colors that remain in both modes
val BrandPurple = Color(0xFF6200EE)
val BrandDeepPurple = Color(0xFF3700B3)
val BrandLavender = Color(0xFF9D4EDD)
val BrandLight = Color(0xFFD0BCFF)

val DarkPrimary = Color(0xFFFFFFFF)
val DarkSecondary = Color(0xB3FFFFFF)
val DarkDisabled = Color(0x4DFFFFFF)

val LightPrimary = Color(0xFF1A1A2E)
val LightSecondary = Color(0x9E1A1A2E)
val LightDisabled = Color(0x4D1A1A2E)

/** Dark: purple gradient. Light: white/lavender gradient. */
@Composable
fun appBackgroundBrush(): Brush = if (LocalAppDarkTheme.current) {
    Brush.verticalGradient(colors = listOf(BrandDeepPurple, BrandPurple, BrandLavender))
} else {
    Brush.verticalGradient(colors = listOf(Color(0xFFF6F1FE), Color(0xFFEEE7FA), Color(0xFFFAEEFF)))
}

/** Primary readable text on the app background. */
@Composable
fun textPrimary(): Color = if (LocalAppDarkTheme.current) DarkPrimary else LightPrimary

/** Secondary / tertiary text on the app background. */
@Composable
fun textSecondary(): Color = if (LocalAppDarkTheme.current) DarkSecondary else LightSecondary

/** Text on a brand-colored (purple) surface stays white. */
val TextOnBrand = Color(0xFFFFFFFF)

/** Glass card: translucent brand in dark; white translucent on the light gradient. */
@Composable
fun glassCardBrush(): Brush = if (LocalAppDarkTheme.current) {
    Brush.verticalGradient(colors = listOf(Color(0x606200EE), Color(0x303700B3)))
} else {
    Brush.verticalGradient(colors = listOf(Color(0xF2FFFFFF), Color(0xE6F1ECFA)))
}

/** 1px border around glass cards. */
@Composable
fun glassCardBorderBrush(): Brush = if (LocalAppDarkTheme.current) {
    Brush.verticalGradient(colors = listOf(Color(0x40FFFFFF), Color(0x20FFFFFF)))
} else {
    Brush.verticalGradient(colors = listOf(Color(0x22000000), Color(0x12000000)))
}

@Composable
fun glassCardElevation(): Color = if (LocalAppDarkTheme.current) Color(0x206200EE) else Color(0x12000000)

/** Text-field colors, theme-aware. */
@Composable
fun textFieldColors() = androidx.compose.material3.TextFieldDefaults.colors(
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    focusedTextColor = textPrimary(),
    unfocusedTextColor = textPrimary(),
    focusedPlaceholderColor = textSecondary(),
    unfocusedPlaceholderColor = textSecondary(),
    focusedIndicatorColor = Color(0x806200EE),
    unfocusedIndicatorColor = Color(0x406200EE)
)

@Composable
fun glassCardShadow() = if (LocalAppDarkTheme.current) Color(0x206200EE) else Color(0x10000000)

/** Outlined text-field colors (search fields). */
@Composable
fun outlinedFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0x806200EE),
    unfocusedBorderColor = Color(0x806200EE),
    focusedContainerColor = if (LocalAppDarkTheme.current) Color(0x406200EE) else Color(0xFFFFFFFF),
    unfocusedContainerColor = if (LocalAppDarkTheme.current) Color(0x306200EE) else Color(0xFFF8F6FB),
    focusedTextColor = textPrimary(),
    unfocusedTextColor = textPrimary(),
    focusedPlaceholderColor = textSecondary(),
    unfocusedPlaceholderColor = textSecondary()
)
