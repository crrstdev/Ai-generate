package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF07070D)
val ObsidianSurface = Color(0xFF10111D)
val ObsidianElevated = Color(0xFF17192A)
val ObsidianBorder = Color(0xFF282B44)

val NeonPurple = Color(0xFF9D4EDD)
val NeonPurpleBright = Color(0xFFC77DFF)
val NeonPurpleDeep = Color(0xFF5A189A)
val ElectricBlue = Color(0xFF00D2FF)
val ElectricBlueDeep = Color(0xFF0077B6)
val CyberTeal = Color(0xFF00F5D4)
val CyberRose = Color(0xFFFF2A85)
val CyberAmber = Color(0xFFFFBE0B)

val CrispWhite = Color(0xFFF8F9FA)
val SlateMuted = Color(0xFF9BA3C2)
val SlateDim = Color(0xFF6B7394)

val StudioGradient = Brush.linearGradient(
    colors = listOf(NeonPurple, ElectricBlue),
)

val StudioCardGlowGradient = Brush.linearGradient(
    colors = listOf(Color(0x339D4EDD), Color(0x2200D2FF)),
)
