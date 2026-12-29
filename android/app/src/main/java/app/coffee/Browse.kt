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
import androidx.compose.runtime.setValue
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
fun BrowseScreen(vm: AppState, openProfiles: () -> Unit, openFilters: () -> Unit) {
    val p = LocalPalette.current
    val stale = vm.followedSources.filter { !it.upToDate }.associateBy { it.roaster }
    val staleNames = stale.keys
    val matched = sortBeans(vm.beans.filter { matches(it, vm.filters, vm.roasters, staleNames) }, vm.filters.sort)
    val focused = vm.beans.firstOrNull { it.id == vm.focusId }
    val byId = vm.beans.associateBy { it.id }
    val shown = when {
        focused == null || focused in matched -> matched
        else -> listOf(focused) + matched
    }
    val listState = rememberLazyListState()
    LaunchedEffect(vm.focusId) {
        val at = shown.indexOfFirst { it.id == vm.focusId }
        if (at >= 0) listState.scrollToItem(2 + (if (vm.filters.search.isBlank()) vm.replacements.size else 0) + at)
    }
    LazyColumn(state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 8.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Field(vm.filters.search, { vm.filters = vm.filters.copy(search = it.take(200)); vm.focusId = null }, Modifier.weight(1f), placeholder = "Search lots")
                Chip(vm.taste?.let { t -> t.profiles.firstOrNull { it.id == t.profile }?.name } ?: "Main", "", openProfiles, icon = Icons.Person)
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Txt("${shown.size} ${if (shown.size == 1) "bean" else "beans"}", size = 15f, weight = 700)
                Spacer(Modifier.weight(1f))
                Chip("All time", if (vm.filters.allTime) "on" else "", { vm.filters = vm.filters.copy(allTime = !vm.filters.allTime); vm.focusId = null }, Modifier.padding(end = 8.dp))
                IconBtn(Icons.Filters, if (vm.filters.custom) "Open filters, custom selection active" else "Open filters", openFilters, boxed = true,
                    tint = if (vm.filters.custom) p.accent else p.muted, size = 40.dp, badge = vm.filters.custom)
            }
        }
        if (vm.filters.search.isBlank()) items(vm.replacements, key = { "r" + it.oldId + it.newId }) { r -> ReplacementCard(r, byId, true) { vm.decide(r, it) } }
        items(shown, key = { it.id }) { bean ->
            BeanCard(
                bean, bean.id in vm.ranking, vm.votes[bean.id] ?: 0, bean.id in vm.tried, stale[bean.roaster], true,
                { vm.toggleWish(bean) }, { vm.vote(bean, it) }, { vm.toggleTried(bean) },
                if (bean.id == vm.focusId) Modifier.border(2.dp, p.accent, RoundedCornerShape(6.dp)) else Modifier,
            )
        }
        if (shown.isEmpty()) item {
            Column(Modifier.padding(vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Heading(if (vm.filters.search.isNotBlank()) "No lot with that name" else "No beans here yet", size = 20f)
                if (vm.filters.search.isBlank()) Muted("Try another filter or choose more roasters.")
                Spacer(Modifier.padding(4.dp))
                Btn("Open filters", openFilters, Modifier.width(150.dp))
            }
        }
    }
}

/** Pick a profile, or add one. Renaming and deleting are on the Mac. */
@Composable
fun ProfileSheet(vm: AppState, close: () -> Unit) {
    val p = LocalPalette.current
    var name by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (one in vm.taste?.profiles ?: emptyList()) Row(
            Modifier.fillMaxWidth().tap(!vm.busy) { if (one.id != vm.profile) vm.chooseProfile(one.id); close() }.padding(vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Txt(one.name, Modifier.weight(1f), size = 16f, weight = if (one.id == vm.profile) 700 else 500, color = if (one.id == vm.profile) p.accent else p.text)
            if (one.id == vm.profile) Glyph(Icons.Check, p.accent, 20.dp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Field(name, { name = it.take(40) }, Modifier.weight(1f), placeholder = "New profile")
            Btn("Add", { vm.addProfile(name.trim()); name = ""; close() }, enabled = name.isNotBlank() && !vm.busy)
        }
    }
}
