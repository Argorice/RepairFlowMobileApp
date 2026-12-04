package com.argorice.repairflow.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/** One semantic tone: tinted background, readable text, solid accent and hairline. */
@Immutable
data class Tone(val soft: Color, val ink: Color, val solid: Color, val line: Color)

/**
 * The same tokens as the web app's CSS variables (--rf-*), so both clients look like one product.
 */
@Immutable
data class RfColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surface2: Color,
    val surface3: Color,
    val line: Color,
    val lineStrong: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val accent: Color,
    val accentPressed: Color,
    val accentInk: Color,
    val accentSoft: Color,
    val accentLine: Color,
    val onAccent: Color,
    val neutral: Tone,
    val info: Tone,
    val warn: Tone,
    val success: Tone,
    val done: Tone,
    val danger: Tone,
    val chart1: Color,
    val chart2: Color,
    val chartGrid: Color,
    val scrim: Color,
) {
    val accentTone: Tone get() = Tone(accentSoft, accentInk, accent, accentLine)
}

val LightColors = RfColors(
    isDark = false,
    canvas = Color(0xFFF4F5F9),
    surface = Color(0xFFFFFFFF),
    surface2 = Color(0xFFF1F3F8),
    surface3 = Color(0xFFE7EAF2),
    line = Color(0xFFE3E6EE),
    lineStrong = Color(0xFFCDD2DE),
    ink = Color(0xFF0F172A),
    ink2 = Color(0xFF4A5268),
    ink3 = Color(0xFF656C82),
    accent = Color(0xFF4F46E5),
    accentPressed = Color(0xFF4338CA),
    accentInk = Color(0xFF4338CA),
    accentSoft = Color(0xFFEEF0FF),
    accentLine = Color(0xFFC7CDFD),
    onAccent = Color.White,
    neutral = Tone(Color(0xFFEEF0F4), Color(0xFF4A5268), Color(0xFF8A91A6), Color(0xFFDDE1EA)),
    info = Tone(Color(0xFFE9F5FD), Color(0xFF0369A1), Color(0xFF0EA5E9), Color(0xFFBFE3F9)),
    warn = Tone(Color(0xFFFFF6E5), Color(0xFFA1480A), Color(0xFFF59E0B), Color(0xFFFADF9E)),
    success = Tone(Color(0xFFE8F8F0), Color(0xFF047857), Color(0xFF10B981), Color(0xFFB5ECD3)),
    done = Tone(Color(0xFFD5F5E6), Color(0xFF065F46), Color(0xFF047857), Color(0xFF95DFBE)),
    danger = Tone(Color(0xFFFFF0F2), Color(0xFFBE123C), Color(0xFFF43F5E), Color(0xFFFBCDD5)),
    chart1 = Color(0xFF4F46E5),
    chart2 = Color(0xFF10B981),
    chartGrid = Color(0xFFE8EBF1),
    scrim = Color(0x660F172A),
)

val DarkColors = RfColors(
    isDark = true,
    canvas = Color(0xFF0B0D13),
    surface = Color(0xFF12151E),
    surface2 = Color(0xFF191D29),
    surface3 = Color(0xFF232838),
    line = Color(0xFF232838),
    lineStrong = Color(0xFF353C52),
    ink = Color(0xFFE8EAF2),
    ink2 = Color(0xFFA6ADC2),
    ink3 = Color(0xFF848CA6),
    accent = Color(0xFF5B5CF0),
    accentPressed = Color(0xFF6D70F5),
    accentInk = Color(0xFFA5B0FC),
    accentSoft = Color(0xFF6366F1).copy(alpha = 0.16f),
    accentLine = Color(0xFF818CF8).copy(alpha = 0.34f),
    onAccent = Color.White,
    neutral = Tone(Color(0xFF1D2130), Color(0xFFB4BACB), Color(0xFF7D859C), Color(0xFF2C3245)),
    info = Tone(Color(0xFF0EA5E9).copy(alpha = 0.14f), Color(0xFF7DD3FC), Color(0xFF38BDF8), Color(0xFF38BDF8).copy(alpha = 0.3f)),
    warn = Tone(Color(0xFFF59E0B).copy(alpha = 0.13f), Color(0xFFFCD34D), Color(0xFFFBBF24), Color(0xFFFBBF24).copy(alpha = 0.3f)),
    success = Tone(Color(0xFF10B981).copy(alpha = 0.13f), Color(0xFF6EE7B7), Color(0xFF34D399), Color(0xFF34D399).copy(alpha = 0.3f)),
    done = Tone(Color(0xFF10B981).copy(alpha = 0.24f), Color(0xFFA7F3D0), Color(0xFF10B981), Color(0xFF10B981).copy(alpha = 0.45f)),
    danger = Tone(Color(0xFFF43F5E).copy(alpha = 0.14f), Color(0xFFFDA4AF), Color(0xFFFB7185), Color(0xFFFB7185).copy(alpha = 0.3f)),
    chart1 = Color(0xFF818CF8),
    chart2 = Color(0xFF10B981),
    chartGrid = Color(0xFF222736),
    scrim = Color(0xA302040A),
)

val LocalRfColors = staticCompositionLocalOf { LightColors }
