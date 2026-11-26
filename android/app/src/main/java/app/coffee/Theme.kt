package app.coffee

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight

/** The colors of one taste quadrant: tile, text on it, and the strong version for cards and a selected tile. */
class Quad(val bg: Color, val fg: Color, val active: Color)

/** The three themes of the Mac page: Neutral and Coffee are light, Dark is pure black. */
class Palette(
    val name: String, val dark: Boolean,
    val bg: Color, val panel: Color, val text: Color, val muted: Color, val line: Color, val accent: Color,
    val yes: Color, val yesBg: Color, val no: Color, val noBg: Color, val ready: Color, val warn: Color,
    val action: Color, val tag: Color, val onAccent: Color,
    val quads: Map<String, Quad>,
    val funkDot: Color, val bodyDot: Color, val roastDot: Color,
)

private fun c(hex: Long) = Color(0xFF000000 or hex)

private fun quads(a: Triple<Long, Long, Long>, b: Triple<Long, Long, Long>, d: Triple<Long, Long, Long>, e: Triple<Long, Long, Long>) = mapOf(
    "clean-rich" to Quad(c(a.first), c(a.second), c(a.third)),
    "funky-rich" to Quad(c(b.first), c(b.second), c(b.third)),
    "clean-bright" to Quad(c(d.first), c(d.second), c(d.third)),
    "funky-bright" to Quad(c(e.first), c(e.second), c(e.third)),
)

val NeutralPalette = Palette(
    "neutral", false, c(0xFFFFFF), c(0xFFFFFF), c(0x000000), c(0x555555), c(0xD9D9D9), c(0x000000),
    c(0x1F7A3D), c(0xE6F3EA), c(0xC23B32), c(0xF9E5E3), c(0x2F6FB0), c(0xC98A2B),
    c(0x2F64A8), c(0x5B5BD6), c(0xFFFFFF),
    quads(Triple(0xF7EAD6, 0x6B4414, 0xA06414), Triple(0xEDDFF3, 0x5B2F72, 0x8A4FB0), Triple(0xDFF1E6, 0x1F5A3A, 0x278650), Triple(0xFBE1E8, 0x7A2840, 0xC23D63)),
    c(0x8A4FB0), c(0xD08A1C), c(0x7A4A2A),
)
val CoffeePalette = Palette(
    "coffee", false, c(0xFAF8F5), c(0xFFFFFF), c(0x2B2420), c(0x8A7F78), c(0xE8E2DC), c(0x7A4A2A),
    c(0x2F7D4F), c(0xE3F2E8), c(0xB3403A), c(0xF8E3E1), c(0x2F6FB0), c(0xC98A2B),
    c(0x7A4A2A), c(0xA8692A), c(0xFFFFFF),
    quads(Triple(0xEEE1D4, 0x73482E, 0x8F6043), Triple(0xEADDE5, 0x6E435D, 0x81516D), Triple(0xDCEBE4, 0x355F50, 0x4F806D), Triple(0xF0DFE3, 0x7C3F55, 0x9B5368)),
    c(0x7A4A2A), c(0x7A4A2A), c(0x7A4A2A),
)
val DarkPalette = Palette(
    "dark", true, c(0x000000), c(0x121212), c(0xECECEC), c(0x9A9A9A), c(0x2A2A2A), c(0xECECEC),
    c(0x5FB37A), c(0x0E1A12), c(0xE5534B), c(0x261211), c(0x6AA9E8), c(0xC98A2B),
    c(0x6AA9E8), c(0xA59CFF), c(0x000000),
    quads(Triple(0x1C1C1C, 0xDCDCDC, 0x444444), Triple(0x1C1C1C, 0xDCDCDC, 0x444444), Triple(0x1C1C1C, 0xDCDCDC, 0x444444), Triple(0x1C1C1C, 0xDCDCDC, 0x444444)),
    c(0xECECEC), c(0xECECEC), c(0xECECEC),
)

val LocalPalette = staticCompositionLocalOf { NeutralPalette }

@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun variable(resource: Int, weight: Int) = Font(
    resource, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

/** Manrope for text and Bricolage Grotesque for headings and coffee names, the pair the phone web app bundles. */
val BodyFont = FontFamily(*listOf(400, 500, 600, 700, 800).map { variable(R.font.manrope, it) }.toTypedArray())
val HeadFont = FontFamily(*listOf(400, 500, 600, 700, 800).map { variable(R.font.bricolage, it) }.toTypedArray())

/** theme is "system", "neutral", "coffee" or "dark". System follows the phone: Neutral by day, Dark by night. */
fun paletteFor(theme: String, systemDark: Boolean) = when (theme) {
    "dark" -> DarkPalette
    "coffee" -> CoffeePalette
    "neutral" -> NeutralPalette
    else -> if (systemDark) DarkPalette else NeutralPalette
}

@Composable
fun AppTheme(theme: String, content: @Composable (Palette) -> Unit) {
    val palette = paletteFor(theme, isSystemInDarkTheme())
    CompositionLocalProvider(LocalPalette provides palette) { content(palette) }
}
