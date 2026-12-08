package app.coffee

import androidx.compose.foundation.layout.Arrangement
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

/** The filter sheet: changes count only after Apply. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColumnScope.FilterContent(vm: AppState, session: Int, onClose: () -> Unit) {
    val p = LocalPalette.current
    var f by remember(session) { mutableStateOf(vm.filters) }
    val stale = vm.followedSources.filter { !it.upToDate }.map { it.roaster }.toSet()
    val results = vm.beans.count { matches(it, f, vm.roasters, stale) }
    val inScope = vm.beans.filter { it.roaster in vm.roasters }
    val processValues = inScope.flatMap { it.label?.process ?: emptyList() }.toSortedSet()
    val left = inScope.flatMap { it.label?.origins ?: emptyList() }.toMutableSet()
    val groups = ORIGIN_AREAS.map { (name, list) -> name to list.filter { left.remove(it) } }.filter { it.second.isNotEmpty() } +
        (if (left.isNotEmpty()) listOf("Other origins" to left.sorted()) else emptyList())

    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Heading("Filters", Modifier.weight(1f), size = 22f)
        Btn("Reset filters", { f = Filters() }, Modifier.height(40.dp), enabled = f.custom)
        IconBtn(Icons.Close, "Cancel and close filters", onClose)
    }
    Hairline(Modifier.padding(top = 8.dp))
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
        Section("Search") { Field(f.search, { f = f.copy(search = it.take(200)) }, placeholder = "Bean, roaster, origin…") }
        Section("Flavour") {
            val pool = vm.beans.filter { matches(it, f, vm.roasters, stale, skip = "flavour") }
            FlavourWheel(f.flavours, { keys -> pool.count { hasFlavour(it, keys, f.includeMinor) } }, { f = f.copy(flavours = it) })
            val names = WHEEL_INNER.flatMap { s -> if (s.keys.size > 1 && s.keys.all { it in f.flavours }) listOf(s.name) else s.keys.filter { it in f.flavours }.map { flavourOf(it)!!.name } }
            Muted(if (names.isEmpty()) "All flavours" else names.joinToString(", "), Modifier.fillMaxWidth(), size = 12.5f)
            CheckRow("Match second flavour", f.includeMinor, { f = f.copy(includeMinor = it) })
        }
        Section("Price per 100g: ${if (f.max >= 60) "any" else "$${f.max}"}") {
            HairSlider(f.max.toFloat(), { f = f.copy(max = it.toInt()) }, 5f, 60f)
        }
        Column(Modifier.padding(top = 10.dp)) {
            CheckRow("In stock only", f.inStock, { f = f.copy(inStock = it) })
            CheckRow("Surely in-stock lots only", f.trustedOnly, { f = f.copy(trustedOnly = it) })
            CheckRow("Archived beans", f.showArchived, { f = f.copy(showArchived = it) })
        }
        Section("Roast") {
            RoastRange(listOf("Light", "Medium", "Dark"), f.roastMin, f.roastMax) { low, high -> f = f.copy(roastMin = low, roastMax = high) }
            Muted(roastLabel(f), Modifier.fillMaxWidth(), size = 12.5f)
            CheckRow("Include possible fits", f.includeUnknown, { f = f.copy(includeUnknown = it) })
        }
        Section("Process") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (value in processValues) {
                    val mode = f.process[value]
                    Chip(value, mode ?: "", {
                        f = f.copy(process = when (mode) { null -> f.process + (value to "yes"); "yes" -> f.process + (value to "no"); else -> f.process - value })
                    })
                }
            }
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
        Btn("Apply", { vm.filters = f; onClose() }, primary = true)
    }
}
