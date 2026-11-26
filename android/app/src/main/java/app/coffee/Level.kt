package app.coffee

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/**
 * The Wish list filter: a drawer. At rest it is one row (the level shown, "6 of 19") with a grab bar under it,
 * and it never changes the page's layout. Hold the bar and pull down: the other levels open over the list,
 * and letting go closes it on the level you stopped at.
 */
@Composable
fun LevelDrawer(labels: List<String>, level: Int, counts: List<Int>, total: Int, onChange: (Int) -> Unit) {
    val p = LocalPalette.current
    val density = LocalDensity.current
    val n = labels.size
    val current by rememberUpdatedState(Pair(level, onChange))
    val rowDp = 44.dp
    val grabDp = 28.dp
    val rowPx = with(density) { rowDp.toPx() }
    var grab by remember { mutableStateOf(false) }
    var dragY by remember { mutableFloatStateOf(0f) }                   // how far the bar is pulled, in pixels
    val open by animateFloatAsState(if (grab) 1f else 0f, spring(dampingRatio = .8f, stiffness = Spring.StiffnessMedium), label = "open")
    val extraPx = (if (grab || open > 0f) dragY else 0f) * open
    val shown = if (grab) (dragY / rowPx).roundToInt().coerceIn(0, n - 1) else level
    val shape = RoundedCornerShape(6.dp)

    // The footprint is fixed; the opened rows are drawn beyond it, over whatever is below.
    Box(Modifier.fillMaxWidth().height(rowDp + grabDp)) {
        Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true)) {
            Box(
                Modifier.fillMaxWidth().height(rowDp + with(density) { extraPx.toDp() })
                    .then(if (open > .02f) Modifier.shadow(16.dp * open, shape, clip = false) else Modifier)
                    .clip(shape).background(p.panel).border(1.dp, p.line, shape),
            ) {
                // Closed, the row of the current level sits at the top; open, the list starts at the first level.
                Column(Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).graphicsLayer { translationY = -level * rowPx * (1f - open) }) {
                    for (i in 0 until n) {
                        val lit = if (grab || open > .02f) i <= shown else i == level
                        Row(
                            Modifier.fillMaxWidth().height(rowDp)
                                .background(if (i == shown) p.accent.copy(alpha = .12f) else if (lit && open > .02f) p.accent.copy(alpha = .05f) else Color.Transparent)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Txt(labels[i], Modifier.weight(1f), size = 14.5f, weight = if (i == shown) 700 else 500, color = if (lit) p.text else p.muted)
                            Txt("${counts.getOrNull(i) ?: ""} of $total", size = 13f, weight = 600, color = p.muted)
                        }
                    }
                }
            }
            // The grab bar: the only part that moves the drawer.
            Box(
                Modifier.align(Alignment.CenterHorizontally).size(width = 140.dp, height = grabDp)
                    .pointerInput(n) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            dragY = current.first * rowPx
                            grab = true
                            drag(down.id) { change ->
                                change.consume()
                                dragY = (dragY + (change.position.y - change.previousPosition.y)).coerceIn(0f, (n - 1) * rowPx)
                            }
                            val chosen = (dragY / rowPx).roundToInt().coerceIn(0, n - 1)
                            dragY = chosen * rowPx
                            grab = false
                            if (chosen != current.first) current.second(chosen)
                        }
                    },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(width = 56.dp, height = 5.dp).background(p.accent, CircleShape)) }
        }
    }
}
