package app.coffee

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.view.HapticFeedbackConstants
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import org.json.JSONArray
import org.json.JSONObject

private const val HOST = "shelf.local"   // not a real site: every file is answered from inside the app

/** What stands on the three shelves, as shelf.js wants it. */
private fun shelvesJson(vm: AppState): String {
    val byId = vm.beans.associateBy { it.id }
    fun shelf(key: String, name: String, empty: String, ids: List<String>, more: JSONObject.(Bean, Int) -> Unit): JSONObject {
        val bags = JSONArray()
        ids.mapNotNull { byId[it] }.forEachIndexed { i, b ->
            bags.put(JSONObject().put("id", b.id).put("title", b.title).put("roaster", b.roaster).put("flavour", b.label?.major).apply { more(b, i) })
        }
        return JSONObject().put("key", key).put("name", name).put("empty", empty).put("bags", bags)
    }
    return JSONArray()
        .put(shelf("picks", "For you", "Nothing new in stock.", vm.picks.map { it.id }.filter { it !in vm.ranking && it !in vm.tried }) { b, _ -> put("tag", b.price?.let { "$%.0f".format(it) } ?: "") })
        .put(shelf("wish", "Wish list", "No beans yet.", vm.ranking) { b, i -> put("tag", i + 1).put("out", b.soldOut) })
        .put(shelf("tried", "Purchased", "No purchased bags yet.", vm.tried.toList()) { b, _ ->
            val vote = vm.votes[b.id] ?: 0
            put("ask", vote == 0).put("tag", if (vote == 0) "" else signed(vote)).put("tone", if (vote > 0) "up" else if (vote < 0) "down" else "")
        }).toString()
}

/** One coffee's page in the almanac. */
private fun entryJson(vm: AppState, id: String): String {
    val b = vm.beans.firstOrNull { it.id == id } ?: return "null"
    val l = b.label
    val why = JSONArray()
    vm.picks.firstOrNull { it.id == id }?.let { pick ->
        if (pick.wild) why.put(JSONObject().put("text", "Wild card"))
        pick.good.forEach { why.put(JSONObject().put("text", it).put("tone", "up")) }
        pick.bad.forEach { why.put(JSONObject().put("text", it).put("tone", "down")) }
    }
    return JSONObject().put("title", b.title).put("roaster", b.roaster).put("flavour", l?.major)
        .put("where", l?.origins?.joinToString(" + ")).put("process", l?.process?.joinToString(", ")).put("notes", l?.notes?.joinToString(", "))
        .put("roast", l?.roast?.replaceFirstChar { it.uppercase() })
        .put("price", b.price?.let { "$%.2f".format(it) + (b.grams?.let { g -> " for %.0fg".format(g) } ?: "") })
        .put("out", b.soldOut).put("hearted", id in vm.ranking).put("purchased", id in vm.tried).put("vote", vm.votes[id] ?: 0).put("onMap", b.onMap).put("why", why).toString()
}

/** The Mac page's own animated shelf (assets/shelf), filled with this phone's beans. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AnimatedShelf(vm: AppState) {
    val p = LocalPalette.current
    val shelves by rememberUpdatedState(shelvesJson(vm))
    var web by remember { mutableStateOf<WebView?>(null) }
    var reading by remember { mutableStateOf(false) }      // an almanac page is open
    BackHandler(reading) { web?.evaluateJavascript("closePage()", null) }
    LaunchedEffect(Unit) { vm.newPicks() }
    LaunchedEffect(shelves, web) { web?.evaluateJavascript("window.refresh?.()", null) }
    Box(Modifier.fillMaxSize()) {
        key(p.name) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                onRelease = { web = null; reading = false; it.destroy() },
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        setBackgroundColor(p.bg.toArgb())
                        settings.javaScriptEnabled = true
                        val view = this
                        // The page calls these on its own thread; the app's state changes on the main one.
                        addJavascriptInterface(object {
                            @JavascriptInterface fun shelves(): String = shelves
                            @JavascriptInterface fun entry(id: String): String = entryJson(vm, id)
                            @JavascriptInterface fun opened(open: Boolean) { view.post { reading = open } }
                            @JavascriptInterface fun act(id: String, act: String) {
                                view.post {
                                    val bean = vm.beans.firstOrNull { it.id == id } ?: return@post
                                    when (act) {
                                        "heart" -> vm.toggleWish(bean)
                                        "bag" -> vm.toggleTried(bean)
                                        "up" -> vm.vote(bean, 1)
                                        "down" -> vm.vote(bean, -1)
                                        "map" -> vm.showOnMap(id)
                                        "shop" -> runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(bean.url))) }
                                    }
                                }
                            }
                            @JavascriptInterface fun shuffle() { view.post { vm.shuffle() } }
                            @JavascriptInterface fun lift() { view.post { view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS) } }
                            @JavascriptInterface fun drop(id: String, to: String, ids: String) {
                                val order = JSONArray(ids).let { a -> (0 until a.length()).map { a.getString(it) } }
                                view.post {
                                    if (to == "wish") vm.placeWish(id, order)
                                    else vm.beans.firstOrNull { it.id == id && id !in vm.tried }?.let { vm.toggleTried(it) }
                                }
                            }
                        }, "app")
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                                if (request.url.host != HOST) return null
                                val name = request.url.lastPathSegment ?: return null
                                val type = when (name.substringAfterLast('.')) { "html" -> "text/html"; "js" -> "text/javascript"; else -> "text/css" }
                                val body = if (name == "theme.css") themeCss(p).byteInputStream() else runCatching { context.assets.open("shelf/$name") }.getOrNull() ?: return null
                                return WebResourceResponse(type, "utf-8", body)
                            }
                        }
                        loadUrl("https://$HOST/index.html${if (p.dark) "?dark" else ""}")
                        web = this
                    }
                },
            )
        }
    }
}
