package app.coffee

import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

val ROAST_LEVELS = listOf("light", "medium", "dark")

class Why(val reason: String, val quotes: List<String>)

class Label(
    val origins: List<String>, val process: List<String>, val roast: String?, val roastRange: List<String>?,
    val funk: Int?, val funkRange: List<Int>?, val body: Int?, val notes: List<String>,
    val whyFunk: Why?, val whyRoast: Why?, val hasFunk: Boolean,
)

class Bean(
    val id: String, val roaster: String, val title: String, val url: String, val price: Double?, val grams: Double?,
    val per100g: Double?, val available: Boolean, val gone: Boolean, val firstSeen: String, val archived: Boolean, val label: Label?,
) {
    val soldOut get() = !available || gone
}

fun JSONObject.strings(key: String): List<String> =
    optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()

private fun JSONObject.ints(key: String): List<Int>? =
    optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getInt(it) } }

private fun JSONObject.why(key: String): Why? =
    optJSONObject("why")?.optJSONObject(key)?.takeIf { it.optString("reason").isNotBlank() }
        ?.let { Why(it.getString("reason"), it.strings("quotes")) }

private fun JSONObject.intOrNull(key: String): Int? = if (has(key) && !isNull(key)) optInt(key) else null

fun parseBean(o: JSONObject): Bean {
    val l = o.optJSONObject("label")
    val label = l?.let {
        Label(
            it.strings("origins"), it.strings("process"), if (it.isNull("roast")) null else it.optString("roast").ifBlank { null },
            it.optJSONArray("roast_range")?.let { a -> (0 until a.length()).map { i -> a.getString(i) } },
            it.intOrNull("funk"), it.ints("funk_range"), it.intOrNull("body"), it.strings("notes"),
            it.why("funk"), it.why("roast"), it.has("funk"),
        )
    }
    return Bean(
        o.getString("id"), o.optString("roaster"), o.optString("title"), o.optString("url"),
        if (o.isNull("price")) null else o.optDouble("price"), if (o.isNull("grams")) null else o.optDouble("grams"),
        if (o.isNull("per100g")) null else o.optDouble("per100g"),
        o.optInt("available") == 1 || o.optBoolean("available"), o.optInt("gone") == 1 || o.optBoolean("gone"),
        o.optString("first_seen"), o.optBoolean("archived"), label,
    )
}

fun parseBeans(a: JSONArray) = (0 until a.length()).map { parseBean(a.getJSONObject(it)) }

// ---- filters (same rules as the phone web app) ----

val VIBES = listOf(
    Triple("clean-rich", "Clean and rich", "cocoa, nuts, caramel"),
    Triple("funky-rich", "Funky and rich", "anaerobic, co-ferments"),
    Triple("clean-bright", "Clean and bright", "washed, tea-like"),
    Triple("funky-bright", "Funky and bright", "juicy, berries, florals"),
)
val SORTS = listOf("per100g" to "Price per 100g", "funk" to "Clean to Funky", "body" to "Bright to Rich", "new" to "Newest")
val ORIGIN_AREAS = listOf(
    "Central America & Mexico" to listOf("Belize", "Costa Rica", "El Salvador", "Guatemala", "Honduras", "Mexico", "Nicaragua", "Panama"),
    "South America" to listOf("Argentina", "Bolivia", "Brazil", "Colombia", "Ecuador", "Paraguay", "Peru", "Venezuela"),
    "Africa" to listOf("Burundi", "Cameroon", "Congo", "Democratic Republic of the Congo", "Ethiopia", "Kenya", "Malawi", "Rwanda", "Tanzania", "Uganda", "Zambia", "Zimbabwe"),
    "Southeast Asia" to listOf("Cambodia", "Indonesia", "Laos", "Malaysia", "Myanmar", "Philippines", "Thailand", "Timor-Leste", "Vietnam"),
    "South Asia" to listOf("India", "Nepal", "Sri Lanka"),
    "Caribbean & Pacific" to listOf("Cuba", "Dominican Republic", "Haiti", "Jamaica", "Papua New Guinea", "Puerto Rico"),
)

data class Filters(
    val search: String = "", val vibe: String? = null, val max: Int = 60, val inStock: Boolean = true,
    val trustedOnly: Boolean = false, val showArchived: Boolean = false, val roastMin: Int = 0, val roastMax: Int = 2,
    val includeUnknown: Boolean = true, val origins: Set<String> = emptySet(),
    val process: Map<String, String> = emptyMap(),   // value to "yes" or "no"
    val sort: String = "per100g",
) {
    val custom get() = this != Filters()
}

private fun values(bean: Bean, field: String): List<String> {
    val list = if (field == "origins") bean.label?.origins else bean.label?.process
    return if (list.isNullOrEmpty()) listOf("unknown") else list
}

private fun vibeFor(label: Label?): String? {
    val funk = label?.funk
    val body = label?.body
    if (funk == null || body == null || funk !in 1..5 || body !in 1..5) return null
    return "${if (funk >= 3) "funky" else "clean"}-${if (body >= 3) "rich" else "bright"}"
}

private fun fitsVibe(label: Label?, f: Filters): Boolean {
    if (label != null && label.hasFunk && label.funk == null && label.body != null && label.body in 1..5) {
        return f.includeUnknown && f.vibe!!.endsWith(if (label.body >= 3) "-rich" else "-bright")
    }
    return vibeFor(label) == f.vibe
}

/** skip is "origins" or "process" when counting how many beans one field would match. */
fun matches(bean: Bean, f: Filters, roasters: Set<String>, stale: Set<String>, skip: String? = null): Boolean {
    if (bean.roaster !in roasters) return false
    if (bean.archived != f.showArchived) return false
    if (f.inStock && bean.soldOut) return false
    if (f.trustedOnly && bean.roaster in stale) return false
    if (bean.per100g != null && bean.per100g > 0 && f.max < 60 && bean.per100g > f.max) return false
    if (f.vibe != null && !fitsVibe(bean.label, f)) return false
    if (f.roastMin > 0 || f.roastMax < 2) {
        if (bean.label?.roast == null) { if (!f.includeUnknown) return false }
        else {
            val roast = ROAST_LEVELS.indexOf(bean.label.roast.lowercase())
            if (roast < f.roastMin || roast > f.roastMax) return false
        }
    }
    val search = f.search.trim().lowercase()
    if (search.isNotEmpty()) {
        val text = (listOf(bean.title, bean.roaster) + values(bean, "origins") + values(bean, "process") + (bean.label?.notes ?: emptyList()))
            .joinToString(" ").lowercase()
        if (search !in text) return false
    }
    if (skip != "origins" && f.origins.isNotEmpty() && values(bean, "origins").none { it in f.origins }) return false
    if (skip != "process") {
        val have = values(bean, "process")
        for ((value, mode) in f.process) {
            if (mode == "yes" && value !in have) return false
            if (mode == "no" && value in have) return false
        }
    }
    return true
}

fun sortBeans(beans: List<Bean>, sort: String): List<Bean> = when (sort) {
    "new" -> beans.sortedByDescending { it.firstSeen }
    "per100g" -> beans.sortedBy { it.per100g ?: 999.0 }
    "funk" -> beans.sortedBy { it.label?.funk ?: 99 }
    else -> beans.sortedBy { it.label?.body ?: 99 }
}

// ---- roaster freshness (same rules as the activity model) ----

const val FRESH_MS = 7 * 86400000L

class Source(
    val roaster: String, val lastOk: Instant?, val status: String?, val reason: String?, val nextTry: Instant?, val history: List<String>,
) {
    fun ageMs(now: Instant = Instant.now()): Long? = lastOk?.let { maxOf(0, now.toEpochMilli() - it.toEpochMilli()) }
    val upToDate get() = ageMs().let { it != null && it <= FRESH_MS }
    val locked get() = !status.isNullOrBlank() && status != "ok"
    val state: String get() {
        val now = Instant.now()
        return if (locked) (if (nextTry != null && nextTry.isAfter(now)) "paused" else "suggested") else if (upToDate) "ok" else "old"
    }
}

fun instantOrNull(text: String?): Instant? = runCatching { Instant.parse(text) }.getOrNull()
    ?: runCatching { java.time.OffsetDateTime.parse(text).toInstant() }.getOrNull()

fun parseSources(a: JSONArray?): List<Source> = a?.let { list ->
    (0 until list.length()).map {
        val o = list.getJSONObject(it)
        Source(o.optString("roaster"), instantOrNull(o.optString("last_ok")), o.optString("status").ifBlank { null },
            o.optString("reason").ifBlank { null }, instantOrNull(o.optString("next_try")), o.strings("history"))
    }
} ?: emptyList()

fun ageText(ms: Long?): String {
    if (ms == null) return "never"
    val minutes = ms / 60000
    if (minutes < 60) return "${maxOf(minutes, 1)} min"
    val hours = minutes / 60
    return if (hours < 48) "$hours h" else "${hours / 24} days"
}

class Health(val tone: String, val title: String, val detail: String)

fun healthSummary(sources: List<Source>): Health {
    val stale = sources.filter { !it.upToDate }
    val paused = sources.filter { it.locked }
    if (stale.isEmpty() && paused.isEmpty()) return Health("ok", "All roasters up to date", "")
    val oldest = stale.maxOfOrNull { it.ageMs() ?: 14 * 86400000L } ?: 0L
    return Health(
        if (oldest >= 14 * 86400000L) "down" else "warn",
        if (stale.isNotEmpty()) "${stale.size} of ${sources.size} roasters out of date" else "${paused.size} of ${sources.size} roasters paused",
        if (stale.isNotEmpty()) "Oldest data is ${ageText(oldest)} old" else "",
    )
}

val WISH_LEVELS = listOf("Surely in stock", "+ Sold out", "Everything")

fun wishShows(bean: Bean?, level: Int, stale: Set<String>): Boolean {
    if (bean == null || level >= 2) return true
    if (bean.roaster in stale) return false
    return level >= 1 || !bean.soldOut
}

// ---- activity runs ----

class Event(val beanId: String, val roaster: String, val title: String, val url: String, val kind: String)
class QueueEntry(val roaster: String, val status: String, val resolved: Boolean)

class Run(val raw: JSONObject) {
    val id = raw.optInt("id")
    val startedAt: String = raw.optString("started_at").ifBlank { raw.optString("finished_at") }
    val status = raw.optString("status")
    val legacy = raw.optBoolean("legacy")
    val source: String = raw.optString("source")
    val labeledCount = raw.optInt("labeled_count")
    val events = raw.optJSONArray("events")?.let { a ->
        (0 until a.length()).map { val e = a.getJSONObject(it); Event(e.optString("bean_id"), e.optString("roaster"), e.optString("title"), e.optString("url"), e.optString("event")) }
    } ?: emptyList()
    val queue = raw.optJSONArray("queue")?.let { a ->
        (0 until a.length()).map { val e = a.getJSONObject(it); QueueEntry(e.optString("roaster"), e.optString("status"), e.optBoolean("resolved")) }
    } ?: emptyList()
    fun changes(roasters: Set<String>) = events.filter { it.kind != "archived_checked" && it.roaster in roasters }
}

val EVENT_LABELS = listOf("new" to "New", "sold_out" to "Sold out", "gone" to "Gone", "restocked" to "Restocked")

fun runSource(run: Run) = if (run.legacy) "Earlier scan" else when (run.source) { "manual" -> "Manual"; "recovery" -> "Retry"; else -> "Daily" }

fun changeSummary(run: Run, roasters: Set<String>): String {
    val changes = run.changes(roasters)
    val parts = EVENT_LABELS.mapNotNull { (kind, label) -> changes.count { it.kind == kind }.takeIf { it > 0 }?.let { "$it ${label.lowercase()}" } }
    return if (parts.isEmpty()) "No changes" else parts.joinToString(", ")
}

fun activityDay(value: String): String {
    val t = instantOrNull(value) ?: return "Time unavailable"
    val zone = ZoneId.systemDefault()
    val days = ChronoUnit.DAYS.between(t.atZone(zone).toLocalDate(), Instant.now().atZone(zone).toLocalDate())
    val clock = DateTimeFormatter.ofPattern("h:mm a").format(t.atZone(zone))
    val day = when (days) { 0L -> "Today"; 1L -> "Yesterday"; else -> DateTimeFormatter.ofPattern("MMM d").format(t.atZone(zone)) }
    return "$day, $clock"
}

/** "Updated 3 of 4 roasters" and one line per roaster, or null for a run with no queue. */
fun runPlan(run: Run): Pair<String, List<Triple<String, String, String>>>? {
    if (run.queue.isEmpty()) return null
    val rows = run.queue.map {
        when {
            it.status == "ok" -> Triple(it.roaster, "ok", "Updated")
            it.status == "failed" -> Triple(it.roaster, "failed", "Could not be read")
            it.resolved -> Triple(it.roaster, "ok", "Updated later")
            else -> Triple(it.roaster, "waiting", "Not updated")
        }
    }
    val got = run.queue.count { it.status == "ok" }
    return (if (got == run.queue.size) "All ${run.queue.size} roasters updated" else "Updated $got of ${run.queue.size} roasters") to rows
}

fun rowMark(run: Run): String? {
    if (run.status == "running") return "Refreshing"
    if (run.legacy) return null
    val plan = runPlan(run)
    if (plan != null && plan.second.any { it.second != "ok" }) return "Incomplete"
    if (plan == null && run.status in listOf("partial", "failed", "interrupted")) return "Incomplete"
    return null
}

fun stages(raw: JSONObject): List<String> {
    val total = raw.optInt("roasters_total")
    val done = raw.optInt("roasters_done")
    val scraping = when (raw.optString("scrape_status")) {
        "running" -> "Scraping $done of ${if (total > 0) total else "?"} roasters" + raw.optString("current_roaster").let { if (it.isBlank() || it == "null") "" else ", $it" }
        "success" -> "Scraping successful, $done roasters"
        "partial" -> "Scraping partially completed, ${raw.optInt("roasters_failed")} of $total roasters failed"
        "failed" -> "Scraping failed"
        else -> "Scraping waiting"
    }
    val provider = when (raw.optString("provider")) { "claude" -> "Claude"; "codex" -> "Codex"; else -> "the model" }
    val selected = raw.optInt("selected_count")
    val labeled = raw.optInt("labeled_count")
    fun listings(n: Int) = "$n listing${if (n == 1) "" else "s"}"
    val processing = when (raw.optString("label_status")) {
        "running" -> if (selected > 0) "Processing $labeled of ${listings(selected)} with $provider" + (if (raw.optInt("batch_index") > 0) ", batch ${raw.optInt("batch_index")} of ${raw.optInt("batch_total")}" else "") else "Preparing listings for processing"
        "success" -> "Processing successful, ${listings(labeled)} labeled by $provider"
        "skipped" -> if (raw.optString("scrape_status") == "failed") "Processing skipped because scraping failed" else "Processing skipped, no listings needed labels"
        "partial" -> "Processing partially completed, $labeled of ${listings(selected)} labeled by $provider"
        "failed" -> "Processing failed, ${listings(labeled)} labeled by $provider"
        else -> "Processing waiting"
    }
    return listOf(scraping, processing)
}

// ---- backlog ----

class Task(
    val id: String, val text: String, val created: String, val doneAt: String?, val lane: String?, val author: String?,
    val progress: String?, val raw: JSONObject,
) {
    val title get() = text.trim().lines().first().trim()
    val body get() = text.trim().lines().drop(1).joinToString("\n").trim()
    val folder get() = if (doneAt != null) "done" else lane ?: "inbox"
}

fun parseTask(o: JSONObject): Task {
    val p = o.optJSONObject("progress")
    return Task(o.getString("id"), o.optString("text"), o.optString("created"), if (o.isNull("done_at")) null else o.optString("done_at"),
        o.optString("lane").ifBlank { null }, o.optString("author_name").ifBlank { null },
        p?.let { "${it.optInt("done")}/${it.optInt("total")} steps" }, o)
}

fun parseTasks(doc: JSONObject): List<Task> = doc.optJSONArray("tasks")?.let { a ->
    (0 until a.length()).map { parseTask(a.getJSONObject(it)) }
} ?: emptyList()
