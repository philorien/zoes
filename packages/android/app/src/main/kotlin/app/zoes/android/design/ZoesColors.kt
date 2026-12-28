package app.zoes.android.design

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The iOS app's palette (`DesignSystem/Palette.swift`), itself the desktop theme's. Semantic hues come in tiers:
 * `…Bar` for dots and bars, the plain name for text on a surface, `…Background` for a tinted band.
 */
@Immutable
data class ZoesColors(
    val dark: Boolean,
    val bg: Color,
    /** Rows, cards, the composer. */
    val surface: Color,
    /** The hairline around groups and between rows. */
    val line: Color,
    val line2: Color,
    /** Chips, bubbles, the composer's pills. */
    val fill: Color,
    val text: Color,
    /** Meta lines, values, group headers. */
    val text2: Color,
    /** Placeholders, times, chevrons. */
    val text3: Color,
    /** Text on a `text` fill: the primary button. */
    val textInverse: Color,
    /** Running work and links. */
    val accent: Color,
    val accentBackground: Color,
    val green: Color,
    val greenBar: Color,
    val red: Color,
    /** "Needs you". */
    val amber: Color,
    val amberDot: Color,
    val amberBackground: Color,
    val codeBackground: Color,
    val codeChipText: Color,
    val codeChip: Color,
    /** The wash behind the top of the home screen. */
    val wash: Color,
)

private fun rgba(value: Long) = Color(
    red = ((value shr 24) and 0xFF).toInt(),
    green = ((value shr 16) and 0xFF).toInt(),
    blue = ((value shr 8) and 0xFF).toInt(),
    alpha = (value and 0xFF).toInt(),
)

val LightColors = ZoesColors(
    dark = false,
    bg = rgba(0xFFFCF5FF), surface = rgba(0xFFFFFFFF), line = rgba(0xE7E7E4FF), line2 = rgba(0xDADAD6FF),
    fill = rgba(0xEFEFECFF),
    text = rgba(0x1A1A18FF), text2 = rgba(0x686863FF), text3 = rgba(0x767671FF), textInverse = rgba(0xFFFFFFFF),
    accent = rgba(0x5546D9FF), accentBackground = rgba(0x5546D917),
    green = rgba(0x1D7F45FF), greenBar = rgba(0x2DA44EFF),
    red = rgba(0xC33A32FF),
    amber = rgba(0xA85A08FF), amberDot = rgba(0xE8912DFF), amberBackground = rgba(0xE8912D1F),
    codeBackground = rgba(0xFAFAF8FF), codeChipText = rgba(0x2F5FC0FF), codeChip = rgba(0xF1F1EEFF),
    wash = rgba(0x5546D926),
)

val DarkColors = ZoesColors(
    dark = true,
    bg = rgba(0x121212FF), surface = rgba(0x1B1B1AFF), line = rgba(0xFFFFFF14), line2 = rgba(0xFFFFFF21),
    fill = rgba(0xFFFFFF13),
    text = rgba(0xF3F3F0FF), text2 = rgba(0xA8A8A2FF), text3 = rgba(0x8D8D87FF), textInverse = rgba(0x111110FF),
    accent = rgba(0x9A91FAFF), accentBackground = rgba(0x9A91FA24),
    green = rgba(0x56C985FF), greenBar = rgba(0x3FB461FF),
    red = rgba(0xF2766EFF),
    amber = rgba(0xF3AB55FF), amberDot = rgba(0xF0A04AFF), amberBackground = rgba(0xF0A04A24),
    codeBackground = rgba(0x151514FF), codeChipText = rgba(0x7EA4E0FF), codeChip = rgba(0x262626FF),
    wash = rgba(0x9A91FA1F),
)
