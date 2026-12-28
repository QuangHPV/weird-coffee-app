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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.text.drawText
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Opens a lot's pin on the Farms map. */
val LocalShowOnMap = androidx.compose.runtime.staticCompositionLocalOf<(String) -> Unit> { {} }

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
    bean: Bean, saved: Boolean, vote: Int, tried: Boolean, stale: Source?, enabled: Boolean,
    onHeart: () -> Unit, onVote: (Int) -> Unit, onTried: () -> Unit, modifier: Modifier = Modifier, rail: (@Composable () -> Unit)? = null,
    pick: Pick? = null,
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
    Surface(modifier, bar = if (neutral) flavour?.color else null, tint = flavour?.color) {
        Row(if (rail != null) Modifier.height(IntrinsicSize.Min) else Modifier) {
            rail?.invoke()
            Column(Modifier.weight(1f).padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Txt(bean.roaster, size = 13f, weight = 600, color = if (neutral && flavour != null) flavour.color else p.accent)
                        Txt(
                            bean.title, Modifier.then(if (bean.url.startsWith("http")) Modifier.tap(true) { uri.openUri(bean.url) } else Modifier),
                            size = 17f, weight = 600, font = HeadFont, lineHeight = 22f,
                        )
                    }
                    val show = LocalShowOnMap.current
                    if (bean.onMap) IconBtn(Icons.MapPin, "Show on map: ${bean.title}", { show(bean.id) }, size = 38.dp, iconSize = 19.dp)
                    IconBtn(
                        if (saved) Icons.HeartFilled else Icons.Heart, if (saved) "Remove from Wish list: ${bean.title}" else "Add to Wish list: ${bean.title}",
                        { if (!saved) fly(heartAt); onHeart() },
                        Modifier.onGloballyPositioned { heartAt = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) },
                        tint = if (saved) p.no else p.muted, enabled = enabled, size = 38.dp, iconSize = 19.dp, glyphScale = pop.value,
                    )
                    IconBtn(if (tried) Icons.BagFilled else Icons.Bag, if (tried) "Not tried after all: ${bean.title}" else "I have tried this bag: ${bean.title}", onTried,
                        tint = if (tried) p.yes else p.muted, enabled = enabled, size = 38.dp, iconSize = 19.dp)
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
                            (bean.grams?.let { "%.0fg".format(it) } ?: "?g") + (bean.per100g?.let { ", $%.2f / 200g".format(per200(it)) } ?: ""), size = 12f,
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (tried && vote == 0) Txt("How was it?", size = 12.5f, weight = 700, color = p.yes)
                        VoteBox(bean.title, vote, onVote)
                    }
                    if (bean.soldOut) Txt(
                        if (bean.gone) "Gone from roaster site" else "Sold out", size = 12f, weight = 700, color = p.no,
                        modifier = Modifier.border(1.dp, p.no.copy(alpha = .5f), RoundedCornerShape(3.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Column(Modifier.widthIn(max = 280.dp).fillMaxWidth()) {
                    Hairline(Modifier.padding(bottom = 9.dp))
                    if (l != null) {
                        FlavourRow(l)
                        val roast = ROAST_LEVELS.indexOf((l.roast ?: "").lowercase()) + 1
                        val roastDot = p.roastDot.takeIf { neutral } ?: p.accent
                        if (l.roast == null) TasteMeter("light", "dark", 3, null, null, l.whyRoast, "Roast", roastDot, ROAST_LEVELS)
                        else if (roast > 0) TasteMeter("light", "dark", 3, roast, l.roastRange?.map { ROAST_LEVELS.indexOf(it) + 1 }, l.whyRoast, "Roast", roastDot, ROAST_LEVELS)
                    } else Muted("Not labelled")
                }
                pick?.let { WhyPicked(it) }
                val brews = brewKeys(l)
                if (brews.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (brew in BREWS) if (brew.key in brews) Box(Modifier.semantics { contentDescription = "Good for ${brew.name.lowercase()}" }) { Glyph(brew.icon, p.muted, 17.dp) }
                }
                firstSeen(bean.firstSeen)?.let {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        if (bean.isNew) Txt("New", Modifier.background(p.yes, RoundedCornerShape(3.dp)).padding(horizontal = 7.dp, vertical = 1.dp), size = 11f, weight = 700, color = p.panel)
                        Muted("First seen $it", size = 11f)
                    }
                }
                if (stale?.late == true) Txt(if (stale.lastOk == null) "Never checked" else "Checked ${ageText(stale.ageMs())} ago", size = 11f, weight = 650, color = p.warn)
            }
        }
    }
}

fun upColor(p: Palette) = if (p.dark) Color(0xFFFF8A50) else Color(0xFFD9480F)
fun downColor(p: Palette) = if (p.dark) Color(0xFF9AA8FF) else Color(0xFF4C5FD5)

/** Up arrow, your vote, down arrow. */
@Composable
private fun VoteBox(title: String, vote: Int, onVote: (Int) -> Unit) {
    val p = LocalPalette.current
    val color = if (vote > 0) upColor(p) else if (vote < 0) downColor(p) else p.text
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBtn(if (vote > 0) Icons.VoteUpFilled else Icons.VoteUp, if (vote > 0) "Take the upvote back: $title" else "Upvote: $title", { onVote(1) }, tint = color, size = 38.dp, iconSize = 19.dp)
        Txt(signed(vote), Modifier.width(22.dp), size = 14f, weight = 700, color = color, align = TextAlign.Center)
        IconBtn(if (vote < 0) Icons.VoteDownFilled else Icons.VoteDown, if (vote < 0) "Take the downvote back: $title" else "Downvote: $title", { onVote(-1) }, tint = color, size = 38.dp, iconSize = 19.dp)
    }
}

/** Why a bean was picked: a wild card, the traits you like, then the ones you do not. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhyPicked(pick: Pick) {
    val p = LocalPalette.current
    @Composable fun Mark(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color) = Row(
        Modifier.background(color.copy(alpha = .11f), RoundedCornerShape(12.dp)).padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) { Glyph(icon, color, 12.dp); Txt(text, size = 12f, weight = 600, color = color) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (pick.wild) Mark(Icons.Dice, "Wild card", p.text)
        for (trait in pick.good) Mark(Icons.VoteUpFilled, trait, upColor(p))
        for (trait in pick.bad) Mark(Icons.VoteDownFilled, trait, downColor(p))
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

/** The flavour wheel: the inner ring holds Fruity and the other families, the outer ring the four fruit groups over Fruity.
 *  Counts sit outside (Fruity's inside its slice). Unselected slices are tinted with a coloured icon, selected ones solid
 *  with a white icon, and a slice with nothing to find is faded. Tap a slice to add or remove it; tap the centre to clear.
 *  Drawn on the Mac page's grid: 244 by 280 units, centre at (122, 156). */
@Composable
fun FlavourWheel(selected: Set<String>, count: (List<String>) -> Int, onChange: (Set<String>) -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val painters = (WHEEL_INNER + WHEEL_OUTER).map { androidx.compose.ui.graphics.vector.rememberVectorPainter(it.icon) }
    val counts = (WHEEL_INNER + WHEEL_OUTER).map { count(it.keys) }
    val step = 360f / WHEEL_INNER.size
    val start = -step / 2
    val sub = step / WHEEL_OUTER.size
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    fun tap(slice: WheelSlice, n: Int) {
        val all = slice.keys.all { it in selected }
        if (!all && n == 0 && slice.keys.none { it in selected }) return
        onChange(if (all) selected - slice.keys.toSet() else selected + slice.keys)
    }
    androidx.compose.foundation.Canvas(
        modifier.fillMaxWidth().widthIn(max = 300.dp).aspectRatio(244f / 280f).pointerInput(selected, counts) {
            detectTapGestures { at ->
                val u = size.width / 244f
                val dx = at.x / u - 122f; val dy = at.y / u - 156f
                val r = kotlin.math.sqrt(dx * dx + dy * dy)
                val angle = ((Math.toDegrees(kotlin.math.atan2(dx.toDouble(), -dy.toDouble())).toFloat() - start) % 360f + 360f) % 360f
                when {
                    r < 28f -> onChange(emptySet())
                    r <= 101f -> (angle / step).toInt().coerceIn(0, WHEEL_INNER.size - 1).let { tap(WHEEL_INNER[it], counts[it]) }
                    r <= 145f && angle < step -> (angle / sub).toInt().coerceIn(0, WHEEL_OUTER.size - 1).let { tap(WHEEL_OUTER[it], counts[WHEEL_INNER.size + it]) }
                }
            }
        },
    ) {
        val u = size.width / 244f
        val center = Offset(122f * u, 156f * u)
        fun ring(r: Float) = androidx.compose.ui.geometry.Rect(center.x - r * u, center.y - r * u, center.x + r * u, center.y + r * u)
        fun at(r: Float, a: Float): Offset {
            val rad = Math.toRadians(a.toDouble())
            return Offset(center.x + r * u * kotlin.math.sin(rad).toFloat(), center.y - r * u * kotlin.math.cos(rad).toFloat())
        }
        fun slice(i: Int, s: WheelSlice, a: Float, span: Float, r0: Float, r1: Float, iconR: Float, iconSize: Float, countR: Float, inside: Boolean) {
            val chosen = s.keys.count { it in selected }
            val on = chosen == s.keys.size
            val n = counts[i]
            val faded = n == 0 && chosen == 0
            val alpha = if (faded) .3f else 1f
            val path = androidx.compose.ui.graphics.Path().apply {
                arcTo(ring(r1), a - 90f, span, true)
                arcTo(ring(r0), a - 90f + span, -span, false)
                close()
            }
            val fill = when { on -> s.color; chosen > 0 -> androidx.compose.ui.graphics.lerp(p.panel, s.color, .5f); else -> androidx.compose.ui.graphics.lerp(p.panel, s.color, if (p.dark) .26f else .2f) }
            drawPath(path, fill, alpha = alpha)
            drawPath(path, p.panel, style = Stroke(2f * u))
            val ink = if (on) Color.White else if (p.dark) androidx.compose.ui.graphics.lerp(s.color, Color.White, .3f) else s.color
            val c = at(iconR, a + span / 2)
            val px = iconSize * u
            translate(c.x - px / 2, c.y - px / 2) { with(painters[i]) { draw(androidx.compose.ui.geometry.Size(px, px), alpha = alpha, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(ink)) } }
            val text = measurer.measure("$n", androidx.compose.ui.text.TextStyle(
                color = if (on && inside) Color.White else if (on) p.text else p.muted, fontSize = (11f * u / density).sp,
                fontWeight = if (on) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Medium,
            ))
            val t = at(countR, a + span / 2)
            drawText(text, topLeft = Offset(t.x - text.size.width / 2f, t.y - text.size.height / 2f), alpha = alpha)
        }
        WHEEL_INNER.forEachIndexed { i, s -> slice(i, s, start + i * step, step, 32f, 100f, 64f, 24f, if (i == 0) 88f else 113f, i == 0) }
        WHEEL_OUTER.forEachIndexed { i, s -> slice(WHEEL_INNER.size + i, s, start + i * sub, sub, 102f, 142f, 122f, 17f, 151f, false) }
        if (selected.isNotEmpty()) {
            drawCircle(p.panel, 26f * u, center)
            drawCircle(p.line, 26f * u, center, style = Stroke(1.dp.toPx()))
            val k = 5f * u
            drawLine(p.muted, Offset(center.x - k, center.y - k), Offset(center.x + k, center.y + k), 1.6f * u, androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(p.muted, Offset(center.x + k, center.y - k), Offset(center.x - k, center.y + k), 1.6f * u, androidx.compose.ui.graphics.StrokeCap.Round)
        }
    }
}
