package com.example.presentation.theme

import androidx.compose.ui.graphics.Color

// Neutral Monochrome Ramp (Dark Theme)
val BgPrimary = Color(0xFF000000)         // --bg
val SurfaceSheet = Color(0xFF111113)      // --surface-sheet (bottom sheets, context menus)
val Surface1 = Color(0xFF1C1C1E)          // --surface-1 (cards, rows, grouped lists)
val Surface2 = Color(0xFF2C2C2E)          // --surface-2 (elevated inputs, secondary buttons)
val Surface3 = Color(0xFF3A3A3C)          // --surface-3 (pressed / hover on surface-2)
val SeparatorColor = Color(0x1FFFFFFF)    // --separator rgba(255,255,255,0.12)

// Text Hierarchy
val TextPrimary = Color(0xFFFFFFFF)       // --text-1
val TextSecondary = Color(0xFF9A9AA0)     // --text-2
val TextTertiary = Color(0xFF6E6E73)      // --text-3 (disabled / decorative)

// Interactive Tint (System Blue)
val TintBlue = Color(0xFF0A84FF)          // --tint (dark mode active tab, links, artist names, toggles)
val TintSolid = Color(0xFF0071E3)         // --tint-solid (filled backgrounds with white label)
val OnTintSolid = Color(0xFFFFFFFF)       // --on-tint-solid

// Support Role Tokens (Mapped cleanly to System Blue & Monochrome surfaces)
val SupportColor = TintBlue
val SupportText = TextSecondary
val SupportBg = Surface2
val OnSupportBg = TextPrimary

// Status Colors (Separate from Lime)
val DangerColor = Color(0xFFFF453A)       // --danger
val SuccessColor = Color(0xFF30D158)      // --success
val WarningColor = Color(0xFFFF9F0A)      // --warning

// Liquid Glass Tokens (Dark)
val GlassBg = Color(0xD92C2C2E)           // rgba(44,44,46,0.85) denser frosted legibility
val GlassBorder = Color(0x2EFFFFFF)       // rgba(255,255,255,0.18) crisp specular rim
val GlassShadow = Color(0x66000000)       // rgba(0,0,0,0.40)
val ArtShadow = Color(0x73000000)         // rgba(0,0,0,0.45)

// Compatibility Aliases (mapped cleanly to the new monochrome + blue/lime system)
val BgSecondary = Surface1
val BgTertiary = Surface2
val SurfaceElevated = Surface1
val BorderSubtle = SeparatorColor
val BorderStrong = Surface3
val AccentPrimary = TintBlue
val AccentHover = TintSolid
val AccentMuted = Color(0x260A84FF)
val TextOnAccent = Color.White
val Success = SuccessColor
val Warning = WarningColor
val ErrorColor = DangerColor
