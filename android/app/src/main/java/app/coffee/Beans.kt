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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.drawText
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

/** The main flavour as a coloured icon and name, the second one smaller and faded; tap to read why. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlavourRow(l: Label) {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    val major = flavourOf(l.major)
    val minor = flavourOf(l.minor)
    val why = l.whyFlavour
    fun ink(f: Flavour) = if (p.dark) androidx.compose.ui.graphics.lerp(f.color, Color.White, .3f) else f.color
    Column(Modifier.fillMaxWidth().animateContentSize().then(if (why != null) Modifier.tap(true) { open = !open } else Modifier)) {
        FlowRow(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            if (major == null) NotStated() else {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Glyph(major.icon, ink(major), 18.dp); Txt(major.name, size = 13f, weight = 650, color = ink(major))
                }
                if (minor != null) Row(Modifier.alpha(.7f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Glyph(minor.icon, ink(minor), 14.dp); Txt(minor.name, size = 12f, color = ink(minor))
                }
            }
        }
        if (open && why != null) {
            Column(
                Modifier.padding(top = 4.dp, bottom = 6.dp).fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(p.bg).border(1.dp, p.line, RoundedCornerShape(4.dp)).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Txt(if (major == null) "Flavour: not stated" else "Flavour: ${major.name}${minor?.let { ", then ${it.name}" } ?: ""}", size = 12f, weight = 700)
                Txt(why.reason, size = 13f)
                for (q in why.quotes) Txt("“$q”", size = 12.5f, italic = true, color = p.muted)
            }
        }
    }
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
    val flavour = flavourOf(bean.label?.major)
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
    Surface(modifier, bar = if (neutral) flavour?.color else null, stale = staleOn, tint = flavour?.color) {
        Row(if (rail != null) Modifier.height(IntrinsicSize.Min) else Modifier) {
            rail?.invoke()
            Column(Modifier.weight(1f).padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 14.dp).then(if (staleOn) Modifier.alpha(.78f) else Modifier), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (staleOn) Txt(
                    if (stale?.lastOk == null) "Roaster never read" else "Roaster out of date, read ${ageText(stale.ageMs())} ago",
                    size = 12f, weight = 700, color = p.no,
                )
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Txt(bean.roaster, size = 13f, weight = 600, color = if (neutral && flavour != null) flavour.color else p.accent)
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
                    if (l != null) {
                        FlavourRow(l)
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

/** The flavour wheel: one slice per family, fruit centred at the top under a Fruity arc that selects all four.
 *  Tap a slice to add or remove it; tap the centre to clear. */
@Composable
fun FlavourWheel(selected: Set<String>, onChange: (Set<String>) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val painters = FLAVOURS.map { androidx.compose.ui.graphics.vector.rememberVectorPainter(it.icon) }
    val step = 360f / FLAVOURS.size
    val start = -step * FRUITS.size / 2
    val allFruit = FRUITS.all { it in selected }
    val fruityText = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.Canvas(
        modifier.fillMaxWidth().widthIn(max = 300.dp).aspectRatio(1f).pointerInput(selected) {
            detectTapGestures { at ->
                val u = size.width / 260f
                val dx = at.x / u - 130f; val dy = at.y / u - 130f
                val r = kotlin.math.sqrt(dx * dx + dy * dy)
                val angle = ((Math.toDegrees(kotlin.math.atan2(dx.toDouble(), -dy.toDouble())).toFloat() - start) % 360f + 360f) % 360f
                val index = (angle / step).toInt().coerceIn(0, FLAVOURS.size - 1)
                when {
                    r < 40f -> onChange(emptySet())
                    r <= 112f -> FLAVOURS[index].key.let { onChange(if (it in selected) selected - it else selected + it) }
                    r <= 132f && index < FRUITS.size -> onChange(if (allFruit) selected - FRUITS.toSet() else selected + FRUITS)
                }
            }
        },
    ) {
        val u = size.width / 260f
        val center = Offset(130f * u, 130f * u)
        fun ring(r: Float) = androidx.compose.ui.geometry.Rect(center.x - r * u, center.y - r * u, center.x + r * u, center.y + r * u)
        FLAVOURS.forEachIndexed { i, f ->
            val on = f.key in selected
            val a = start + i * step
            val path = androidx.compose.ui.graphics.Path().apply {
                arcTo(ring(112f), a - 90f, step, true)
                arcTo(ring(44f), a - 90f + step, -step, false)
                close()
            }
            drawPath(path, if (on) f.color else androidx.compose.ui.graphics.lerp(p.panel, f.color, if (p.dark) .22f else .16f))
            drawPath(path, p.panel, style = Stroke(2.dp.toPx()))
            val mid = Math.toRadians((a + step / 2).toDouble())
            val iconSize = 22f * u
            val ix = center.x + 78f * u * kotlin.math.sin(mid).toFloat() - iconSize / 2
            val iy = center.y - 78f * u * kotlin.math.cos(mid).toFloat() - iconSize / 2
            val tint = if (on) Color.White else if (p.dark) androidx.compose.ui.graphics.lerp(f.color, Color.White, .3f) else f.color
            translate(ix, iy) { with(painters[i]) { draw(androidx.compose.ui.geometry.Size(iconSize, iconSize), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint)) } }
        }
        // The Fruity arc over the four fruit slices, with its name at the top.
        drawArc(if (allFruit) p.text else p.line, start - 90f + 2f, step * FRUITS.size - 4f, false, ring(117f).topLeft, ring(117f).size, style = Stroke(1.dp.toPx()))
        val label = fruityText.measure("FRUITY", androidx.compose.ui.text.TextStyle(color = if (allFruit) p.text else p.muted, fontSize = (9f * u / density).sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, letterSpacing = (1.1f * u / density).sp))
        drawRect(p.bg, Offset(center.x - label.size.width / 2f - 4f * u, center.y - 117f * u - label.size.height / 2f), androidx.compose.ui.geometry.Size(label.size.width + 8f * u, label.size.height.toFloat()))
        drawText(label, topLeft = Offset(center.x - label.size.width / 2f, center.y - 117f * u - label.size.height / 2f))
        if (selected.isNotEmpty()) {
            drawCircle(p.panel, 38f * u, center)
            drawCircle(p.line, 38f * u, center, style = Stroke(1.dp.toPx()))
            val k = 5f * u
            drawLine(p.muted, Offset(center.x - k, center.y - k), Offset(center.x + k, center.y + k), 1.6f * u, androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(p.muted, Offset(center.x + k, center.y - k), Offset(center.x - k, center.y + k), 1.6f * u, androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}
