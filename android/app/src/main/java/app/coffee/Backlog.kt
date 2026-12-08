package app.coffee

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

private val FOLDERS = listOf("now" to "Now", "inbox" to "Inbox", "later" to "Later", "done" to "Done")
private val TAG = Regex("#[A-Za-z0-9_-]+")

private fun age(value: String?): String {
    val t = instantOrNull(value) ?: return ""
    val minutes = ChronoUnit.MINUTES.between(t, Instant.now())
    return when {
        minutes < 1 -> "now"; minutes < 60 -> "${minutes}m"; minutes < 1440 -> "${minutes / 60}h"; minutes < 20160 -> "${minutes / 1440}d"
        else -> DateTimeFormatter.ofPattern("MMM d").format(t.atZone(ZoneId.systemDefault()))
    }
}

private fun weekOf(value: String?): LocalDate {
    val t = instantOrNull(value)?.atZone(ZoneId.systemDefault())?.toLocalDate() ?: LocalDate.now()
    return t.with(TemporalAdjusters.previousOrSame(java.time.DayOfWeek.MONDAY))
}

private fun weekLabel(start: LocalDate): String {
    val now = weekOf(Instant.now().toString())
    return when (start) {
        now -> "This week"; now.minusWeeks(1) -> "Last week"
        else -> "Week of " + DateTimeFormatter.ofPattern("MMM d").format(start)
    }
}

@Composable
fun BacklogScreen(vm: AppState) {
    val p = LocalPalette.current
    var folder by remember { mutableStateOf("now") }
    var openId by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    var folded by remember { mutableStateOf(setOf<LocalDate>()) }
    var opened by remember { mutableStateOf(setOf<LocalDate>()) }
    val open = vm.tasks.firstOrNull { it.id == openId }
    BackHandler(adding) { adding = false }
    if (adding) { NewTask(vm) { adding = false }; return }
    if (open != null) { TaskEditor(vm, open) { openId = null }; return }

    if (vm.backlogError != null && vm.tasks.isEmpty()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { Heading("Backlog unavailable", size = 20f); Muted(vm.backlogError ?: "") }
        return
    }
    val q = query.trim().lowercase()
    val inFolder = vm.tasks.filter { it.folder == folder }
    val tags = inFolder.flatMap { t -> TAG.findAll(t.text).map { it.value }.distinct().toList() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key }
    val rows = inFolder.filter { (q.isEmpty() || it.text.lowercase().contains(q)) && (tag == null || tag!! in it.text) }
        .let { list -> if (folder == "done") list.sortedByDescending { it.doneAt } else list.sortedByDescending { it.created } }
    val weeks = if (folder == "done") rows.groupBy { weekOf(it.doneAt) }.toSortedMap(compareByDescending { it }) else emptyMap()
    val firstWeeks = weeks.keys.take(2).toSet()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Field(query, { query = it }, placeholder = "Search", size = 14.5f) }
            IconBtn(Icons.Plus, "New task", { adding = true }, boxed = true, tint = p.action, size = 44.dp)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            for ((key, label) in FOLDERS) {
                val on = folder == key
                Column(Modifier.weight(1f).tap(true) { folder = key; tag = null }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(Modifier.height(42.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Txt(label, size = 14.5f, weight = if (on) 750 else 600)
                        Txt("${vm.tasks.count { it.folder == key }}", size = 12f, weight = 700, color = if (on) p.text else p.muted)
                    }
                    Box(Modifier.fillMaxWidth().height(2.dp).background(if (on) p.action else Color.Transparent))
                }
            }
        }
        Hairline()
        if (tags.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (t in tags.take(24)) Chip(t, if (tag == t) "on" else "", { tag = if (tag == t) null else t })
        }
        LazyColumn(contentPadding = PaddingValues(12.dp, 6.dp, 12.dp, 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (folder == "done") {
                for ((week, list) in weeks) {
                    val isOpen = if (week in firstWeeks) week !in folded else week in opened
                    item(key = "w$week") {
                        Row(Modifier.fillMaxWidth().tap(true) {
                            if (week in firstWeeks) folded = if (isOpen) folded + week else folded - week else opened = if (isOpen) opened - week else opened + week
                        }.padding(horizontal = 6.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Eyebrow(weekLabel(week), Modifier.weight(1f)); Muted("${list.size}", size = 12f); Spacer(Modifier.width(8.dp))
                            Glyph(if (isOpen) Icons.Down else Icons.Forward, p.muted, 16.dp)
                        }
                    }
                    if (isOpen) items(list, key = { it.id }) { TaskRow(it) { openId = it.id } }
                }
            } else items(rows, key = { it.id }) { TaskRow(it) { openId = it.id } }
            if (rows.isEmpty()) item { Column(Modifier.padding(28.dp)) { Muted("Nothing here.") } }
        }
    }
}

@Composable
private fun TaskRow(task: Task, onOpen: () -> Unit) {
    val p = LocalPalette.current
    val preview = task.body.lines().firstOrNull { it.isNotBlank() }?.trim()?.removePrefix("- ")?.removePrefix("[ ] ")?.removePrefix("[x] ")
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(p.text.copy(alpha = .04f)).tap(true, onOpen).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            TxtA(tagged(task.title, p.tag), Modifier.weight(1f), size = 15f, weight = 650, maxLines = 3, lineHeight = 20f)
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.End) {
                Txt(age(task.doneAt ?: task.created), size = 12f, weight = 650, color = p.muted)
                task.author?.let { Txt(it, size = 11.5f, color = p.muted, maxLines = 1) }
            }
        }
        if (!preview.isNullOrBlank()) Muted(preview, size = 13f, maxLines = 1)
        task.raw.optJSONObject("progress")?.let { pr ->
            val total = pr.optInt("total"); val done = pr.optInt("done")
            if (total > 0) Box(Modifier.padding(top = 6.dp).fillMaxWidth().height(4.dp).clip(CircleShape).background(p.text.copy(alpha = .09f))) {
                Box(Modifier.fillMaxWidth(done.toFloat() / total).height(4.dp).background(p.yes))
            }
        }
    }
}

@Composable
private fun NewTask(vm: AppState, onDone: () -> Unit) {
    var text by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(16.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.tap(true, onDone), verticalAlignment = Alignment.CenterVertically) { Glyph(Icons.Back, LocalPalette.current.muted, 18.dp); Txt("Backlog", size = 13.5f, color = LocalPalette.current.muted, weight = 600) }
        Heading("New task", size = 24f)
        Field(text, { text = it }, Modifier.weight(1f, fill = false), placeholder = "First line is the title. Add #tags anywhere.", singleLine = false, minLines = 6, transform = TagTransform())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Btn("Add to Inbox", { vm.addTask(text.trim()); onDone() }, primary = true, enabled = text.isNotBlank())
            Btn("Cancel", onDone)
        }
    }
}

/** Shows #tags as pills while typing. */
@Composable
private fun TagTransform(): VisualTransformation {
    val color = LocalPalette.current.tag
    return VisualTransformation { text -> TransformedText(tagged(text.text, color), OffsetMapping.Identity) }
}

@Composable
private fun TaskEditor(vm: AppState, task: Task, onClose: () -> Unit) {
    val p = LocalPalette.current
    val linked = task.raw.has("request_id") && !task.raw.isNull("request_id")
    var title by remember(task.id) { mutableStateOf(task.title) }
    var body by remember(task.id) { mutableStateOf(task.body) }
    var editing by remember(task.id) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val nowCount = vm.tasks.count { it.folder == "now" }
    fun textNow() = title.trim() + if (body.isNotBlank()) "\n" + body.trim() else ""
    fun changedNow() = !linked && title.isNotBlank() && textNow() != task.text.trim()

    fun leave() { if (changedNow()) vm.editTask(task.id, JSONObject().put("text", textNow())); onClose() }
    fun update(fields: JSONObject) {
        if (changedNow()) fields.put("text", textNow())
        vm.editTask(task.id, fields)
    }
    BackHandler(true) { leave() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().imePadding()) {
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBtn(Icons.Back, "Back", { leave() })
                Spacer(Modifier.weight(1f))
                DropMenu(
                    FOLDERS.filter { it.first != "done" }, task.folder.takeIf { it != "done" } ?: "inbox",
                    { lane ->
                        if (lane == "now" && task.folder != "now" && nowCount >= 3) vm.message = "Now holds at most three tasks."
                        else update(JSONObject().put("lane", if (lane == "inbox") JSONObject.NULL else lane))
                    },
                )
                Spacer(Modifier.width(6.dp))
                IconBtn(Icons.Check, if (task.doneAt != null) "Mark as not done" else "Mark as done", {
                    update(JSONObject().put("done_at", if (task.doneAt != null) JSONObject.NULL else Instant.now().toString()))
                }, tint = p.yes, boxed = task.doneAt == null)
                IconBtn(Icons.Trash, "Delete task", { confirmDelete = true }, tint = p.no)
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Muted(listOfNotNull(
                    DateTimeFormatter.ofPattern("MMM d, yyyy").format((instantOrNull(task.created) ?: Instant.now()).atZone(ZoneId.systemDefault())), task.author,
                    if (task.doneAt != null) "Done" else null,
                ).joinToString(", "), size = 12f)
                if (linked) { Muted("Member request: the text is read only.", size = 12.5f); Heading(task.title, size = 22f) }
                else Field(title, { title = it.replace("\n", " ") }, plain = true, size = 22f, weight = 650, font = HeadFont, singleLine = false, transform = TagTransform(), placeholder = "Title")
                // The two parts the Mac shows: Tasks (the steps of the task's plan) and Notes.
                val steps = planSteps(task.raw.optString("plan"))
                if (steps.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val ticked = steps.count { it.done }
                    Row(verticalAlignment = Alignment.CenterVertically) { Eyebrow("Tasks", Modifier.weight(1f)); Txt("$ticked of ${steps.size}", size = 12.5f, weight = 700) }
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(p.text.copy(alpha = .09f))) { Box(Modifier.fillMaxWidth(ticked.toFloat() / steps.size).height(6.dp).background(p.yes)) }
                    steps.forEachIndexed { i, step ->
                        Row(
                            Modifier.fillMaxWidth().then(if (linked) Modifier else Modifier.tap(true) {
                                val next = steps.mapIndexed { j, s -> if (j == i) Step(!s.done, s.text) else s }
                                vm.editTask(task.id, JSONObject().put("plan", writeSteps(task.raw.optString("plan"), next)))
                            }).padding(vertical = 4.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Check(step.done, 20.dp); Spacer(Modifier.width(10.dp))
                            Txt(step.text, Modifier.weight(1f), size = 15f, color = if (step.done) p.muted else p.text, strike = step.done, lineHeight = 22f)
                        }
                    }
                }
                if (steps.isNotEmpty() || !linked) Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow("Notes", Modifier.weight(1f))
                    if (!linked) Btn(if (editing) "Done editing" else "Edit", { editing = !editing }, Modifier.height(34.dp))
                }
                if (editing && !linked) Field(body, { body = it }, plain = true, size = 15.5f, singleLine = false, minLines = 6, placeholder = "Notes", transform = TagTransform())
                else if (body.isNotBlank()) Markdown(body, onToggle = if (linked) null else { line -> body = toggleLine(body, line) })
                else Muted("No notes.", size = 13.5f)
                Spacer(Modifier.height(40.dp))
            }
        }
        Confirm(confirmDelete, "Delete this task?", "Delete", { vm.deleteTask(task.id); confirmDelete = false; onClose() }, { confirmDelete = false })
    }
}

class Step(val done: Boolean, val text: String)

private val ITEM = Regex("^(\\s*)([-*]|\\d+[.)])\\s+(?:\\[([ xX])]\\s*)?(.*)$")
private val STEPS_HEADING = Regex("^#{1,6}\\s+steps\\b", RegexOption.IGNORE_CASE)
private val ANY_HEADING = Regex("^#{1,6}\\s")

/** Where the steps are in the plan's lines: under its "Steps" heading (the whole text if it has none). */
private fun stepRange(lines: List<String>): Pair<Int, Int> {
    val start = lines.indexOfFirst { STEPS_HEADING.containsMatchIn(it) }
    if (start < 0) return 0 to lines.size
    val end = lines.drop(start + 1).indexOfFirst { ANY_HEADING.containsMatchIn(it) }
    return start + 1 to if (end < 0) lines.size else start + 1 + end
}

/** The steps of a plan. A step is done when it is written "- [x]"; "-", "*" and "- [ ]" are open steps. */
fun planSteps(plan: String): List<Step> {
    val lines = plan.split("\n")
    val (from, to) = stepRange(lines)
    return lines.subList(from, to).mapNotNull { ITEM.find(it) }.filter { it.groupValues[4].isNotBlank() }
        .map { Step(it.groupValues[3].isNotEmpty() && it.groupValues[3] != " ", it.groupValues[4].trim()) }
}

/** The plan text with its Steps section replaced by these steps; the rest of the plan stays. */
fun writeSteps(plan: String, steps: List<Step>): String {
    val lines = plan.split("\n")
    val block = steps.map { "- [${if (it.done) "x" else " "}] ${it.text}" }
    if (lines.any { STEPS_HEADING.containsMatchIn(it) }) {
        val (from, to) = stepRange(lines)
        val after = lines.drop(to)
        return (lines.take(from) + block + (if (after.isNotEmpty()) listOf("") else emptyList()) + after).joinToString("\n").trimEnd() + "\n"
    }
    val rest = lines.filter { !ITEM.containsMatchIn(it) }.joinToString("\n").trim()
    if (block.isEmpty()) return if (rest.isNotEmpty()) "$rest\n" else ""
    return (if (rest.isNotEmpty()) "$rest\n\n" else "") + "## Steps\n" + block.joinToString("\n") + "\n"
}

private fun toggleLine(text: String, index: Int): String {
    val lines = text.lines().toMutableList()
    if (index !in lines.indices) return text
    val line = lines[index]
    lines[index] = when {
        line.contains("[ ]") -> line.replaceFirst("[ ]", "[x]")
        line.contains("[x]") || line.contains("[X]") -> line.replaceFirst(Regex("\\[[xX]\\]"), "[ ]")
        else -> line
    }
    return lines.joinToString("\n")
}

private fun inline(text: String, code: Color, tag: Color): AnnotatedString = buildAnnotatedString {
    text.split("`").forEachIndexed { i, part ->
        if (i % 2 == 1) withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = code, fontSize = 13.5.sp)) { append(part) }
        else append(tagged(part, tag))
    }
}

/** The details, formatted: headings, bullets, numbered lines and checkboxes (tap one to tick it). */
@Composable
fun Markdown(text: String, onToggle: ((Int) -> Unit)?) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        text.lines().forEachIndexed { index, raw ->
            val indent = raw.length - raw.trimStart().length
            val line = raw.trim()
            val pad = (indent / 2 * 14).dp
            val check = Regex("^[-*] \\[([ xX])] (.*)").find(line)
            val bullet = Regex("^[-*] (.*)").find(line)
            val number = Regex("^(\\d+)\\. (.*)").find(line)
            when {
                line.isEmpty() -> Spacer(Modifier.height(6.dp))
                line.startsWith("### ") -> Txt(line.drop(4), Modifier.padding(top = 6.dp), size = 16f, weight = 650, font = HeadFont)
                line.startsWith("## ") -> Txt(line.drop(3), Modifier.padding(top = 8.dp), size = 18f, weight = 650, font = HeadFont)
                line.startsWith("# ") -> Txt(line.drop(2), Modifier.padding(top = 8.dp), size = 21f, weight = 650, font = HeadFont)
                check != null -> {
                    val done = check.groupValues[1] != " "
                    Row(Modifier.fillMaxWidth().padding(start = pad).then(if (onToggle != null) Modifier.tap(true) { onToggle(index) } else Modifier), verticalAlignment = Alignment.Top) {
                        Box(Modifier.padding(top = 2.dp)) { Box(
                            Modifier.size(18.dp).clip(RoundedCornerShape(5.dp)).background(if (done) p.yes else Color.Transparent).border(1.5.dp, if (done) p.yes else p.line, RoundedCornerShape(5.dp)),
                            contentAlignment = Alignment.Center,
                        ) { if (done) Glyph(Icons.Check, p.panel, 13.dp) } }
                        Spacer(Modifier.width(10.dp))
                        TxtA(inline(check.groupValues[2], p.line, p.tag), Modifier.weight(1f), size = 15f, color = if (done) p.muted else p.text, lineHeight = 22f)
                    }
                }
                bullet != null -> Row(Modifier.fillMaxWidth().padding(start = pad), verticalAlignment = Alignment.Top) {
                    Box(Modifier.padding(top = 9.dp, start = 5.dp).size(6.dp).background(p.text, CircleShape)); Spacer(Modifier.width(12.dp))
                    TxtA(inline(bullet.groupValues[1], p.line, p.tag), Modifier.weight(1f), size = 15f, lineHeight = 22f)
                }
                number != null -> Row(Modifier.fillMaxWidth().padding(start = pad), verticalAlignment = Alignment.Top) {
                    Txt("${number.groupValues[1]}.", Modifier.width(26.dp), size = 15f, weight = 650, color = p.muted, lineHeight = 22f)
                    TxtA(inline(number.groupValues[2], p.line, p.tag), Modifier.weight(1f), size = 15f, lineHeight = 22f)
                }
                else -> TxtA(inline(line, p.line, p.tag), Modifier.padding(start = pad), size = 15f, lineHeight = 22f)
            }
        }
    }
}
