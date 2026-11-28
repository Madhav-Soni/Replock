package com.replock.app.core.designsystem

import androidx.compose.ui.graphics.Color

object AppColors {
    val BgTop: Color get() = Rl.Bg
    val BgBottom: Color get() = Rl.Bg
    val Surface: Color get() = Rl.Card
    val SurfaceHigh: Color get() = Rl.CardHigh
    val Outline: Color get() = if (Rl.isDark) Color(0x22FFFFFF) else Color(0x14000000)

    val TextPrimary: Color get() = Rl.TextPrimary
    val TextMuted: Color get() = Rl.TextMuted

    val Indigo: Color get() = Rl.Accent
    val Cyan: Color get() = Rl.Accent

    val Good: Color get() = Rl.Good
    val Warn = Color(0xFFFBBF24)
    val Bad = Color(0xFFF87171)
    val BadDeep = Color(0xFFB91C1C)
}

val BrandGradient: List<Color> get() = listOf(Rl.Accent, Rl.Accent)
