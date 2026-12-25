package app.coffee

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Phone relay: read a roaster's feed on this phone's own connection, so the Mac never has to.
 * The result is {feed URL: response text}, the same URLs the Mac's scraper would have requested.
 * Same steps as `shared/ui/relay.js`.
 */
const val RELAY_PAUSE_MS = 1500L    // between requests to the same store

class FeedError(message: String, val status: Int = 0) : Exception(message)

private suspend fun get(url: String): String = withContext(Dispatchers.IO) {
    try {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10000
        conn.readTimeout = 30000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
        val code = conn.responseCode
        if (code !in 200..299) throw FeedError("HTTP $code", code)
        conn.inputStream.use { String(it.readBytes()) }
    } catch (e: FeedError) {
        throw e
    } catch (e: Exception) {
        throw FeedError("Network request failed")
    }
}

/** Keep only what the Mac reads, so the upload stays small. */
private fun trim(product: JSONObject): JSONObject {
    val kept = JSONObject()
    for (key in listOf("title", "handle", "product_type", "tags", "variants", "body_html")) if (product.has(key)) kept.put(key, product.get(key))
    val images = product.optJSONArray("images") ?: JSONArray()
    kept.put("images", JSONArray().also { if (images.length() > 0) it.put(images.get(0)) })
    return kept
}

private fun tagList(product: JSONObject): List<String> {
    val tags = product.opt("tags")
    return when (tags) {
        is JSONArray -> (0 until tags.length()).map { tags.optString(it) }
        is String -> tags.split(",").map { it.trim() }
        else -> emptyList()
    }
}

/** Products the Mac would read a product page for: kept by the roaster's filters, with no description in the feed. */
private fun needsPage(source: Source, product: JSONObject): Boolean {
    val text = product.optString("body_html").replace(Regex("<[^>]*>|&nbsp;"), "").trim()
    val variants = product.optJSONArray("variants")
    if (text.isNotEmpty() || variants == null || variants.length() == 0) return false
    if (source.types != null && product.optString("product_type") !in source.types) return false
    if (source.tagsAny != null && source.tagsAny.isNotEmpty() && tagList(product).none { it in source.tagsAny }) return false
    val title = product.optString("title").lowercase()
    return source.skip.none { title.contains(it.lowercase()) }
}

/** The Mac only reads text out of the page body, so scripts and styles can go. */
private fun slim(html: String) = html.replace(Regex("<(script|style)[^>]*>[\\s\\S]*?</\\1>", RegexOption.IGNORE_CASE), " ")

/** The part of a Wix page that lists each size with its price and stock. */
private fun wixSizes(html: String): String {
    val start = html.indexOf("\"productItems\":[")
    val end = html.indexOf("\"productType\"", maxOf(start, 0))
    return if (start < 0 || end < 0) "" else html.substring(start, end)
}

suspend fun readFeed(source: Source, wait: suspend (Long) -> Unit): Map<String, String> {
    if (source.platform == "squarespace") {
        val url = "${source.url}${source.path}?format=json-pretty"
        return mapOf(url to get(url))
    }
    if (source.platform == "wix") {
        // No feed: the store sitemap, then each product page's JSON-LD and sizes (the Mac reads only those).
        val sitemap = "${source.url}/store-products-sitemap.xml"
        val found = LinkedHashMap<String, String>()
        found[sitemap] = get(sitemap)
        val ld = Regex("<script type=\"application/ld\\+json\"[^>]*>[\\s\\S]*?</script>")
        for (loc in Regex("<loc>([^<]+)</loc>").findAll(found.getValue(sitemap)).map { it.groupValues[1] }.toList()) {
            wait(RELAY_PAUSE_MS)
            val html = get(loc)
            found[loc] = ld.findAll(html).joinToString("\n") { it.value } + "\n" + wixSizes(html)
        }
        return found
    }
    val pages = LinkedHashMap<String, String>()
    val all = mutableListOf<JSONObject>()
    var page = 1
    while (true) {
        val url = "${source.url}${source.collection}/products.json?limit=250&page=$page&currency=SGD"
        val products = runCatching { JSONObject(get(url)).getJSONArray("products") }.getOrElse {
            if (it is FeedError) throw it else throw FeedError("No product list")
        }
        pages[url] = JSONObject().put("products", JSONArray((0 until products.length()).map { trim(products.getJSONObject(it)) })).toString()
        for (i in 0 until products.length()) all.add(products.getJSONObject(i))
        if (products.length() == 0) break
        wait(RELAY_PAUSE_MS)
        page++
    }
    if (source.pageText) {
        for (product in all.filter { needsPage(source, it) }) {
            val url = "${source.url}/products/${product.optString("handle")}"
            pages[url] = slim(get(url))
            wait(RELAY_PAUSE_MS)
        }
    }
    return pages
}
