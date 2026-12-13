package app.coffee

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.alpha
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import org.json.JSONObject

/** New and restocked are green, sold out and gone are red, as on the Mac. */
private fun eventTone(kind: String, p: Palette) = if (kind == "new" || kind == "restocked") p.yes else p.no

/** "Manual, 2 new, 1 sold out" with each change in its color. */
private fun runSummary(run: Run, roasters: Set<String>, p: Palette): AnnotatedString = buildAnnotatedString {
    append("${runSource(run)}, ")
    if (run.status == "running") { append("In progress"); return@buildAnnotatedString }
    val changes = run.changes(roasters)
    val parts = EVENT_LABELS.mapNotNull { (kind, label) -> changes.count { it.kind == kind }.takeIf { it > 0 }?.let { Triple(kind, it, label.lowercase()) } }
    if (parts.isEmpty()) { append("No changes"); return@buildAnnotatedString }
    parts.forEachIndexed { i, (kind, count, label) ->
        if (i > 0) append(", ")
        withStyle(SpanStyle(color = eventTone(kind, p), fontWeight = FontWeight.Bold)) { append("$count $label") }
    }
}

private val ORDER = mapOf("suggested" to 0, "paused" to 1, "old" to 2, "ok" to 3)

private fun stateText(s: Source) = when (s.state) {
    "suggested" -> "Scan suggested now"
    "paused" -> "Paused, try after ${s.nextTry?.let { activityDay(it.toString()) } ?: "later"}"
    "old" -> "Not updated in a week"
    else -> "Up to date"
}

@Composable
fun ActivityScreen(vm: AppState) {
    var openId by remember { mutableStateOf<Int?>(null) }
    val open = vm.runs.firstOrNull { it.id == openId }
    BackHandler(open != null) { openId = null }
    if (open != null) { RunDetail(vm, open) { openId = null }; return }

    val p = LocalPalette.current
    val roasters = vm.roasters
    val important = { run: Run -> run.changes(roasters).isNotEmpty() || run.labeledCount > 0 || run.status in listOf("running", "interrupted") || (run.queue.isEmpty() && run.status in listOf("partial", "failed")) }
    val visible = vm.runs.filterIndexed { i, run -> vm.quietScans || i == 0 || important(run) }
    val hidden = vm.runs.size - visible.size
    LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Eyebrow("Recent history")
        }
        vm.running?.let { run -> item { LiveRun(run) } }
        item { SourcePanel(vm) }
        item { Eyebrow("Scans", Modifier.padding(top = 6.dp)) }
        items(visible, key = { it.id }) { run ->
            Surface(Modifier.fillMaxWidth().tap(true) { openId = run.id }, flat = true) {
                Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Txt(activityDay(run.startedAt), size = 15f, weight = 650)
                        TxtA(runSummary(run, roasters, p), size = 12.5f, color = p.muted)
                    }
                    rowMark(run)?.let { mark ->
                        val tone = if (mark == "Refreshing") p.accent else p.warn
                        Txt(mark, size = 11.5f, weight = 700, color = tone, modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(tone.copy(alpha = .12f)).padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                    Spacer(Modifier.width(8.dp))
                    Glyph(Icons.Forward, p.muted, 18.dp)
                }
            }
        }
        if (vm.runs.isEmpty()) item { Muted("No refreshes yet.") }
        if (hidden > 0 || vm.quietScans) item {
            Btn(if (vm.quietScans) "Hide quiet scans" else "Show $hidden quiet ${if (hidden == 1) "scan" else "scans"}", { vm.chooseQuietScans(!vm.quietScans) })
        }
    }
}

/** The refresh that is running now: its stages and how far scraping has got. */
@Composable
private fun LiveRun(run: JSONObject) {
    val p = LocalPalette.current
    val total = run.optInt("roasters_total")
    val done = run.optInt("roasters_done")
    Surface(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pulse(p.accent, 8.dp)
                Txt("Refreshing now", size = 15f, weight = 700)
            }
            for (line in stages(run)) Txt(line, size = 13.5f, color = p.muted)
            if (total > 0) Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(p.line)) {
                Box(Modifier.fillMaxWidth(done.toFloat() / total).height(4.dp).background(p.yes))
            }
        }
    }
}

/** One row per roaster: a dot for its state, a strip of recent results, its age, and a tick to pick it for a scan. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SourcePanel(vm: AppState) {
    val p = LocalPalette.current
    val sources = vm.followedSources
    val stale = sources.filter { it.locked || !it.upToDate }
    val choice = vm.scanChoice.ifEmpty { if (stale.isNotEmpty()) "stale" else "mine" }
    var picked by remember { mutableStateOf(setOf<String>()) }   // the custom selection
    val chosen = when (choice) { "stale" -> stale; "mine" -> sources; "all" -> vm.sources; else -> vm.sources.filter { it.roaster in picked } }.map { it.roaster }.toSet()
    // "All" and "Custom" list every roaster, the other choices the followed ones.
    val list = (if (choice == "all" || choice == "custom") vm.sources else sources).sortedWith(compareBy<Source> { ORDER[it.state] ?: 9 }.thenByDescending { it.ageMs() ?: Long.MAX_VALUE })
    if (list.isEmpty()) return
    val health = healthSummary(sources)
    val share = sources.count { it.upToDate && !it.locked }.toFloat() / sources.size
    val tone = if (health.tone == "ok") p.yes else Color.hsv(share * 125f, .55f, if (p.dark) .75f else .62f)
    val busy = vm.busy || vm.running != null
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(lerp(p.panel, tone, .09f)).border(1.dp, lerp(p.line, tone, .42f), RoundedCornerShape(6.dp)),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pulse(tone, 10.dp, animate = health.tone == "down")
                Column(Modifier.weight(1f)) {
                    Txt(health.title, size = 15f, weight = 700)
                    if (health.detail.isNotBlank()) Muted(health.detail, size = 12.5f)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for ((key, label) in listOf("stale" to "Out of date (${stale.size})", "mine" to "My roasters (${sources.size})", "all" to "All roasters (${vm.sources.size})", "custom" to "Custom")) {
                    Chip(label, if (choice == key) "on" else "", { if (key == "custom" && choice != key) picked = chosen; vm.chooseScan(key) })
                }
            }
            Btn("Scan ${chosen.size} ${if (chosen.size == 1) "roaster" else "roasters"}", { vm.scanFromPhone(chosen.toList()) }, enabled = !busy && chosen.isNotEmpty(), primary = true)
            if (vm.relayNote.isNotBlank()) Muted(vm.relayNote, size = 12.5f)
        }
        for (s in list) {
            Hairline()
            val dot = when (s.state) { "suggested" -> p.ready; "paused" -> p.no; "old" -> p.warn; else -> p.yes }
            val on = s.roaster in chosen
            Row(
                Modifier.fillMaxWidth().background(if (on) p.accent.copy(alpha = .09f) else Color.Transparent)
                    .alpha(if (on) 1f else .5f).tap(!busy) { picked = if (on) chosen - s.roaster else chosen + s.roaster; vm.chooseScan("custom") }.padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Check(on, 18.dp)
                Spacer(Modifier.width(12.dp))
                Box(Modifier.size(9.dp).background(dot, CircleShape))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt(s.roaster, Modifier.weight(1f), size = 14.5f, weight = 650)
                        Muted(if (s.lastOk == null) "Never read" else "Read ${ageText(s.ageMs())} ago", size = 12f)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                        for (h in s.history.takeLast(14)) Box(Modifier.width(6.dp).height(13.dp).background(if (h == "ok") p.yes else p.no, RoundedCornerShape(1.dp)))
                        Spacer(Modifier.weight(1f))
                        Txt(stateText(s), size = 12f, weight = 650, color = dot)
                    }
                }
            }
        }
    }
}

@Composable
fun RunDetail(vm: AppState, run: Run, onBack: () -> Unit) {
    val p = LocalPalette.current
    val uri = LocalUriHandler.current
    val roasters = vm.roasters
    val byId = vm.beans.associateBy { it.id }
    LazyColumn(contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.tap(true, onBack), verticalAlignment = Alignment.CenterVertically) {
                    Glyph(Icons.Back, p.muted, 18.dp); Txt("Activity", size = 13.5f, color = p.muted, weight = 600)
                }
                Heading(activityDay(run.startedAt), size = 24f)
                Muted("${runSource(run)} refresh${if (run.status == "running") ", in progress" else ""}")
            }
        }
        runPlan(run)?.let { (summary, rows) ->
            item {
                Surface(Modifier.fillMaxWidth(), flat = true) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Txt(summary, size = 15f, weight = 700)
                        for ((name, state, text) in rows) Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).background(if (state == "ok") p.yes else if (state == "failed") p.no else p.warn, CircleShape))
                            Spacer(Modifier.width(10.dp))
                            Txt(name, Modifier.weight(1f), size = 14f)
                            Txt(text, size = 12.5f, color = p.muted)
                        }
                    }
                }
            }
        }
        if (run.status == "running") item {
            Surface(Modifier.fillMaxWidth(), flat = true) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { Eyebrow("Now"); stages(run.raw).forEach { Txt(it, size = 14f) } }
            }
        } else if (run.labeledCount > 0) item { Muted(stages(run.raw)[1].removePrefix("Processing successful, ")) }
        val changes = run.changes(roasters)
        for ((kind, label) in EVENT_LABELS) {
            val items = changes.filter { it.kind == kind }
            if (items.isEmpty()) continue
            val tone = eventTone(kind, p)
            item {
                Surface(Modifier.fillMaxWidth(), bar = tone, flat = true) {
                    Column(Modifier.padding(start = 19.dp, end = 16.dp, top = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Eyebrow("$label, ${items.size}", color = tone)
                        for (e in items) Column(Modifier.fillMaxWidth().then(if (e.url.startsWith("http")) Modifier.tap(true) { uri.openUri(e.url) } else Modifier)) {
                            Muted(e.roaster, size = 12f)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Txt(e.title, Modifier.weight(1f), size = 14.5f, weight = 550)
                                if (byId[e.beanId]?.archived == true) Tag("Archived")
                            }
                        }
                    }
                }
            }
        }
        if (changes.isEmpty()) item { Muted("No listing changes from your roasters.") }
        val lines = (if (!run.legacy && run.status != "running") stages(run.raw) else emptyList()) +
            listOf(run.raw.optString("scrape_error"), run.raw.optString("label_error"), run.raw.optString("error"))
        val error = lines.filter { it.isNotBlank() && it != "null" }.joinToString("\n")
        if (error.isNotBlank() && run.status != "running" && (run.legacy || run.status in listOf("partial", "failed", "interrupted"))) item {
            var show by remember { mutableStateOf(false) }
            Column(Modifier.fillMaxWidth().tap(true) { show = !show }, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("Technical details", Modifier.weight(1f)); Glyph(if (show) Icons.Down else Icons.Forward, p.muted, 16.dp)
                }
                if (show) Txt(error, Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(p.line.copy(alpha = .6f)).padding(10.dp), size = 12f,
                    font = androidx.compose.ui.text.font.FontFamily.Monospace)
            }
        }
    }
}
