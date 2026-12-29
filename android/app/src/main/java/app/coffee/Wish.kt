package app.coffee

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

@Composable
fun ShelfScreen(vm: AppState) {
    if (vm.animatedShelf) { AnimatedShelf(vm); return }
    Column {
        Row(Modifier.padding(16.dp, 8.dp, 16.dp, 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((key, name) in listOf("picks" to "For you", "wish" to "Wish list", "tried" to "Purchased")) Chip(name, if (vm.shelfTab == key) "on" else "", { vm.openShelf(key) })
        }
        when (vm.shelfTab) { "picks" -> PicksList(vm); "tried" -> PurchasedList(vm); else -> SavedList(vm) }
    }
}

/** The day's picks, then the vote sums they come from. */
@Composable
private fun PicksList(vm: AppState) {
    val p = LocalPalette.current
    val byId = vm.beans.associateBy { it.id }
    val stale = vm.sources.filter { !it.upToDate }.associateBy { it.roaster }
    val shown = vm.picks.filter { it.id in byId }
    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 8.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Txt("${shown.size} ${if (shown.size == 1) "bean" else "beans"}", Modifier.weight(1f), size = 15f, weight = 700)
                IconBtn(Icons.Shuffle, "Another selection", { vm.shuffle() }, boxed = true, tint = p.text, enabled = !vm.busy, size = 40.dp)
            }
        }
        items(shown, key = { it.id }) { pick ->
            val bean = byId.getValue(pick.id)
            BeanCard(
                bean, bean.id in vm.ranking, vm.votes[bean.id] ?: 0, bean.id in vm.tried, stale[bean.roaster], true,
                { vm.toggleWish(bean) }, { vm.vote(bean, it) }, { vm.toggleTried(bean) }, pick = pick,
            )
        }
        if (shown.isEmpty()) item { Heading("Nothing new in stock", Modifier.padding(vertical = 28.dp), size = 20f) }
        items(vm.taste?.tallies ?: emptyList(), key = { "t" + it.first }) { (name, rows) ->
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Eyebrow(name)
                for (row in rows) Row(Modifier.fillMaxWidth()) {
                    Txt(row.name, Modifier.weight(1f))
                    Txt(signed(row.sum), weight = 700, color = if (row.sum > 0) upColor(p) else if (row.sum < 0) downColor(p) else p.text)
                }
            }
        }
    }
}

/** Purchased bags, the last one marked first. */
@Composable
private fun PurchasedList(vm: AppState) {
    val byId = vm.beans.associateBy { it.id }
    val stale = vm.sources.filter { !it.upToDate }.associateBy { it.roaster }
    val shown = vm.tried.mapNotNull { byId[it] }
    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 8.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        items(shown, key = { it.id }) { bean ->
            BeanCard(
                bean, bean.id in vm.ranking, vm.votes[bean.id] ?: 0, true, stale[bean.roaster], true,
                { vm.toggleWish(bean) }, { vm.vote(bean, it) }, { vm.toggleTried(bean) },
            )
        }
        if (shown.isEmpty()) item { Heading("No purchased bags yet", Modifier.padding(vertical = 28.dp), size = 20f) }
    }
}

@Composable
private fun SavedList(vm: AppState) {
    val p = LocalPalette.current
    val byId = vm.beans.associateBy { it.id }
    val stale = vm.sources.filter { !it.upToDate }.associateBy { it.roaster }
    val staleNames = stale.keys
    val level = vm.wishLevel
    val shown = vm.ranking.filter { wishShows(byId[it], level, staleNames) }
    val counts = (0 until WISH_LEVELS.size).map { l -> vm.ranking.count { wishShows(byId[it], l, staleNames) } }
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current

    // While a card is dragged we reorder a local copy; the Mac is asked once, when the finger lifts.
    var order by remember { mutableStateOf(shown) }
    var dragging by remember { mutableStateOf<String?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(shown, dragging) { if (dragging == null) order = shown }
    val latestOrder by rememberUpdatedState(order)

    /** Puts the reordered shown beans back into the full list; hidden beans keep their places. */
    fun commit(next: List<String>) {
        val queue = next.iterator()
        val full = vm.ranking.map { if (it in shown) queue.next() else it }
        if (full != vm.ranking) vm.saveRanking(full)
    }
    fun move(index: Int, direction: Int) {
        val next = shown.toMutableList()
        next[index] = next[index + direction].also { next[index + direction] = next[index] }
        commit(next)
    }

    LazyColumn(state = listState, contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp, 8.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(Modifier.zIndex(3f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Txt("${vm.ranking.size} saved", size = 15f, weight = 700)
                LevelDrawer(WISH_LEVELS, level, counts, vm.ranking.size) { vm.chooseWishLevel(it) }
            }
        }
        itemsIndexed(order, key = { _, id -> id }) { index, id ->
            val bean = byId[id]
            val suggestion = vm.replacements.firstOrNull { it.oldId == id }
            val lifted = dragging == id
            val rail: @Composable () -> Unit = {
                Rail(index + 1, canUp = index > 0, canDown = index < order.size - 1, onUp = { move(index, -1) }, onDown = { move(index, 1) })
            }
            // Hold a card to pick it up, then drag it to a new place.
            val reorder = Modifier.pointerInput(id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { haptic.performHapticFeedback(HapticFeedbackType.LongPress); dragging = id; dragY = 0f },
                    onDrag = { change, amount ->
                        change.consume()
                        dragY += amount.y
                        val infos = listState.layoutInfo.visibleItemsInfo
                        val me = infos.firstOrNull { it.key == id }
                        if (me != null) {
                            val center = me.offset + me.size / 2f + dragY
                            val target = infos.firstOrNull { it.key != id && it.key is String && center > it.offset && center < it.offset + it.size }
                            if (target != null && latestOrder.contains(target.key as String)) {
                                val from = latestOrder.indexOf(id)
                                val to = latestOrder.indexOf(target.key as String)
                                val next = latestOrder.toMutableList()
                                next.removeAt(from)
                                next.add(to, id)
                                order = next
                                // The card takes the other card's place; keep it under the finger.
                                val newOffset = if (to > from) target.offset + target.size - me.size else target.offset
                                dragY -= (newOffset - me.offset)
                            }
                        }
                    },
                    onDragEnd = { val done = latestOrder; dragging = null; dragY = 0f; commit(done) },
                    onDragCancel = { dragging = null; dragY = 0f },
                )
            }
            val lift = (if (lifted) Modifier.zIndex(1f).graphicsLayer { translationY = dragY; scaleX = 1.02f; scaleY = 1.02f }.shadow(16.dp, androidx.compose.foundation.shape.RoundedCornerShape(6.dp)) else Modifier).then(reorder)
            when {
                suggestion != null -> Row(lift.height(IntrinsicSize.Min)) { rail(); ReplacementCard(suggestion, byId, true) { vm.decide(suggestion, it) } }
                bean != null -> BeanCard(
                    bean, true, vm.votes[bean.id] ?: 0, bean.id in vm.tried, stale[bean.roaster], true,
                    { vm.toggleWish(bean) }, { vm.vote(bean, it) }, { vm.toggleTried(bean) }, lift, rail,
                )
                else -> Surface(lift.fillMaxWidth()) {
                    Row(Modifier.height(IntrinsicSize.Min)) {
                        rail()
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Heading("Listing no longer available", size = 17f)
                            Muted(id, size = 12f)
                            Btn("Remove from Wish list", { vm.saveRanking(vm.ranking - id) })
                        }
                    }
                }
            }
        }
        if (shown.isEmpty()) item {
            Column(Modifier.padding(vertical = 28.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Heading(if (vm.ranking.isNotEmpty()) "Nothing at this level" else "Your Wish list is empty", size = 20f)
                Muted(if (vm.ranking.isNotEmpty()) "Pull the drawer down to Everything to see all saved beans." else "Find a bean you like and tap its heart.")
            }
        }
    }
}

/** The rank rail at the card's left: position and move arrows. */
@Composable
private fun Rail(position: Int, canUp: Boolean, canDown: Boolean, onUp: () -> Unit, onDown: () -> Unit) {
    val p = LocalPalette.current
    Row(Modifier.fillMaxHeight().width(IntrinsicSize.Min)) {
        Column(
            Modifier.width(54.dp).fillMaxHeight().background(p.bg).padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Txt("$position", size = 22f, weight = 700, color = p.accent, font = FontFamily.Monospace)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ArrowBtn(Icons.Up, "Move up", canUp, onUp)
                ArrowBtn(Icons.DownArrow, "Move down", canDown, onDown)
            }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(p.line))
    }
}

@Composable
private fun ArrowBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, desc: String, enabled: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Box(
        Modifier.size(30.dp).alpha(if (enabled) 1f else .35f).background(p.panel, androidx.compose.foundation.shape.RoundedCornerShape(3.dp))
            .androidBorder(p.line).tap(enabled, onClick),
        contentAlignment = Alignment.Center,
    ) { Glyph(icon, p.muted, 16.dp) }
}

private fun Modifier.androidBorder(color: androidx.compose.ui.graphics.Color) =
    this.then(Modifier.border(1.dp, color, androidx.compose.foundation.shape.RoundedCornerShape(3.dp)))
