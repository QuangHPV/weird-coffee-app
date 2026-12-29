package app.coffee

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant

class Replacement(val oldId: String, val newId: String, val reason: String, val changes: List<String>)

/**
 * Everything the screens show. The phone is a peer of the Mac: it keeps its own copy, changes it at once,
 * and keeps each change in an outbox until the Mac can take it (a sleeping Mac just means a longer wait).
 * Reads and sends every 15 seconds while the app is on screen. Claude and Playwright stay on the Mac.
 */
class AppState(app: Application) : AndroidViewModel(app) {
    val settings = Settings(app)
    private val api = Api(settings)
    private val cache = File(app.filesDir, "snapshot.json")
    private val outbox = Outbox(File(app.filesDir, "outbox.json"))
    private val flushLock = Mutex()

    var connected by mutableStateOf(settings.connected)
    var theme by mutableStateOf(settings.theme)
    var beans by mutableStateOf<List<Bean>>(emptyList())
    var beansJson by mutableStateOf("[]")      // as the Mac sent them, for the Farms map
    var tab by androidx.compose.runtime.mutableIntStateOf(0)
    var mapLot: String? = null                 // a lot the Farms map should open on
    var focusId by mutableStateOf<String?>(null)   // a lot opened from the map: shown in Browse even when filtered out
    var ranking by mutableStateOf<List<String>>(emptyList())
    var profile by mutableIntStateOf(settings.profile)       // whose votes, Wish list and picks are shown
    var taste by mutableStateOf<Taste?>(null)                // as the Mac last worked it out
    var votes by mutableStateOf<Map<String, Int>>(emptyMap())
    var tried by mutableStateOf<Set<String>>(emptySet())     // purchased bags, newest first; without a vote they wait for one
    var shelfTab by mutableStateOf("wish")                   // the open tab of the Shelf: picks (For you), wish or tried (Purchased)
    var animatedShelf by mutableStateOf(settings.animatedShelf)
    var picks by mutableStateOf<List<Pick>>(emptyList())     // stay while you vote, until a shuffle or a new visit
    private var shuffleSeed = ""
    var roasters by mutableStateOf<Set<String>>(emptySet())      // the ones the user follows
    var allRoasters by mutableStateOf<List<String>>(emptyList())
    var sources by mutableStateOf<List<Source>>(emptyList())
    var runs by mutableStateOf<List<Run>>(emptyList())
    /** Out of date warnings and scans only concern the roasters the user follows. */
    val followedSources get() = sources.filter { it.roaster in roasters }
    var running by mutableStateOf<JSONObject?>(null)
    var replacements by mutableStateOf<List<Replacement>>(emptyList())
    var tasks by mutableStateOf<List<Task>>(emptyList())
    var backlogError by mutableStateOf<String?>(null)
    var filters by mutableStateOf(Filters())
    var wishLevel by mutableStateOf(settings.wishLevel)
    var quietScans by mutableStateOf(settings.quietScans)
    var notifications by mutableStateOf(settings.notifications)
    var loaded by mutableStateOf(false)
    var offline by mutableStateOf(false)
    var message by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
    var relayNote by mutableStateOf("")      // progress and result of a scan done by this phone
    var pending by mutableIntStateOf(outbox.ops.size)     // changes waiting for the Mac
    private var poll: Job? = null
    private var foreground = false
    private var syncedRanking: List<String> = emptyList()   // the Wish list as the Mac last had it

    // A newer build on the Mac downloads quietly; "ready" means it can be installed.
    var updateState by mutableStateOf("none")       // none, downloading, ready
    var updateProgress by mutableStateOf(0f)
    var updateName by mutableStateOf("")
    var updateFile by mutableStateOf<File?>(null)
    private var checkingUpdate = false

    init {
        loadCache()
        outbox.ops.forEach { applyLocal(it) }
        if (connected) { startPolling(); Checks.schedule(app) }
    }

    private fun loadCache() {
        runCatching {
            val d = JSONObject(cache.readText())
            beans = parseBeans(d.getJSONArray("beans"))
            beansJson = d.getJSONArray("beans").toString()
            ranking = d.getJSONObject("ranking").strings("ids")
            syncedRanking = ranking
            d.optJSONObject("taste")?.let { showTaste(Taste(it), true) }
            roasters = d.getJSONObject("roasters").strings("selected").toSet()
            applyUpdate(d.getJSONObject("update"))
            d.optJSONObject("backlog")?.let { tasks = parseTasks(it.getJSONObject("document")) }
            loaded = true
        }
    }

    /** The app polls only while it is on screen; in the background the notification check takes over. */
    fun setForeground(on: Boolean) {
        foreground = on
        if (on && connected) viewModelScope.launch { cycle() }
    }

    fun startPolling() {
        poll?.cancel()
        poll = viewModelScope.launch {
            while (true) {
                if (foreground) cycle()
                delay(15000)
            }
        }
    }

    private suspend fun cycle() {
        flush()
        if (outbox.ops.isEmpty()) refresh()
    }

    private fun signedOut() {
        settings.disconnect(); connected = false; poll?.cancel(); Checks.cancel(getApplication())
    }

    suspend fun refresh() {
        try {
            val beansJson = api.arr("/api/beans")
            val asked = profile
            val tasteJson = readTaste()
            val rankingJson = api.obj("/api/ranking?profile=${tasteJson.getInt("profile")}")
            val roastersJson = api.obj("/api/roasters")
            val updateJson = api.obj("/api/update")
            val pendingJson = api.arr("/api/replacements")
            if (outbox.ops.isNotEmpty() || profile != asked) return      // a change was made meanwhile: send it first, then read
            beans = parseBeans(beansJson)
            this.beansJson = beansJson.toString()
            ranking = rankingJson.strings("ids")
            syncedRanking = ranking
            showTaste(Taste(tasteJson), false)
            roasters = roastersJson.strings("selected").toSet()
            applyUpdate(updateJson)
            replacements = (0 until pendingJson.length()).map {
                val o = pendingJson.getJSONObject(it)
                Replacement(o.optString("old_id"), o.optString("new_id"), o.optString("reason"), o.strings("changes"))
            }
            var backlogJson: JSONObject? = null
            runCatching {
                backlogJson = api.obj("/api/backlog")
                tasks = parseTasks(backlogJson!!.getJSONObject("document"))
                backlogError = null
            }.onFailure { backlogError = it.message }
            if (allRoasters.isEmpty()) allRoasters = sources.map { it.roaster }.sorted()
            offline = false
            loaded = true
            // Everything on screen counts as seen, so the background check only announces what comes later.
            settings.seenBeans = beans.map { it.id }.toSet()
            viewModelScope.launch { checkUpdate() }
            runCatching {
                val d = JSONObject().put("beans", beansJson).put("ranking", rankingJson).put("taste", tasteJson).put("roasters", roastersJson).put("update", updateJson)
                backlogJson?.let { d.put("backlog", it) }
                cache.writeText(d.toString())
            }
        } catch (e: ApiException) {
            if (e.status == 401) signedOut()
            offline = true
        }
    }

    private suspend fun readTaste() = api.obj("/api/taste?profile=${profile.takeIf { it > 0 } ?: ""}&shuffle=$shuffleSeed")

    private fun showTaste(new: Taste, newPicks: Boolean) {
        taste = new
        votes = new.votes
        tried = new.tried
        profile = new.profile
        settings.profile = profile
        if (newPicks || picks.isEmpty()) picks = new.picks
    }

    /** Reads a new set of picks; needs the Mac. */
    fun shuffle() = act {
        shuffleSeed = java.util.UUID.randomUUID().toString().take(6)
        showTaste(Taste(readTaste()), true)
    }

    fun openShelf(name: String) {
        if (name == "picks" && shelfTab != name) newPicks()
        shelfTab = name
    }

    /** Takes the latest picks; they then stay while you vote. */
    fun newPicks() { taste?.let { picks = it.picks } }

    fun chooseAnimatedShelf(on: Boolean) { animatedShelf = on; settings.animatedShelf = on }

    /** Switches only once the Mac has answered, so one profile's list is never shown under another's name. */
    fun chooseProfile(id: Int) = act { openProfile(id) }

    fun addProfile(name: String) = act { openProfile(api.obj("/api/profiles", "POST", JSONObject().put("name", name)).getInt("id")) }

    private suspend fun openProfile(id: Int) {
        flush()
        val list = api.obj("/api/ranking?profile=$id").strings("ids")
        val new = Taste(api.obj("/api/taste?profile=$id"))
        ranking = list
        syncedRanking = list
        showTaste(new, true)
        outbox.ops.forEach { applyLocal(it) }
    }

    private suspend fun checkUpdate() {
        if (checkingUpdate || updateState != "none") return
        checkingUpdate = true
        try {
            val v = api.obj("/api/app-version")
            val code = v.optInt("versionCode")
            val dir = File(getApplication<Application>().cacheDir, "updates")
            if (code <= BuildConfig.VERSION_CODE) { dir.deleteRecursively(); return }
            dir.mkdirs()
            val file = File(dir, "another-cup-$code.apk")
            updateName = v.optString("versionName")
            if (!file.exists()) {
                updateState = "downloading"
                updateProgress = 0f
                api.download("/app.apk", file) { updateProgress = it }
            }
            updateFile = file
            updateState = "ready"
            if (settings.notifiedVersion < code) settings.notifiedVersion = code    // seen on screen: no notification needed
        } catch (e: ApiException) {
            updateState = "none"
        } finally {
            checkingUpdate = false
        }
    }

    private fun applyUpdate(update: JSONObject) {
        sources = parseSources(update.optJSONArray("sources"))
        val list = update.optJSONArray("runs")
        runs = if (list == null) emptyList() else (0 until list.length()).map { Run(list.getJSONObject(it)) }
        running = if (update.optBoolean("running")) update.optJSONObject("run") else null
        allRoasters = (sources.map { it.roaster } + allRoasters).distinct().sorted()
    }

    // ---- connect ----

    fun connect(host: String, code: String, name: String, others: List<String> = emptyList(), onDone: (String?) -> Unit) {
        viewModelScope.launch {
            try {
                val addresses = (listOf(host) + others).map { it.trim().let { a -> if (':' in a) a else "$a:8000" } }
                // The first address that answers is used; the rest are kept for later.
                var token: String? = null
                var found = addresses.first()
                var failure: ApiException? = null
                for (address in addresses) {
                    try { token = api.pair(address, code, name); found = address; break }
                    catch (e: ApiException) { failure = e; if (e.status != 0) throw e }
                }
                if (token == null) throw failure!!
                settings.host = found
                settings.others = addresses - found
                settings.token = token
                connected = true
                foreground = true
                startPolling()
                Checks.schedule(getApplication())
                onDone(null)
            } catch (e: ApiException) { onDone(e.message) }
        }
    }

    fun disconnect() {
        poll?.cancel(); Checks.cancel(getApplication()); settings.disconnect(); connected = false; loaded = false
        cache.delete(); outbox.clear(); pending = 0; beans = emptyList(); beansJson = "[]"; tasks = emptyList(); ranking = emptyList()
        profile = 0; settings.profile = 0; taste = null; votes = emptyMap(); tried = emptySet(); picks = emptyList()
    }

    // ---- changes: applied here at once, sent to the Mac when it is reachable ----

    private fun applyLocal(op: JSONObject) {
        when (op.getString("op")) {
            "ranking" -> if (mine(op)) {      // a heart removes the downvote
                ranking = op.getJSONArray("ids").let { a -> (0 until a.length()).map { a.getString(it) } }
                votes = votes.filterNot { it.value < 0 && it.key in ranking }
            }
            "vote" -> if (mine(op)) {         // a downvote removes the heart
                val id = op.getString("id")
                votes = votes + (id to op.getInt("vote"))
                if (op.getInt("vote") < 0) { ranking = ranking - id; syncedRanking = syncedRanking - id }
            }
            "tried" -> if (mine(op)) {        // a tried bag leaves the Wish list
                val id = op.getString("id")
                tried = if (op.getBoolean("tried")) setOf(id) + (tried - id) else tried - id
                if (op.getBoolean("tried")) { ranking = ranking - id; syncedRanking = syncedRanking - id }
            }
            "roasters" -> roasters = op.getJSONArray("names").let { a -> (0 until a.length()).map { a.getString(it) }.toSet() }
            "task_add" -> tasks = tasks + parseTask(op.getJSONObject("task"))
            "task_edit" -> tasks = tasks.map {
                if (it.id == op.getString("id")) JSONObject(it.raw.toString()).also { copy -> applyFields(copy, op.getJSONObject("fields")) }.let(::parseTask) else it
            }
            "task_delete" -> tasks = tasks.filter { it.id != op.getString("id") }
            "decide" -> {
                val old = op.getString("old")
                val new = op.getString("new")
                replacements = replacements.filter { !(it.oldId == old && it.newId == new) }
                if (op.getBoolean("accept") && old in ranking) ranking = ranking.map { if (it == old) new else it }.distinct()
            }
        }
    }

    /** Whether a change belongs to the profile on screen. */
    private fun mine(op: JSONObject) = op.optInt("profile", profile) == profile

    private fun enqueue(op: JSONObject) {
        outbox.add(op)
        applyLocal(op)
        pending = outbox.ops.size
        viewModelScope.launch { flush() }
    }

    /** Sends the outbox in order. An unreachable Mac stops it and keeps everything; a refusal drops just that change. */
    private suspend fun flush() = flushLock.withLock {
        while (true) {
            val op = outbox.ops.firstOrNull() ?: break
            try {
                send(op)
                outbox.remove(op)
                pending = outbox.ops.size
                offline = false
            } catch (e: ApiException) {
                if (e.status == 401) { signedOut(); return@withLock }
                if (e.status == 0 || e.status >= 500) { offline = true; return@withLock }
                message = e.message
                outbox.remove(op)
                pending = outbox.ops.size
            }
        }
    }

    private suspend fun send(op: JSONObject) {
        when (op.getString("op")) {
            "ranking" -> sendRanking(op)
            "vote" -> {
                api.obj("/api/vote", "PUT", JSONObject().put("id", op.getString("id")).put("vote", op.getInt("vote")).put("profile", op.opt("profile") ?: JSONObject.NULL))
                if (mine(op) && op.getInt("vote") < 0) syncedRanking = syncedRanking - op.getString("id")
            }
            "tried" -> {
                api.obj("/api/tried", "PUT", JSONObject().put("id", op.getString("id")).put("tried", op.getBoolean("tried")).put("profile", op.opt("profile") ?: JSONObject.NULL))
                if (mine(op) && op.getBoolean("tried")) syncedRanking = syncedRanking - op.getString("id")
            }
            "roasters" -> api.obj("/api/roasters", "PUT", JSONObject().put("roasters", op.getJSONArray("names")))
            "decide" -> try {
                api.obj("/api/replacements/decide", "POST", JSONObject().put("old_id", op.getString("old")).put("new_id", op.getString("new")).put("accept", op.getBoolean("accept")))
            } catch (e: ApiException) { if (e.status != 400) throw e }      // 400: the Mac already decided
            else -> sendTask(op)
        }
    }

    private suspend fun sendRanking(op: JSONObject) {
        val base = op.getJSONArray("base").let { a -> (0 until a.length()).map { a.getString(it) } }
        val mine = op.getJSONArray("ids").let { a -> (0 until a.length()).map { a.getString(it) } }
        val known = beans.map { it.id }.toSet()
        val owner = op.opt("profile") ?: JSONObject.NULL
        repeat(3) {
            val now = api.obj("/api/ranking?profile=${op.optInt("profile").takeIf { it > 0 } ?: ""}")
            val merged = mergeRanking(base, mine, now.strings("ids")).filter { it in known || known.isEmpty() }
            try {
                api.obj("/api/ranking", "PUT", JSONObject().put("ids", JSONArray(merged)).put("revision", now.opt("revision") ?: JSONObject.NULL).put("profile", owner))
                if (!mine(op)) return
                syncedRanking = merged
                if (outbox.ops.size == 1 && outbox.ops[0] === op) ranking = merged
                return
            } catch (e: ApiException) { if (e.status != 409) throw e }
        }
        throw ApiException("The Wish list kept changing on the Mac")
    }

    private suspend fun sendTask(op: JSONObject) {
        repeat(3) {
            val current = api.obj("/api/backlog")
            val doc = current.getJSONObject("document")
            if (!applyTaskOp(doc, op)) return
            try {
                api.obj("/api/backlog", "PUT", JSONObject().put("document", doc).put("revision", current.optInt("revision")))
                return
            } catch (e: ApiException) { if (e.status != 409) throw e }
        }
        throw ApiException("The backlog kept changing on the Mac")
    }

    fun saveRanking(ids: List<String>) = enqueue(JSONObject().put("op", "ranking").put("ids", JSONArray(ids)).put("base", JSONArray(syncedRanking)).owned())
    fun showOnMap(id: String) { mapLot = id; tab = 3 }

    /** Opens a lot from the map in Browse; false for a roaster that is not followed. */
    fun openLot(id: String): Boolean {
        if (beans.none { it.id == id && it.roaster in roasters }) return false
        focusId = id
        tab = 0
        return true
    }

    fun toggleWish(bean: Bean) = saveRanking(if (bean.id in ranking) ranking - bean.id else ranking + bean.id)
    /** Tapping the arrow that is already on takes the vote back. */
    fun vote(bean: Bean, value: Int) = enqueue(JSONObject().put("op", "vote").put("id", bean.id).put("vote", if (votes[bean.id] == value) 0 else value).owned())
    /** Puts a bean on the Wish list where it was dropped, `ids` being the beans shown there; hidden beans keep their places. */
    fun placeWish(id: String, ids: List<String>) {
        val next = placeOnWishList(ranking, id, ids)
        if (next != ranking) saveRanking(next)
    }
    fun toggleTried(bean: Bean) = enqueue(JSONObject().put("op", "tried").put("id", bean.id).put("tried", bean.id !in tried).owned())
    private fun JSONObject.owned() = if (profile > 0) put("profile", profile) else this
    fun saveRoasters(names: Set<String>) = enqueue(JSONObject().put("op", "roasters").put("names", JSONArray(names.toList())))
    fun decide(r: Replacement, accept: Boolean) = enqueue(JSONObject().put("op", "decide").put("old", r.oldId).put("new", r.newId).put("accept", accept))

    /** fields: text, lane (a name, or JSONObject.NULL for Inbox) and done_at (a time, or JSONObject.NULL). */
    fun editTask(id: String, fields: JSONObject) = enqueue(JSONObject().put("op", "task_edit").put("id", id).put("fields", fields))
    fun deleteTask(id: String) = enqueue(JSONObject().put("op", "task_delete").put("id", id))
    fun addTask(text: String) = enqueue(
        JSONObject().put("op", "task_add").put(
            "task", JSONObject().put("id", java.util.UUID.randomUUID().toString()).put("text", text)
                .put("created", Instant.now().toString()).put("done_at", JSONObject.NULL),
        ),
    )

    // ---- needs the Mac awake: scanning ----

    private fun act(block: suspend () -> Unit) {
        viewModelScope.launch {
            if (busy) return@launch
            busy = true
            try { block(); message = null } catch (e: ApiException) { message = e.message } finally { busy = false }
        }
    }

    /** Asks the Mac to scan: the out of date roasters (names = null) or the ones picked. Claude and Playwright run only on the Mac. */
    fun scan(names: List<String>?) = act {
        val body = JSONObject().put("limit", 10).put("roasters", if (names == null) "stale" else JSONArray(names))
        applyUpdate(api.obj("/api/update", "POST", body))
    }

    /**
     * Reads the roasters' feeds on this phone's own connection, one store at a time, and hands them to the Mac,
     * which scans and labels them without touching the stores. names = null means the out of date ones.
     * A refusal (such as a 429) stops the run; the roasters already read are still sent.
     */
    fun scanFromPhone(names: List<String>?) = act {
        val list = if (names == null) followedSources.filter { it.locked || !it.upToDate } else sources.filter { it.roaster in names }
        if (list.isEmpty()) return@act
        val pages = JSONObject()
        val done = JSONArray()
        val failed = JSONObject()
        var failedName: String? = null
        var reason = ""
        try {
            for ((i, source) in list.withIndex()) {
                relayNote = "Reading ${source.roaster} (${i + 1} of ${list.size})"
                try {
                    readFeed(source) { delay(it) }.forEach { (url, text) -> pages.put(url, text) }
                    done.put(source.roaster)
                } catch (e: FeedError) {
                    failedName = source.roaster
                    failed.put(source.url, if (e.status == 0) 503 else e.status)
                    reason = if (e.status == 429) "rate limited" else e.message ?: ""
                    break
                }
                delay(RELAY_PAUSE_MS)
            }
            if (done.length() == 0 && failedName == null) { relayNote = ""; return@act }
            relayNote = "Sending to the Mac"
            val body = JSONObject().put("pages", pages).put("done", done).put("failed", failed).put("failed_name", failedName ?: JSONObject.NULL)
            applyUpdate(api.obj("/api/feeds", "POST", body))
            relayNote = if (failedName != null) "Stopped at $failedName, $reason. ${done.length()} sent to the Mac." else "${done.length()} sent to the Mac, which will scan them shortly."
        } catch (e: ApiException) {
            relayNote = ""
            throw e
        }
    }

    // ---- settings ----

    fun chooseTheme(value: String) { theme = value; settings.theme = value }
    fun chooseWishLevel(value: Int) { wishLevel = value; settings.wishLevel = value }
    fun chooseQuietScans(value: Boolean) { quietScans = value; settings.quietScans = value }
    fun chooseNotifications(value: Boolean) { notifications = value; settings.notifications = value }
}
