package app.coffee

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

class ApiException(message: String, val status: Int = 0) : Exception(message)

/** What the phone remembers about its Mac: address ("192.168.0.35:8000"), device token, theme. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("another-cup", Context.MODE_PRIVATE)
    var host: String
        get() = prefs.getString("host", "") ?: ""
        set(value) = prefs.edit().putString("host", value.trim()).apply()
    /** Other addresses for the same Mac (ZeroTier), tried when the main one does not answer. */
    var others: List<String>
        get() = (prefs.getString("others", "") ?: "").split(",").filter { it.isNotBlank() }
        set(value) = prefs.edit().putString("others", value.joinToString(",")).apply()
    /** An address that answered becomes the main one; the old main one goes to the others. */
    fun promote(address: String) {
        others = (others - address) + host
        host = address
    }
    var token: String
        get() = prefs.getString("token", "") ?: ""
        set(value) = prefs.edit().putString("token", value).apply()
    var theme: String
        get() = prefs.getString("theme", "system") ?: "system"
        set(value) = prefs.edit().putString("theme", value).apply()
    /** The chosen profile, 0 for the Mac's first one. */
    var profile: Int
        get() = prefs.getInt("profile", 0)
        set(value) = prefs.edit().putInt("profile", value).apply()
    /** The animated shelf, an experiment: off unless turned on in Settings. */
    var animatedShelf: Boolean
        get() = prefs.getBoolean("animatedShelf", false)
        set(value) = prefs.edit().putBoolean("animatedShelf", value).apply()
    var wishLevel: Int
        get() = prefs.getInt("wishLevel", 2)
        set(value) = prefs.edit().putInt("wishLevel", value).apply()
    var quietScans: Boolean
        get() = prefs.getBoolean("quietScans", false)
        set(value) = prefs.edit().putBoolean("quietScans", value).apply()
    var notifications: Boolean
        get() = prefs.getBoolean("notifications", true)
        set(value) = prefs.edit().putBoolean("notifications", value).apply()
    /** Beans the phone has already shown or announced, so a notification means something new. */
    var seenBeans: Set<String>
        get() = prefs.getStringSet("seenBeans", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("seenBeans", value).apply()
    /** The newest app build the phone has already told about. */
    var notifiedVersion: Int
        get() = prefs.getInt("notifiedVersion", 0)
        set(value) = prefs.edit().putInt("notifiedVersion", value).apply()
    val connected get() = host.isNotBlank() && token.isNotBlank()
    fun disconnect() { prefs.edit().remove("token").remove("seenBeans").remove("notifiedVersion").apply() }
}

/** Talks to the coffee server on the Mac. Every call returns parsed JSON or throws ApiException. */
class Api(private val settings: Settings) {
    suspend fun call(path: String, method: String = "GET", body: JSONObject? = null, host: String = settings.host, token: String = settings.token): Any {
        try {
            return request(path, method, body, host, token)
        } catch (e: ApiException) {
            if (e.status != 0 || host != settings.host) throw e   // the Mac answered, or this is a pairing
            for (other in settings.others) {
                try {
                    val reply = request(path, method, body, other, token)
                    settings.promote(other)
                    return reply
                } catch (f: ApiException) { if (f.status != 0) throw f }
            }
            throw e
        }
    }

    private suspend fun request(path: String, method: String, body: JSONObject?, host: String, token: String): Any =
        withContext(Dispatchers.IO) {
            try {
                val conn = URL("http://$host$path").openConnection() as HttpURLConnection
                conn.requestMethod = method
                conn.connectTimeout = 6000
                conn.readTimeout = 20000
                conn.setRequestProperty("X-Token", token)
                conn.setRequestProperty("Origin", "http://$host")   // the Mac checks it for requests that arrive from itself
                if (body != null) {
                    val bytes = body.toString().toByteArray()
                    conn.doOutput = true
                    conn.setRequestProperty("Content-Type", "application/json")
                    conn.setFixedLengthStreamingMode(bytes.size)
                    conn.outputStream.use { it.write(bytes) }
                }
                val code = conn.responseCode
                val text = (if (code in 200..299) conn.inputStream else conn.errorStream)?.use { String(it.readBytes()) } ?: ""
                if (code !in 200..299) {
                    val message = runCatching { JSONObject(text).optString("error") }.getOrDefault("").ifBlank { "HTTP $code" }
                    throw ApiException(message, code)
                }
                if (text.isBlank()) JSONObject() else if (text.trim().startsWith("[")) JSONArray(text) else JSONObject(text)
            } catch (e: ApiException) {
                throw e
            } catch (e: Exception) {
                throw ApiException("Can't reach the Mac. Is it awake, and is the phone on its Wi-Fi or ZeroTier?")
            }
        }

    suspend fun obj(path: String, method: String = "GET", body: JSONObject? = null) = call(path, method, body) as JSONObject
    suspend fun arr(path: String) = call(path) as JSONArray

    /** Saves a file from the Mac, reporting progress from 0 to 1. The file appears only when complete. */
    suspend fun download(path: String, target: File, onProgress: (Float) -> Unit) = withContext(Dispatchers.IO) {
        val part = File(target.path + ".part")
        try {
            val conn = URL("http://${settings.host}$path").openConnection() as HttpURLConnection
            conn.connectTimeout = 6000
            conn.readTimeout = 30000
            conn.setRequestProperty("X-Token", settings.token)
            conn.setRequestProperty("Origin", "http://${settings.host}")
            if (conn.responseCode != 200) throw ApiException("HTTP ${conn.responseCode}", conn.responseCode)
            val total = conn.contentLengthLong
            conn.inputStream.use { input ->
                part.outputStream().use { out ->
                    val buffer = ByteArray(65536)
                    var done = 0L
                    while (true) {
                        val n = input.read(buffer)
                        if (n < 0) break
                        out.write(buffer, 0, n)
                        done += n
                        if (total > 0) onProgress(done.toFloat() / total)
                    }
                }
            }
            if (!part.renameTo(target)) throw ApiException("Could not save the update")
        } catch (e: ApiException) {
            part.delete()
            throw e
        } catch (e: Exception) {
            part.delete()
            throw ApiException("Could not download the update")
        }
    }

    /** First connection: trade the pairing code for a device token. */
    suspend fun pair(host: String, code: String, name: String): String =
        (call("/api/pair", "POST", JSONObject().put("code", code).put("name", name), host, "") as JSONObject).getString("token")
}
