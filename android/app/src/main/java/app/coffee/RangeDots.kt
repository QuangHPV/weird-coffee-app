package app.coffee

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.abs

/**
 * A two-handle range over a few stops (light, medium, dark), like the Mac page's roast slider.
 * Only a handle held near its dot moves. A handle grows upward while held and shows the level it is over,
 * then settles on the nearest stop. Both handles can share a stop; they then sit side by side.
 */
@Composable
fun RoastRange(labels: List<String>, from: Int, to: Int, onChange: (Int, Int) -> Unit) {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val n = labels.size
    val current by rememberUpdatedState(Triple(from, to, onChange))
    var grab by remember { mutableIntStateOf(0) }          // 0 none, 1 the min handle, 2 the max handle
    var dragX by remember { mutableFloatStateOf(0f) }
    val lift by animateFloatAsState(if (grab != 0) 1f else 0f, label = "lift")

    BoxWithConstraints(Modifier.fillMaxWidth().height(100.dp)) {
        val widthPx = with(density) { maxWidth.toPx() }
        val padPx = with(density) { 26.dp.toPx() }
        val sidePx = with(density) { 11.dp.toPx() }
        val trackY = with(density) { 62.dp.toPx() }
        val reach = with(density) { 36.dp.toPx() }
        fun stopX(i: Int) = padPx + i * (widthPx - 2 * padPx) / (n - 1)
        fun nearest(x: Float) = (0 until n).minByOrNull { abs(stopX(it) - x) } ?: 0
        fun restMin(f: Int, t: Int) = stopX(f) - if (f == t) sidePx else 0f
        fun restMax(f: Int, t: Int) = stopX(t) + if (f == t) sidePx else 0f

        val minX = if (grab == 1) dragX else restMin(from, to)
        val maxX = if (grab == 2) dragX else restMax(from, to)
        val rise = with(density) { (9.dp * lift).toPx() }
        val radius = with(density) { (11.dp + 4.dp * lift).toPx() }

        Box(
            Modifier.fillMaxWidth().height(100.dp)
                .pointerInput(widthPx, n) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val (f, t, _) = current
                        val mx = restMin(f, t)
                        val xx = restMax(f, t)
                        val dMin = abs(down.position.x - mx)
                        val dMax = abs(down.position.x - xx)
                        val close = minOf(dMin, dMax) <= reach && abs(down.position.y - trackY) <= reach * 1.3f
                        if (!close) return@awaitEachGesture            // not near a dot: nothing moves
                        val which = if (dMin < dMax) 1 else if (dMax < dMin) 2 else if (down.position.x < mx) 1 else 2
                        down.consume()
                        grab = which
                        dragX = if (which == 1) mx else xx
                        val low = if (which == 1) stopX(0) else stopX(f)
                        val high = if (which == 1) stopX(t) else stopX(n - 1)
                        drag(down.id) { change ->
                            change.consume()
                            dragX = (dragX + (change.position.x - change.previousPosition.x)).coerceIn(low, high)
                        }
                        val stop = nearest(dragX)
                        val (cf, ct, callback) = current
                        if (which == 1) callback(minOf(stop, ct), ct) else callback(cf, maxOf(stop, cf))
                        grab = 0
                    }
                }
                .drawBehind {
                    val y = trackY
                    drawLine(p.line, Offset(stopX(0), y), Offset(stopX(n - 1), y), 3.dp.toPx())
                    drawLine(p.accent, Offset(minX.coerceAtLeast(stopX(0)), y), Offset(maxX.coerceAtMost(stopX(n - 1)), y), 3.dp.toPx())
                    for (i in 0 until n) {
                        val inside = stopX(i) >= minOf(minX, maxX) - 1f && stopX(i) <= maxOf(minX, maxX) + 1f
                        drawCircle(if (inside) p.accent else p.line, 3.5.dp.toPx(), Offset(stopX(i), y))
                    }
                    for ((index, x) in listOf(minX, maxX).withIndex()) {
                        val held = grab == index + 1
                        val cy = if (held) y - rise else y
                        val r = if (held) radius else 11.dp.toPx()
                        drawCircle(androidx.compose.ui.graphics.Color(0x33000000), r + 1.5.dp.toPx(), Offset(x, cy + 1.5.dp.toPx()))
                        drawCircle(p.panel, r, Offset(x, cy))
                        drawCircle(p.accent, r, Offset(x, cy), style = Stroke(2.dp.toPx()))
                        drawCircle(p.accent, 3.dp.toPx(), Offset(x, cy))
                    }
                },
        )
        // The level a held handle is over, rising above it.
        if (grab != 0) {
            val x = if (grab == 1) minX else maxX
            val dpX = with(density) { x.toDp() }
            val dpY = with(density) { (trackY - rise - radius).toDp() }
            Box(
                Modifier.offset(x = dpX - 34.dp, y = dpY - 36.dp * lift).width(68.dp).height(30.dp).alpha(lift)
                    .background(p.accent, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) { Txt(labels[nearest(dragX)], size = 12.5f, weight = 700, color = p.onAccent, align = TextAlign.Center) }
        }
        for (i in 0 until n) {
            val inside = i in from..to
            val dpX = with(density) { stopX(i).toDp() }
            Box(Modifier.offset(x = dpX - 36.dp, y = with(density) { (trackY + 24.dp.toPx()).toDp() }).width(72.dp), contentAlignment = Alignment.Center) {
                Txt(labels[i], size = 12f, weight = if (inside) 700 else 400, color = if (inside) p.text else p.muted, align = TextAlign.Center)
            }
        }
    }
}
