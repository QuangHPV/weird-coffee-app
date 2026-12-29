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
    val notes: List<String>, val major: String?, val minor: String?,
    val whyFlavour: Why?, val whyRoast: Why?, val use: String?,
    val producer: String?,
)

class Bean(
    val id: String, val roaster: String, val title: String, val url: String, val price: Double?, val grams: Double?,
    val per100g: Double?, val available: Boolean, val gone: Boolean, val firstSeen: String, val label: Label?,
    val lastSeen: String, val farm: String?,
) {
    val soldOut get() = !available || gone
    var isNew = false   // first seen in the latest scan
    /** Has a pin on the Farms map: one origin the map knows, and a named farm or producer (farm-map.js, collect). */
    val onMap: Boolean get() {
        val l = label ?: return false
        if (l.origins.size != 1 || l.origins[0].lowercase() !in MAP_COUNTRIES) return false
        val name = farm ?: l.producer?.takeIf { ";" !in it }
        return name != null && !Regex("smallholder|farmers|producers", RegexOption.IGNORE_CASE).containsMatchIn(name)
    }
}

private val MAP_COUNTRIES = setOf("bolivia", "brazil", "colombia", "congo", "costa rica", "ecuador", "el salvador", "ethiopia", "guatemala",
    "honduras", "india", "indonesia", "jamaica", "kenya", "malaysia", "mexico", "myanmar", "nicaragua", "panama", "papua new guinea", "peru",
    "rwanda", "taiwan", "thailand", "uganda")

/** What the bag size people buy costs; the data keeps per 100 g. */
fun per200(per100g: Double) = per100g * 2

fun JSONObject.strings(key: String): List<String> =
    optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()

private fun JSONObject.why(key: String): Why? =
    optJSONObject("why")?.optJSONObject(key)?.takeIf { it.optString("reason").isNotBlank() }
        ?.let { Why(it.getString("reason"), it.strings("quotes")) }

fun parseBean(o: JSONObject): Bean {
    val l = o.optJSONObject("label")
    val label = l?.let {
        Label(
            it.strings("origins"), it.strings("process"), if (it.isNull("roast")) null else it.optString("roast").ifBlank { null },
            it.optJSONArray("roast_range")?.let { a -> (0 until a.length()).map { i -> a.getString(i) } },
            it.strings("notes"),
            it.optJSONObject("flavour")?.let { f -> if (f.isNull("major")) null else f.optString("major").takeIf { k -> k in FLAVOUR_KEYS } },
            it.optJSONObject("flavour")?.let { f -> if (f.isNull("minor")) null else f.optString("minor").takeIf { k -> k in FLAVOUR_KEYS } },
            it.why("flavour"), it.why("roast"), it.text("use"),
            it.text("producer"),
        )
    }
    return Bean(
        o.getString("id"), o.optString("roaster"), o.optString("title"), o.optString("url"),
        if (o.isNull("price")) null else o.optDouble("price"), if (o.isNull("grams")) null else o.optDouble("grams"),
        if (o.isNull("per100g")) null else o.optDouble("per100g"),
        o.optInt("available") == 1 || o.optBoolean("available"), o.optInt("gone") == 1 || o.optBoolean("gone"),
        o.optString("first_seen"), label,
        o.optString("last_seen"), o.optJSONObject("farm")?.text("farm"),
    )
}

private fun JSONObject.text(key: String): String? = if (isNull(key)) null else optString(key).ifBlank { null }

fun parseBeans(a: JSONArray): List<Bean> {
    val beans = (0 until a.length()).map { parseBean(a.getJSONObject(it)) }
    val latest = beans.maxOfOrNull { it.lastSeen } ?: ""
    beans.forEach { it.isNew = !it.soldOut && it.firstSeen == latest }
    return beans
}

// ---- votes and picks of one profile (engine/taste on the Mac works them out) ----

class Profile(val id: Int, val name: String)
/** One recommended bean: the traits you like, the ones you do not, and whether it is a guess outside your usual taste. */
class Pick(val id: String, val good: List<String>, val bad: List<String>, val wild: Boolean)
class Tally(val name: String, val sum: Int)

class Taste(o: JSONObject) {
    val profile = o.getInt("profile")
    val profiles = o.getJSONArray("profiles").objects { Profile(it.getInt("id"), it.getString("name")) }
    val votes: Map<String, Int> = o.getJSONObject("votes").let { v -> v.keys().asSequence().associateWith { v.getInt(it) } }
    val tried = o.strings("tried").toSet()
    val picks = o.getJSONArray("picks").objects { Pick(it.getString("id"), it.strings("for"), it.strings("against"), it.optBoolean("wild")) }
    val tallies: List<Pair<String, List<Tally>>> = o.getJSONObject("tallies").let { t ->
        listOf("roasters", "farms", "regions", "varieties").map { key ->
            key.replaceFirstChar { it.uppercase() } to t.getJSONArray(key).objects { Tally(it.getString("name"), it.getInt("up") - it.getInt("down")) }
        }.filter { it.second.isNotEmpty() }
    }
}

private fun <T> JSONArray.objects(make: (JSONObject) -> T) = (0 until length()).map { make(getJSONObject(it)) }

fun signed(n: Int) = if (n > 0) "+$n" else if (n < 0) "\u2212${-n}" else "0"

// ---- filters (same rules as the phone web app) ----

/** Flavour wheel families (SCA / WCR), fruity split into its four groups, in wheel order. Same as the Mac page and label.py. */
class Flavour(val key: String, val name: String, val color: androidx.compose.ui.graphics.Color, val icon: androidx.compose.ui.graphics.vector.ImageVector)

val FLAVOURS by lazy {
    fun c(hex: Long) = androidx.compose.ui.graphics.Color(0xFF000000 or hex)
    listOf(
        Flavour("berry", "Berry", c(0xC8324F), Icons.Berry),
        Flavour("dried_fruit", "Dried fruit", c(0x9A3D6C), Icons.DriedFruit),
        Flavour("other_fruit", "Other fruit", c(0xE2703A), Icons.OtherFruit),
        Flavour("citrus", "Citrus", c(0x8FA31E), Icons.Citrus),
        Flavour("fermented", "Fermented", c(0x7B4FA8), Icons.Fermented),
        Flavour("roasted", "Roasted", c(0x7D6A5C), Icons.Roasted),
        Flavour("spice", "Spice", c(0xB5562A), Icons.Spice),
        Flavour("nutty_cocoa", "Nutty/Cocoa", c(0x7A4A2A), Icons.NuttyCocoa),
        Flavour("sweet", "Sweet", c(0xD4982A), Icons.Sweet),
        Flavour("floral", "Floral", c(0xC96AA8), Icons.Floral),
    )
}
val FLAVOUR_KEYS = listOf("berry", "dried_fruit", "other_fruit", "citrus", "fermented", "roasted", "spice", "nutty_cocoa", "sweet", "floral")
val FRUITS = listOf("berry", "dried_fruit", "other_fruit", "citrus")
fun flavourOf(key: String?) = FLAVOURS.firstOrNull { it.key == key }

/** One slice of the wheel: Fruity covers the four fruit groups, which sit in the outer ring. */
class WheelSlice(val keys: List<String>, val name: String, val color: androidx.compose.ui.graphics.Color, val icon: androidx.compose.ui.graphics.vector.ImageVector)

/** The inner ring, in SCA wheel order, Fruity at the top. */
val WHEEL_INNER by lazy {
    listOf(WheelSlice(FRUITS, "Fruity", androidx.compose.ui.graphics.Color(0xFFD0465C), Icons.Fruity)) +
        listOf("fermented", "roasted", "spice", "nutty_cocoa", "sweet", "floral").map { k -> flavourOf(k)!!.let { WheelSlice(listOf(k), it.name, it.color, it.icon) } }
}
val WHEEL_OUTER by lazy { FRUITS.map { k -> flavourOf(k)!!.let { WheelSlice(listOf(k), it.name, it.color, it.icon) } } }

/** Beans a slice would show: main flavour in keys, or the second one with "Include possible fits". */
fun hasFlavour(bean: Bean, keys: List<String>, includeMinor: Boolean): Boolean =
    bean.label?.major in keys || (includeMinor && bean.label?.minor in keys)

val SORTS = listOf("per100g" to "Price per 200g", "flavour" to "Flavour", "new" to "Newest")
val ORIGIN_AREAS = listOf(
    "Central America & Mexico" to listOf("Belize", "Costa Rica", "El Salvador", "Guatemala", "Honduras", "Mexico", "Nicaragua", "Panama"),
    "South America" to listOf("Argentina", "Bolivia", "Brazil", "Colombia", "Ecuador", "Paraguay", "Peru", "Venezuela"),
    "Africa" to listOf("Burundi", "Cameroon", "Congo", "Democratic Republic of the Congo", "Ethiopia", "Kenya", "Malawi", "Rwanda", "Tanzania", "Uganda", "Zambia", "Zimbabwe"),
    "Southeast Asia" to listOf("Cambodia", "Indonesia", "Laos", "Malaysia", "Myanmar", "Philippines", "Thailand", "Timor-Leste", "Vietnam"),
    "South Asia" to listOf("India", "Nepal", "Sri Lanka"),
    "Caribbean & Pacific" to listOf("Cuba", "Dominican Republic", "Haiti", "Jamaica", "Papua New Guinea", "Puerto Rico"),
)

data class Filters(
    val search: String = "", val flavours: Set<String> = emptySet(), val max: Int = 120,   // max is per 200 g, 120 is any
    val inStock: Boolean = true,
    val allTime: Boolean = false,                    // every listing ever seen, from every roaster
    val trustedOnly: Boolean = false, val roastMin: Int = 0, val roastMax: Int = 2,
    val includeUnknown: Boolean = false, val includeMinor: Boolean = true, val origins: Set<String> = emptySet(),
    val expr: List<String> = emptyList(),            // the process expression, see Expr.kt
    val brews: Set<String> = emptySet(),
    val sort: String = "per100g",
) {
    val custom get() = copy(search = "", allTime = false) != Filters()
}

private fun values(bean: Bean, field: String): List<String> {
    val list = if (field == "origins") bean.label?.origins else bean.label?.process
    return if (list.isNullOrEmpty()) listOf("unknown") else list
}

/** The main flavour must be selected. With "Include possible fits" on, the second flavour also counts,
 *  and a lot whose flavour is not stated stays in. */
private fun fitsFlavour(label: Label?, f: Filters): Boolean {
    if (label == null) return false
    if (label.major == null) return f.includeUnknown
    return label.major in f.flavours || (f.includeMinor && label.minor in f.flavours)
}

/** skip is "origins", "process" or "flavour" when counting how many beans one field would match. */
fun matches(bean: Bean, f: Filters, roasters: Set<String>, stale: Set<String>, skip: String? = null): Boolean {
    if (!f.allTime && bean.roaster !in roasters) return false
    // A search looks through every lot by name, whatever the filters say.
    val search = f.search.trim().lowercase()
    if (search.isNotEmpty()) return search.split(Regex("\\s+")).all { it in "${bean.title} ${bean.roaster}".lowercase() }
    if (f.inStock && !f.allTime && bean.soldOut) return false
    if (f.trustedOnly && !f.allTime && bean.roaster in stale) return false
    if (bean.per100g != null && bean.per100g > 0 && f.max < 120 && per200(bean.per100g) > f.max) return false
    if (f.brews.isNotEmpty() && brewKeys(bean.label).none { it in f.brews }) return false
    if (skip != "flavour" && f.flavours.isNotEmpty() && !fitsFlavour(bean.label, f)) return false
    if (f.roastMin > 0 || f.roastMax < 2) {
        if (bean.label?.roast == null) { if (!f.includeUnknown) return false }
        else {
            val roast = ROAST_LEVELS.indexOf(bean.label.roast.lowercase())
            if (roast < f.roastMin || roast > f.roastMax) return false
        }
    }
    if (skip != "origins" && f.origins.isNotEmpty() && values(bean, "origins").none { it in f.origins }) return false
    if (skip != "process" && !exprMatches(f.expr, values(bean, "process"))) return false
    return true
}

fun sortBeans(beans: List<Bean>, sort: String): List<Bean> = when (sort) {
    "new" -> beans.sortedByDescending { it.firstSeen }
    "per100g" -> beans.sortedBy { it.per100g ?: 999.0 }
    "flavour" -> beans.sortedBy { FLAVOUR_KEYS.indexOf(it.label?.major).let { i -> if (i < 0) 99 else i } }
    else -> beans
}

// ---- roaster freshness (same rules as the activity model) ----

const val FRESH_MS = 7 * 86400000L

class Source(
    val roaster: String, val lastOk: Instant?, val status: String?, val reason: String?, val nextTry: Instant?, val history: List<String>,
    // What the phone needs to read this roaster's feed itself.
    val url: String = "", val platform: String = "shopify", val path: String = "/coffee", val pageText: Boolean = false,
    val types: List<String>? = null, val tagsAny: List<String>? = null, val skip: List<String> = emptyList(),
    val collection: String = "",
) {
    fun ageMs(now: Instant = Instant.now()): Long? = lastOk?.let { maxOf(0, now.toEpochMilli() - it.toEpochMilli()) }
    val upToDate get() = ageMs().let { it != null && it <= FRESH_MS }
    val locked get() = !status.isNullOrBlank() && status != "ok"
    /** Old enough to mention: not read for two weeks. */
    val late get() = ageMs().let { it == null || it >= 2 * FRESH_MS }
    /** 1 right after a read, 0 after 30 days. */
    val freshness get() = ageMs()?.let { (1f - it / (30 * 86400000f)).coerceAtLeast(0f) } ?: 0f
}

fun instantOrNull(text: String?): Instant? = runCatching { Instant.parse(text) }.getOrNull()
    ?: runCatching { java.time.OffsetDateTime.parse(text).toInstant() }.getOrNull()

fun parseSources(a: JSONArray?): List<Source> = a?.let { list ->
    (0 until list.length()).map {
        val o = list.getJSONObject(it)
        Source(o.optString("roaster"), instantOrNull(o.optString("last_ok")), o.optString("status").ifBlank { null },
            o.optString("reason").ifBlank { null }, instantOrNull(o.optString("next_try")), o.strings("history"),
            o.optString("url").trimEnd('/'), o.optString("platform").ifBlank { "shopify" }, o.optString("path").ifBlank { "/coffee" }, o.optBoolean("page_text"),
            if (o.isNull("types")) null else o.strings("types"), if (o.isNull("tags_any")) null else o.strings("tags_any"), o.strings("skip"), o.optString("collection"))
    }
} ?: emptyList()

fun ageText(ms: Long?): String {
    if (ms == null) return "never"
    val minutes = ms / 60000
    if (minutes < 60) return "${maxOf(minutes, 1)} min"
    val hours = minutes / 60
    return if (hours < 48) "$hours h" else "${hours / 24} days"
}

/** "now", "5 h" or "14 d", for a chip. */
fun shortAge(ms: Long?): String {
    if (ms == null) return "new"
    val hours = ms / 3600000
    return if (hours < 1) "now" else if (hours < 24) "$hours h" else "${hours / 24} d"
}

val WISH_LEVELS = listOf("Surely in stock", "+ Sold out", "Everything")

fun wishShows(bean: Bean?, level: Int, stale: Set<String>): Boolean {
    if (bean == null || level >= 2) return true
    if (bean.roaster in stale) return false
    return level >= 1 || !bean.soldOut
}

// ---- activity runs ----

class Event(val beanId: String, val roaster: String, val title: String, val url: String, val kind: String, val detail: String)
class QueueEntry(val roaster: String, val status: String, val resolved: Boolean)

class Run(val raw: JSONObject) {
    val id = raw.optInt("id")
    val startedAt: String = raw.optString("started_at").ifBlank { raw.optString("finished_at") }
    val status = raw.optString("status")
    val legacy = raw.optBoolean("legacy")
    val source: String = raw.optString("source")
    val labeledCount = raw.optInt("labeled_count")
    val events = raw.optJSONArray("events")?.let { a ->
        (0 until a.length()).map { val e = a.getJSONObject(it); Event(e.optString("bean_id"), e.optString("roaster"), e.optString("title"), e.optString("url"), e.optString("event"), if (e.isNull("detail")) "" else e.optString("detail")) }
    } ?: emptyList()
    val queue = raw.optJSONArray("queue")?.let { a ->
        (0 until a.length()).map { val e = a.getJSONObject(it); QueueEntry(e.optString("roaster"), e.optString("status"), e.optBoolean("resolved")) }
    } ?: emptyList()
    fun changes(roasters: Set<String>) = events.filter { it.kind != "archived_checked" && it.roaster in roasters }
}

val EVENT_LABELS = listOf("new" to "New", "updated" to "Updated", "sold_out" to "Sold out", "gone" to "Gone", "restocked" to "Restocked")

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
            it.status == "ok" -> Triple(it.roaster, "ok", "Checked")
            it.status == "failed" -> Triple(it.roaster, "failed", "Could not be read")
            it.resolved -> Triple(it.roaster, "ok", "Checked later")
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
