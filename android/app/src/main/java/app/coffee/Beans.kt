package app.coffee

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** "not stated": a dashed pill, so it is not mistaken for a wide range. */
@Composable
private fun NotStated() {
    val p = LocalPalette.current
    Txt(
        "not stated", Modifier.drawBehind {
            drawRoundRect(p.muted, size = size, cornerRadius = CornerRadius(size.height / 2), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f))))
        }.padding(horizontal = 9.dp, vertical = 2.dp), size = 11f, italic = true, color = p.muted,
    )
}

@Composable
private fun Dot(dot: Color, state: String) {
    // state: "point" solid, "range" tinted, "out" faint outline, "full" solid, "empty" outline
    val solid = state == "point" || state == "full"
    Box(
        Modifier.size(10.dp).alpha(if (state == "out") .35f else 1f).clip(CircleShape)
            .background(if (solid) dot else if (state == "range") dot.copy(alpha = .3f) else Color.Transparent).border(1.5.dp, dot, CircleShape),
    )
}

/** One taste row: "clean  o o O o o  funky". A solid dot is the best guess, tinted dots its range; tap to read why. */
@Composable
fun TasteMeter(
    left: String, right: String, size: Int, point: Int?, range: List<Int>?, why: Why?, title: String, dot: Color, names: List<String>? = null,
) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    fun name(n: Int) = names?.getOrNull(n - 1) ?: n.toString()
    val lo = range?.getOrNull(0) ?: point
    val hi = range?.getOrNull(1) ?: point
    val span = if (point == null) "not stated" else if (lo == hi) name(point) else "${name(point)}, range ${name(lo!!)} to ${name(hi!!)}"
    Column(Modifier.fillMaxWidth().animateContentSize().then(if (why != null) Modifier.tap(true) { open = !open } else Modifier)) {
        Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Txt(left, Modifier.weight(1f), size = 12f, color = p.muted)
            if (point == null) NotStated() else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (n in 1..size) Dot(dot, if (n == point) "point" else if (lo != null && hi != null && n in lo..hi) "range" else "out")
            }
            Txt(right, Modifier.weight(1f), size = 12f, color = p.muted, align = TextAlign.End)
        }
        if (open && why != null) {
            Column(
                Modifier.padding(top = 4.dp, bottom = 6.dp).fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(p.bg).border(1.dp, p.line, RoundedCornerShape(4.dp)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Txt("$title: $span", size = 12f, weight = 700)
                Txt(why.reason, size = 13f)
                for (q in why.quotes) Txt("“$q”", size = 12.5f, italic = true, color = p.muted)
            }
        }
    }
}

/** The five-dot body meter: filled dots up to the score. */
@Composable
private fun BodyMeter(body: Int?, dot: Color) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt("bright", Modifier.weight(1f), size = 12f, color = p.muted)
        if (body == null) NotStated() else Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (n in 1..5) Dot(dot, if (n <= body) "full" else "empty")
        }
        Txt("rich", Modifier.weight(1f), size = 12f, color = p.muted, align = TextAlign.End)
    }
}

fun vibeOf(label: Label?): String? {
    val funk = label?.funk
    val body = label?.body
    if (funk == null || body == null || funk !in 1..5 || body !in 1..5) return null
    return "${if (funk >= 3) "funky" else "clean"}-${if (body >= 3) "rich" else "bright"}"
}

private fun firstSeen(value: String): String? {
    val t = instantOrNull(value) ?: return null
    return DateTimeFormatter.ofPattern("d MMM yyyy").format(t.atZone(ZoneId.of("Asia/Singapore")))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BeanCard(
    bean: Bean, saved: Boolean, stale: Source?, staleOn: Boolean, enabled: Boolean,
    onHeart: () -> Unit, onArchive: () -> Unit, modifier: Modifier = Modifier, rail: (@Composable () -> Unit)? = null,
) {
    val p = LocalPalette.current
    val uri = LocalUriHandler.current
    val quad = vibeOf(bean.label)?.let { p.quads[it] }
    val neutral = p.name == "neutral"
    val fly = LocalFlight.current
    var heartAt by remember { mutableStateOf(Offset.Zero) }
    val pop = remember { androidx.compose.animation.core.Animatable(1f) }
    var firstShown by remember { mutableStateOf(true) }
    androidx.compose.runtime.LaunchedEffect(saved) {
        if (!firstShown && saved) {
            pop.snapTo(.55f)
            pop.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = .32f, stiffness = 380f))
        }
        firstShown = false
    }
    Surface(modifier, bar = if (neutral) quad?.active else null, stale = staleOn, tint = quad?.active) {
        Row(if (rail != null) Modifier.height(IntrinsicSize.Min) else Modifier) {
            rail?.invoke()
            Column(Modifier.weight(1f).padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 14.dp).then(if (staleOn) Modifier.alpha(.78f) else Modifier), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (staleOn) Txt(
                    if (stale?.lastOk == null) "Roaster never read" else "Roaster out of date, read ${ageText(stale.ageMs())} ago",
                    size = 12f, weight = 700, color = p.no,
                )
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Txt(bean.roaster, size = 13f, weight = 600, color = if (neutral && quad != null) quad.fg else p.accent)
                        Txt(
                            bean.title, Modifier.then(if (bean.url.startsWith("http")) Modifier.tap(true) { uri.openUri(bean.url) } else Modifier),
                            size = 17f, weight = 600, font = HeadFont, lineHeight = 22f,
                        )
                    }
                    IconBtn(
                        if (saved) Icons.HeartFilled else Icons.Heart, if (saved) "Remove from Wish list: ${bean.title}" else "Add to Wish list: ${bean.title}",
                        { if (!saved) fly(heartAt); onHeart() },
                        Modifier.onGloballyPositioned { heartAt = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) },
                        tint = if (saved) p.no else p.muted, enabled = enabled, size = 38.dp, iconSize = 19.dp, glyphScale = pop.value,
                    )
                    IconBtn(if (bean.archived) Icons.Unarchive else Icons.Archive, if (bean.archived) "Restore: ${bean.title}" else "Archive: ${bean.title}", onArchive,
                        enabled = enabled, size = 38.dp, iconSize = 19.dp)
                }
                val l = bean.label
                FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(5.dp), itemVerticalAlignment = Alignment.CenterVertically) {
                    Txt(if (l?.origins.isNullOrEmpty()) "Origin not stated" else l!!.origins.joinToString(" + "), size = 13f, color = p.muted)
                    l?.process?.forEach { Tag(it) }
                }
                if (l != null && l.notes.isNotEmpty()) Txt(l.notes.joinToString(", "), size = 13f, italic = true, color = p.muted, maxLines = 2)
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Txt(if (bean.price == null) "Price unavailable" else "$%.2f".format(bean.price), size = 19f, weight = 700)
                        if (bean.price != null) Muted(
                            (bean.grams?.let { "%.0fg".format(it) } ?: "?g") + (bean.per100g?.let { ", $%.2f / 100g".format(it) } ?: ""), size = 12f,
                        )
                    }
                    if (bean.soldOut) Txt(
                        if (bean.gone) "Gone from roaster site" else "Sold out", size = 12f, weight = 700, color = p.no,
                        modifier = Modifier.border(1.dp, p.no.copy(alpha = .5f), RoundedCornerShape(3.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Column(Modifier.widthIn(max = 280.dp).fillMaxWidth()) {
                    Hairline(Modifier.padding(bottom = 9.dp))
                    Eyebrow("Taste profile")
                    Spacer(Modifier.height(3.dp))
                    if (l != null && l.hasFunk) {
                        TasteMeter("clean", "funky", 5, l.funk, l.funkRange, l.whyFunk, "Clean to funky", p.funkDot.takeIf { neutral } ?: p.accent)
                        BodyMeter(l.body, p.bodyDot.takeIf { neutral } ?: p.accent)
                        val roast = ROAST_LEVELS.indexOf((l.roast ?: "").lowercase()) + 1
                        val roastDot = p.roastDot.takeIf { neutral } ?: p.accent
                        if (l.roast == null) TasteMeter("light", "dark", 3, null, null, l.whyRoast, "Roast", roastDot, ROAST_LEVELS)
                        else if (roast > 0) TasteMeter("light", "dark", 3, roast, l.roastRange?.map { ROAST_LEVELS.indexOf(it) + 1 }, l.whyRoast, "Roast", roastDot, ROAST_LEVELS)
                    } else Muted("Not labelled")
                }
                firstSeen(bean.firstSeen)?.let { Muted("First seen $it", size = 11f) }
            }
        }
    }
}

@Composable
fun Tag(text: String) {
    val p = LocalPalette.current
    Txt(text, size = 12f, color = p.muted, modifier = Modifier.border(1.dp, p.line, RoundedCornerShape(2.dp)).padding(horizontal = 7.dp, vertical = 2.dp))
}

@Composable
fun ReplacementCard(r: Replacement, beans: Map<String, Bean>, enabled: Boolean, onDecide: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Surface(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Eyebrow("Same lot, new listing?", color = p.accent)
            Row { Txt("Before", Modifier.width(56.dp), size = 12f, color = p.muted); Txt(beans[r.oldId]?.title ?: r.oldId, Modifier.weight(1f), size = 14f, color = p.muted) }
            Row { Txt("Now", Modifier.width(56.dp), size = 12f, color = p.muted); Txt(beans[r.newId]?.title ?: r.newId, Modifier.weight(1f), size = 14f, weight = 600) }
            if (r.reason.isNotBlank()) Txt(r.reason, size = 13f)
            if (r.changes.isNotEmpty()) Muted(r.changes.joinToString(", "), size = 12f)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Btn("Accept", { onDecide(true) }, Modifier.weight(1f), primary = true, enabled = enabled)
                Btn("Reject", { onDecide(false) }, Modifier.weight(1f), enabled = enabled)
            }
        }
    }
}

/** The taste atlas: clean to funky left to right, bright to rich bottom to top. Tap a quadrant to filter by it. */
@Composable
fun Atlas(selected: String?, onSelect: (String?) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    BoxWithConstraints(modifier.fillMaxWidth().widthIn(max = 300.dp).aspectRatio(1f)) {
        val side = maxWidth
        Column(Modifier.fillMaxSize().padding(side * .18f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            for (row in listOf(listOf("clean-rich", "funky-rich"), listOf("clean-bright", "funky-bright"))) {
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (key in row) {
                        val q = p.quads.getValue(key)
                        val on = selected == key
                        val hint = VIBES.first { it.first == key }.third
                        val shape = RoundedCornerShape(2.dp)
                        Box(
                            Modifier.weight(1f).fillMaxSize().then(if (on) Modifier.shadow(5.dp, shape) else Modifier).clip(shape)
                                .background(if (on) q.active else q.bg).tap(true) { onSelect(if (on) null else key) }.padding(5.dp),
                            contentAlignment = Alignment.Center,
                        ) { Txt(hint, size = 10.5f, weight = 600, color = if (on) Color(0xFFFFFAF6) else q.fg, align = TextAlign.Center, lineHeight = 13f) }
                    }
                }
            }
        }
        Box(Modifier.fillMaxSize().drawBehind {
            val u = size.width / 100f
            val line = p.accent
            val w = 0.8.dp.toPx()
            fun seg(x1: Float, y1: Float, x2: Float, y2: Float) = drawLine(line, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u), w, androidx.compose.ui.graphics.StrokeCap.Round)
            seg(9f, 50f, 91f, 50f); seg(9f, 50f, 14f, 47f); seg(9f, 50f, 14f, 53f); seg(91f, 50f, 86f, 47f); seg(91f, 50f, 86f, 53f)
            seg(50f, 9f, 50f, 91f); seg(50f, 9f, 47f, 14f); seg(50f, 9f, 53f, 14f); seg(50f, 91f, 47f, 86f); seg(50f, 91f, 53f, 86f)
        })
        val mono = FontFamily.Monospace
        Txt("CLEAN", Modifier.align(Alignment.CenterStart).offset(x = 10.dp, y = (-16).dp), size = 10f, weight = 600, font = mono, spacing = .3f)
        Txt("FUNKY", Modifier.align(Alignment.CenterEnd).offset(x = (-10).dp, y = (-16).dp), size = 10f, weight = 600, font = mono, spacing = .3f)
        Txt("RICH", Modifier.align(Alignment.TopStart).padding(start = side / 2 + 10.dp, top = 11.dp), size = 10f, weight = 600, font = mono, spacing = .3f)
        Txt("BRIGHT", Modifier.align(Alignment.BottomStart).padding(start = side / 2 + 10.dp, bottom = 11.dp), size = 10f, weight = 600, font = mono, spacing = .3f)
    }
}
