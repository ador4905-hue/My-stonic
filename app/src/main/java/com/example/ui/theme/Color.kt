package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Bioluminescent Midnight (Dark) Palette
val MidnightObsidian = Color(0xFF040711)
val DeepSapphireSurface = Color(0xFF0B1224)
val ElevatedMidnight = Color(0xFF121C36)
val ElectricCyan = Color(0xFF22D3EE)
val LuminousAzure = Color(0xFF38BDF8)
val CobaltAccent = Color(0xFF3B82F6)
val IceWhite = Color(0xFFF0F7FF)
val MistBlue = Color(0xFF94A3B8)
val SubtleMidnightBorder = Color(0xFF1E2D4F)

// Frosted Glacier Pearl (Light) Palette
val GlacierPearl = Color(0xFFF3F7FD)
val FrostedCard = Color(0xFFFFFFFF)
val SoftIceContainer = Color(0xFFE5EFFB)
val OceanSapphire = Color(0xFF026AA7)
val DeepCobalt = Color(0xFF1D4ED8)
val TealWave = Color(0xFF0891B2)
val MidnightInk = Color(0xFF0A1428)
val SlateInk = Color(0xFF475569)
val CrispFrostBorder = Color(0xFFCBD8EB)

// Shared Semantic Accents
val AuroraGreen = Color(0xFF10B981)
val AmberNotice = Color(0xFFF59E0B)
val CoralError = Color(0xFFEF4444)

@Immutable
data class StonicExtendedColors(
    val characterStageBg: Color,
    val characterRimGlow: Color,
    val userBubble: Color,
    val onUserBubble: Color,
    val assistantBubble: Color,
    val onAssistantBubble: Color,
    val subtleBorder: Color,
    val noticeBackground: Color,
    val noticeContent: Color,
    val cyanPulse: Color
)

val DarkStonicColors = StonicExtendedColors(
    characterStageBg = Color(0xFF020611),
    characterRimGlow = Color(0xFF0EA5E9),
    userBubble = Color(0xFF0C4A6E),
    onUserBubble = Color(0xFFF0F9FF),
    assistantBubble = Color(0xFF0F182F),
    onAssistantBubble = Color(0xFFE2E8F0),
    subtleBorder = Color(0xFF1E2D4F),
    noticeBackground = Color(0xFF17253B),
    noticeContent = Color(0xFF7DD3FC),
    cyanPulse = Color(0xFF22D3EE)
)

val LightStonicColors = StonicExtendedColors(
    characterStageBg = Color(0xFF030816),
    characterRimGlow = Color(0xFF0284C7),
    userBubble = Color(0xFF026AA7),
    onUserBubble = Color(0xFFFFFFFF),
    assistantBubble = Color(0xFFFFFFFF),
    onAssistantBubble = Color(0xFF0F172A),
    subtleBorder = Color(0xFFD0DCEB),
    noticeBackground = Color(0xFFE0F2FE),
    noticeContent = Color(0xFF0369A1),
    cyanPulse = Color(0xFF0891B2)
)

val LocalStonicColors = staticCompositionLocalOf { DarkStonicColors }
