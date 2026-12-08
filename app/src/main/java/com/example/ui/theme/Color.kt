package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light — Warm-Neutral Precision Palette
val LightPrimary = Color(0xFF2B3A67) // Deep Slate-Indigo
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFDCE2FF)
val LightOnPrimaryContainer = Color(0xFF0E1B42)

val LightSecondary = Color(0xFF535B6B)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFE3E7F0)
val LightOnSecondaryContainer = Color(0xFF1A202C)

val LightTertiary = Color(0xFFB8522E) // Terracotta-Amber (Focus Timers)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFDBD0)
val LightOnTertiaryContainer = Color(0xFF3F1304)

val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)
val LightErrorContainer = Color(0xFFFFDAD6)
val LightOnErrorContainer = Color(0xFF410002)

val LightBackground = Color(0xFFFCFBF9)
val LightOnBackground = Color(0xFF191A1D)
val LightSurface = Color(0xFFFCFBF9)
val LightOnSurface = Color(0xFF191A1D)
val LightSurfaceVariant = Color(0xFFEAE6DF)
val LightOnSurfaceVariant = Color(0xFF494B52)
val LightOutline = Color(0xFF7A7B80)
val LightOutlineVariant = Color(0xFFD6D2CA)

val LightSurfaceContainerLowest = Color(0xFFFFFFFF)
val LightSurfaceContainerLow = Color(0xFFF7F5F1)
val LightSurfaceContainer = Color(0xFFF1EEE8)
val LightSurfaceContainerHigh = Color(0xFFEAE6DF)
val LightSurfaceContainerHighest = Color(0xFFE2DDD5)

// Dark — Warm-Charcoal Precision Palette
val DarkPrimary = Color(0xFFB7C4FF)
val DarkOnPrimary = Color(0xFF13224D)
val DarkPrimaryContainer = Color(0xFF283764)
val DarkOnPrimaryContainer = Color(0xFFDCE2FF)

val DarkSecondary = Color(0xFFBFC6D6)
val DarkOnSecondary = Color(0xFF262D3B)
val DarkSecondaryContainer = Color(0xFF3A4252)
val DarkOnSecondaryContainer = Color(0xFFE3E7F0)

val DarkTertiary = Color(0xFFFFB59A)
val DarkOnTertiary = Color(0xFF5E200B)
val DarkTertiaryContainer = Color(0xFF81351B)
val DarkOnTertiaryContainer = Color(0xFFFFDBD0)

val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD6)

val DarkBackground = Color(0xFF131417)
val DarkOnBackground = Color(0xFFE9E6E1)
val DarkSurface = Color(0xFF131417)
val DarkOnSurface = Color(0xFFE9E6E1)
val DarkSurfaceVariant = Color(0xFF2B2D33)
val DarkOnSurfaceVariant = Color(0xFFC2C0BC)
val DarkOutline = Color(0xFF8D8B88)
val DarkOutlineVariant = Color(0xFF3B3D44)

val DarkSurfaceContainerLowest = Color(0xFF0E0F12)
val DarkSurfaceContainerLow = Color(0xFF181A1E)
val DarkSurfaceContainer = Color(0xFF1E2026)
val DarkSurfaceContainerHigh = Color(0xFF272A31)
val DarkSurfaceContainerHighest = Color(0xFF32363F)

@Immutable
data class CadenceExtendedColors(
    val priorityP1: Color,
    val priorityP1Container: Color,
    val priorityP2: Color,
    val priorityP2Container: Color,
    val priorityP3: Color,
    val priorityP3Container: Color,
    val priorityP4: Color,
    val priorityP4Container: Color,
    val streakSuccess: Color,
    val streakSuccessContainer: Color,
    val focusAccent: Color,
    val focusAccentContainer: Color,
)

val LightCadenceExtendedColors = CadenceExtendedColors(
    priorityP1 = Color(0xFFC62828), // P1 Crimson
    priorityP1Container = Color(0xFFFFEBEE),
    priorityP2 = Color(0xFFC47300), // P2 Amber
    priorityP2Container = Color(0xFFFFF3DF),
    priorityP3 = Color(0xFF1D5FD6), // P3 Cobalt
    priorityP3Container = Color(0xFFE6EFFF),
    priorityP4 = Color(0xFF646B78), // P4 Neutral
    priorityP4Container = Color(0xFFECEEF2),
    streakSuccess = Color(0xFF1F7A54),
    streakSuccessContainer = Color(0xFFE3F5EC),
    focusAccent = LightTertiary,
    focusAccentContainer = LightTertiaryContainer,
)

val DarkCadenceExtendedColors = CadenceExtendedColors(
    priorityP1 = Color(0xFFFF8A80), // P1 Crimson
    priorityP1Container = Color(0xFF4B1618),
    priorityP2 = Color(0xFFFFCA7A), // P2 Amber
    priorityP2Container = Color(0xFF472F0A),
    priorityP3 = Color(0xFF8AB4FF), // P3 Cobalt
    priorityP3Container = Color(0xFF142E5C),
    priorityP4 = Color(0xFF9EA5B2), // P4 Neutral
    priorityP4Container = Color(0xFF2A2E37),
    streakSuccess = Color(0xFF6AD5A4),
    streakSuccessContainer = Color(0xFF123B29),
    focusAccent = DarkTertiary,
    focusAccentContainer = DarkTertiaryContainer,
)
