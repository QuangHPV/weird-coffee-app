package app.coffee

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A status dot that sends out a slow ring while something needs attention or is running. */
@Composable
fun Pulse(color: Color, size: Dp = 10.dp, animate: Boolean = true) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "ring")
    Box(
        Modifier.size(size + 12.dp).drawBehind {
            if (animate) drawCircle(color.copy(alpha = (1f - t) * .55f), radius = (size.toPx() / 2) + t * 6.dp.toPx(), style = Stroke(1.5.dp.toPx()))
            drawCircle(color, radius = size.toPx() / 2)
        },
    )
}

@Composable
fun BrowseScreen(vm: AppState, openFilters: () -> Unit, openActivity: () -> Unit) {
    val p = LocalPalette.current
    val stale = vm.followedSources.filter { !it.upToDate }.associateBy { it.roaster }
    val staleNames = stale.keys
    val matched = sortBeans(vm.beans.filter { matches(it, vm.filters, vm.roasters, staleNames) }, vm.filters.sort)
    val focused = vm.beans.firstOrNull { it.id == vm.focusId }
    val shown = if (focused == null || focused in matched) matched else listOf(focused) + matched
    val byId = vm.beans.associateBy { it.id }
    val health = healthSummary(vm.followedSources)
    val archived = vm.beans.count { it.archived && it.roaster in vm.roasters }
    val listState = rememberLazyListState()
    LaunchedEffect(vm.focusId) {
        val at = shown.indexOfFirst { it.id == vm.focusId }
        if (at >= 0) listState.scrollToItem(1 + (if (health.tone != "ok") 1 else 0) + vm.replacements.size + at)
    }
    LazyColumn(state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 8.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Txt("${shown.size} ${if (shown.size == 1) "bean" else "beans"}", size = 15f, weight = 700)
                Spacer(Modifier.width(12.dp))
                Chip("Archived", if (vm.filters.showArchived) "on" else "", { vm.filters = vm.filters.copy(showArchived = !vm.filters.showArchived); vm.focusId = null }, count = archived.toString())
                Spacer(Modifier.weight(1f))
                IconBtn(Icons.Filters, if (vm.filters.custom) "Open filters, custom selection active" else "Open filters", openFilters, boxed = true,
                    tint = if (vm.filters.custom) p.accent else p.muted, size = 40.dp, badge = vm.filters.custom)
            }
        }
        if (health.tone != "ok") item {
            val tone = if (health.tone == "down") p.no else p.warn
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp)).background(lerp(p.panel, tone, .10f))
                    .border(1.dp, lerp(p.line, tone, .45f), RoundedCornerShape(5.dp)).tap(true, openActivity).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Pulse(tone, 8.dp, animate = health.tone == "down")
                Txt(health.title, Modifier.weight(1f).padding(start = 2.dp), size = 13.5f, weight = 600)
                Txt("Details ›", size = 13f, color = p.muted)
            }
        }
        items(vm.replacements, key = { "r" + it.oldId + it.newId }) { r -> ReplacementCard(r, byId, true) { vm.decide(r, it) } }
        items(shown, key = { it.id }) { bean ->
            BeanCard(
                bean, bean.id in vm.ranking, stale[bean.roaster], bean.roaster in staleNames, true,
                { vm.toggleWish(bean) }, { vm.setArchived(bean, !bean.archived) },
                if (bean.id == vm.focusId) Modifier.border(2.dp, p.accent, RoundedCornerShape(6.dp)) else Modifier,
            )
        }
        if (shown.isEmpty()) item {
            Column(Modifier.padding(vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Heading(if (vm.filters.showArchived) "Nothing archived yet" else "No beans here yet", size = 20f)
                Muted(if (vm.filters.showArchived) "Archive a bean to keep it out of Browse." else "Try another filter or choose more roasters.")
                Spacer(Modifier.padding(4.dp))
                Btn("Open filters", openFilters, Modifier.width(150.dp))
            }
        }
    }
}
