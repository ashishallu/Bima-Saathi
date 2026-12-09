package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Industrial Dark Frosted Liquid Glass Palette (Obsidian Graphite, Cool Periwinkle, Luminous Emerald, Platinum Glass)
val ObsidianBase = Color(0xFF161922)
val ObsidianMid = Color(0xFF1D212D)
val ObsidianDeep = Color(0xFF11141C)
val ObsidianOrbCenter = Color(0xFF474E61)
val ObsidianOrbMid = Color(0xFF2B303E)

// Frosted glass surfaces & specular borders
val GlassSurfaceFill = Color(0x882C3140)
val GlassSurfaceElevated = Color(0xA6363C4E)
val GlassSurfaceSoft = Color(0x66252A36)
val GlassRimTop = Color(0x61FFFFFF)
val GlassRimMid = Color(0x1CFFFFFF)
val GlassRimBottom = Color(0x36FFFFFF)

// Platinum light-glass tokens (for flagship AI bubbles & floating pill input bar)
val PlatinumBubbleTop = Color(0xFFE3E7F0)
val PlatinumBubbleBottom = Color(0xFFD2D8E6)
val PlatinumPillFill = Color(0xFFEAEDF4)
val PlatinumInk = Color(0xFF141824)
val PlatinumMutedInk = Color(0xFF4A5368)

// Text & cool periwinkle accents
val IceWhiteText = Color(0xFFF5F7FC)
val CoolSilverText = Color(0xFFB8C1D6)
val PeriwinkleAccent = Color(0xFF9CB4EE)
val PeriwinkleSoft = Color(0xFF839FD9)

// Semantic brand & status tokens (kept compatible with existing imports across screens)
val RoyalBluePrimary = Color(0xFF88A8F8)
val RoyalBlueBright = Color(0xFF9EB9FF)
val OnRoyalBluePrimary = Color(0xFF0C1830)
val RoyalBlueContainer = Color(0xFF253558)
val OnRoyalBlueContainer = Color(0xFFE2ECFF)

val ForestSecondary = Color(0xFF22B07D)
val OnForestSecondary = Color(0xFF042619)
val ForestContainer = Color(0xFF143A2D)
val OnForestContainer = Color(0xFFCFFAEA)

val TerracottaPrimary = Color(0xFFE07A5F)
val MarigoldTertiary = Color(0xFFF2B66D)
val OnMarigoldTertiary = Color(0xFF2E1900)
val MarigoldContainer = Color(0xFF3A2B18)
val OnMarigoldContainer = Color(0xFFFFE6C2)

val KhadiBackground = ObsidianBase
val CharcoalOnBackground = IceWhiteText
val CreamSurface = Color(0xFF1E222E)
val WarmSandSurfaceVariant = Color(0xFF282D3B)
val EarthyOutline = Color(0xFF596278)

// Legacy glassmorphism token aliases kept for smooth cross-file compatibility
val GlassLightSurface = GlassSurfaceFill
val GlassLightElevated = GlassSurfaceElevated
val GlassLightBorder = GlassRimTop
val GlassLightBorderSubtle = GlassRimMid
val GlassAccentBlueGlow = Color(0x3888A8F8)
val GlassAccentGreenGlow = Color(0x3322B07D)

val GlassDarkSurface = GlassSurfaceFill
val GlassDarkElevated = GlassSurfaceElevated
val GlassDarkBorder = GlassRimTop

val UrgentCrimson = Color(0xFFF87171)
val UrgentCrimsonContainer = Color(0xFF3E1D22)
val VerifiedGreen = Color(0xFF34D399)
val VerifiedGreenContainer = Color(0xFF133B2E)
val AmberWarning = Color(0xFFFBBF24)
val AmberWarningContainer = Color(0xFF3B2D14)

// Dark Theme explicit tokens
val RoyalBlueDark = RoyalBluePrimary
val OnRoyalBlueDark = OnRoyalBluePrimary
val RoyalBlueContainerDark = RoyalBlueContainer
val OnRoyalBlueContainerDark = OnRoyalBlueContainer

val ForestDark = ForestSecondary
val OnForestDark = OnForestSecondary
val ForestContainerDark = ForestContainer
val OnForestContainerDark = OnForestContainer

val MarigoldDark = MarigoldTertiary
val OnMarigoldDark = OnMarigoldTertiary
val MarigoldContainerDark = MarigoldContainer
val OnMarigoldContainerDark = OnMarigoldContainer

val DuskBackground = ObsidianBase
val WarmIvoryOnDark = IceWhiteText
val DuskSurface = CreamSurface
val DuskSurfaceVariant = WarmSandSurfaceVariant
