package com.example.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

var isAppDarkMode by mutableStateOf(true)

// Brand & Surface Tokens (Dark: Cyber-Medical Obsidian / Light: Clinical Frost)
val CyanPrimary get() = if (isAppDarkMode) Color(0xFF00E5FF) else Color(0xFF0077B6)
val CyanSecondary get() = if (isAppDarkMode) Color(0xFF38BDF8) else Color(0xFF0284C7)
val DeepBackground get() = if (isAppDarkMode) Color(0xFF060A14) else Color(0xFFF3F7FB)
val SurfaceNavy get() = if (isAppDarkMode) Color(0xFF0E1628) else Color(0xFFFFFFFF)
val SurfaceElevated get() = if (isAppDarkMode) Color(0xFF15213A) else Color(0xFFEAF2FA)
val CardBorderNavy get() = if (isAppDarkMode) Color(0xFF1F304D) else Color(0xFFD2DFEE)

// Signal & Status Colors
val HealthyGreen get() = if (isAppDarkMode) Color(0xFF00E676) else Color(0xFF008F52)
val WarningAmber get() = if (isAppDarkMode) Color(0xFFFFB300) else Color(0xFFD97706)
val CriticalRed get() = if (isAppDarkMode) Color(0xFFFF3B5C) else Color(0xFFD91E36)

// Category Segment Colors
val VideoIndigo = Color(0xFF6366F1)
val ApkOrange = Color(0xFFF97316)

// Text & Contrast Tokens
val TextPrimary get() = if (isAppDarkMode) Color(0xFFF1F5F9) else Color(0xFF0F172A)
val TextSecondary get() = if (isAppDarkMode) Color(0xFF94A3B8) else Color(0xFF475569)
val MedicalGlowBlue get() = if (isAppDarkMode) Color(0x2E00E5FF) else Color(0x1F0077B6)
val OnAccentContent get() = if (isAppDarkMode) Color(0xFF04101C) else Color(0xFFFFFFFF)
val OnDangerWhite = Color(0xFFFFFFFF)
val PureWhite get() = if (isAppDarkMode) Color(0xFFFFFFFF) else Color(0xFF0F172A)
val PureBlack get() = if (isAppDarkMode) Color(0xFF000000) else Color(0xFFFFFFFF)
