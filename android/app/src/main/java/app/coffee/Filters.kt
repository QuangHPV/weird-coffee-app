package app.coffee

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 22.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Eyebrow(title)
        content()
    }
}

private fun roastLabel(f: Filters) = when {
    f.roastMin == 0 && f.roastMax == 2 -> "All roast levels"
    f.roastMin == f.roastMax -> "${ROAST_LEVELS[f.roastMin].replaceFirstChar { it.uppercase() }} only"
    else -> "${ROAST_LEVELS[f.roastMin].replaceFirstChar { it.uppercase() }} to ${ROAST_LEVELS[f.roastMax].replaceFirstChar { it.uppercase() }}"
}

/** The process expression: tap a name to take it out, tap AND or OR to switch it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExprBox(expr: List<String>, onChange: (List<String>) -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(4.dp)
    FlowRow(
        Modifier.fillMaxWidth().clip(shape).background(p.bg).border(1.dp, p.line, shape).padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val cell = Modifier.height(34.dp).wrapContentHeight()
        if (expr.isEmpty()) Txt("Any process", cell, size = 13f, color = p.muted)
        expr.forEachIndexed { i, token ->
            when (token) {
                "(", ")" -> Txt(token, cell, size = 20f)
                "not" -> Txt("NOT", cell, size = 12f, weight = 800, color = p.no)
                "and", "or" -> Txt(token.uppercase(), cell.tap { onChange(expr.toMutableList().also { it[i] = if (token == "and") "or" else "and" }) }.padding(horizontal = 4.dp), size = 12f, weight = 800)
                else -> Txt(token, Modifier.clip(shape).background(p.accent).tap { onChange(dropTerm(expr, i)) }.then(cell).padding(horizontal = 10.dp), size = 13f, weight = 600, color = p.onAccent)
            }
        }
    }
}

/** The expression's own keyboard; the process chips below it are the other half. */
@Composable
private fun ExprKeys(expr: List<String>, onChange: (List<String>) -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(4.dp)
    val ends = isTerm(expr.lastOrNull())
    val joined = expr.lastOrNull().let { it == "and" || it == "or" }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((key, text) in listOf("and" to "AND", "or" to "OR", "not" to "NOT", "(" to "(", ")" to ")", "back" to "⌫", "clear" to "✕")) {
            val on = when (key) {
                "and", "or" -> ends || joined
                ")" -> ends && openBrackets(expr) > 0
                "back", "clear" -> expr.isNotEmpty()
                else -> true
            }
            Box(
                Modifier.weight(1f).height(44.dp).alpha(if (on) 1f else .35f).clip(shape).border(1.dp, p.line, shape)
                    .tap(on) { onChange(when (key) { "back" -> expr.dropLast(1); "clear" -> emptyList(); else -> typeExpr(expr, key) }) },
                contentAlignment = Alignment.Center,
            ) { Txt(text, size = 12.5f, weight = 700) }
        }
    }
}

/** The filter sheet: changes count only after Apply. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.FilterContent(vm: AppState, session: Int, onClose: () -> Unit) {
    val p = LocalPalette.current
    var f by remember(session) { mutableStateOf(vm.filters) }
    var roasters by remember(session) { mutableStateOf(vm.roasters) }   // the ones Browse, the Wish list and Activity show
    val stale = vm.followedSources.filter { !it.upToDate }.map { it.roaster }.toSet()
    val results = vm.beans.count { matches(it, f, roasters, stale) }
    val inScope = vm.beans.filter { it.roaster in roasters }
    val processValues = inScope.flatMap { it.label?.process?.ifEmpty { null } ?: listOf("unknown") }.toSortedSet()
    val left = inScope.flatMap { it.label?.origins ?: emptyList() }.toMutableSet()
    val groups = ORIGIN_AREAS.map { (name, list) -> name to list.filter { left.remove(it) } }.filter { it.second.isNotEmpty() } +
        (if (left.isNotEmpty()) listOf("Other origins" to left.sorted()) else emptyList())

    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Heading("Filters", Modifier.weight(1f), size = 22f)
        Btn("Reset filters", { f = Filters(search = f.search) }, Modifier.height(40.dp), enabled = f.custom)
        IconBtn(Icons.Close, "Cancel and close filters", onClose)
    }
    Hairline(Modifier.padding(top = 8.dp))
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
        Section("Flavour") {
            val pool = vm.beans.filter { matches(it, f, roasters, stale, skip = "flavour") }
            FlavourWheel(f.flavours, { keys -> pool.count { hasFlavour(it, keys, f.includeMinor) } }, { f = f.copy(flavours = it) })
            val names = WHEEL_INNER.flatMap { s -> if (s.keys.size > 1 && s.keys.all { it in f.flavours }) listOf(s.name) else s.keys.filter { it in f.flavours }.map { flavourOf(it)!!.name } }
            Muted(if (names.isEmpty()) "All flavours" else names.joinToString(", "), Modifier.fillMaxWidth(), size = 12.5f)
            CheckRow("Match second flavour", f.includeMinor, { f = f.copy(includeMinor = it) })
        }
        Section("Price per 200g: ${if (f.max >= 120) "any" else "$${f.max}"}") {
            HairSlider(f.max.toFloat(), { f = f.copy(max = it.toInt()) }, 10f, 120f)
        }
        Column(Modifier.padding(top = 10.dp)) {
            CheckRow("In stock only", f.inStock, { f = f.copy(inStock = it) })
            CheckRow("Surely in-stock lots only", f.trustedOnly, { f = f.copy(trustedOnly = it) })
            CheckRow("Disliked beans", f.showArchived, { f = f.copy(showArchived = it) })
        }
        Section("Roaster") {
            Column {
                for (name in vm.allRoasters) CheckRow(name, name in roasters,
                    { on -> if (on) roasters = roasters + name else if (roasters.size > 1) roasters = roasters - name },
                    count = vm.beans.count { it.roaster == name && matches(it, f, setOf(name), stale) }.toString())
            }
        }
        Section("Roast") {
            RoastRange(listOf("Light", "Medium", "Dark"), f.roastMin, f.roastMax) { low, high -> f = f.copy(roastMin = low, roastMax = high) }
            Muted(roastLabel(f), Modifier.fillMaxWidth(), size = 12.5f)
            CheckRow("Include possible fits", f.includeUnknown, { f = f.copy(includeUnknown = it) })
        }
        Section("Origin") {
            for ((name, countries) in groups) {
                var open by remember { mutableStateOf(false) }
                val chosen = countries.count { it in f.origins }
                Row(Modifier.fillMaxWidth().tap(true) { open = !open }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.tap(true) { f = f.copy(origins = if (chosen == countries.size) f.origins - countries.toSet() else f.origins + countries) }) { Check(chosen == countries.size) }
                    Spacer(Modifier.width(12.dp))
                    Txt(name, Modifier.weight(1f), size = 14.5f, weight = 500)
                    if (chosen > 0) Txt("$chosen", size = 12f, weight = 700, color = p.accent)
                    Spacer(Modifier.width(8.dp))
                    Glyph(if (open) Icons.Down else Icons.Forward, p.muted, 16.dp)
                }
                if (open) Column(Modifier.padding(start = 9.dp)) {
                    Column(Modifier.padding(start = 16.dp)) {
                        for (country in countries) CheckRow(country, country in f.origins, { on -> f = f.copy(origins = if (on) f.origins + country else f.origins - country) })
                    }
                }
            }
            if (inScope.any { it.label?.origins.isNullOrEmpty() }) {
                Hairline()
                CheckRow("Origin not stated", "unknown" in f.origins, { on -> f = f.copy(origins = if (on) f.origins + "unknown" else f.origins - "unknown") })
            }
        }
        Section("Brew") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (brew in BREWS) Chip(brew.name, if (brew.key in f.brews) "on" else "", {
                    f = f.copy(brews = if (brew.key in f.brews) f.brews - brew.key else f.brews + brew.key)
                }, icon = brew.icon)
            }
        }
        Section("Process") {
            val pool = vm.beans.filter { matches(it, f, roasters, stale, skip = "process") }
            ExprBox(f.expr) { f = f.copy(expr = it) }
            ExprKeys(f.expr) { f = f.copy(expr = it) }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (value in processValues) {
                    val count = pool.count { value in (it.label?.process?.ifEmpty { null } ?: listOf("unknown")) }
                    Chip(value, if (value in f.expr) "on" else "", { f = f.copy(expr = typeExpr(f.expr, value)) },
                        Modifier.alpha(if (count == 0) .45f else 1f), count = count.toString())
                }
            }
        }
        Section("Sort") {
            for ((key, label) in SORTS) {
                Row(Modifier.fillMaxWidth().tap(true) { f = f.copy(sort = key) }.padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Txt(label, Modifier.weight(1f), size = 14.5f, weight = if (f.sort == key) 700 else 400)
                    if (f.sort == key) Glyph(Icons.Check, p.accent, 18.dp)
                }
            }
        }
    }
    Hairline()
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Txt("$results ${if (results == 1) "bean" else "beans"}", Modifier.weight(1f), size = 13.5f, weight = 600, color = p.muted)
        Btn("Cancel", onClose)
        Btn("Apply", { vm.filters = f; if (roasters != vm.roasters) vm.saveRoasters(roasters); vm.focusId = null; onClose() }, primary = true)
    }
}
