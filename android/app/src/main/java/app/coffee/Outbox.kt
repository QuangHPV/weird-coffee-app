package app.coffee

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Changes made on the phone, kept in a file until the Mac can take them. Each is a small JSON object with an "op". */
class Outbox(private val file: File) {
    var ops: List<JSONObject> = load()
        private set

    private fun load(): List<JSONObject> = runCatching {
        val a = JSONArray(file.readText())
        (0 until a.length()).map { fromOlder(a.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    /** Versions up to 0.4.8 called a downvote "archive". */
    private fun fromOlder(op: JSONObject) = if (op.getString("op") != "archive") op else
        JSONObject().put("op", "vote").put("id", op.getString("id")).put("vote", if (op.getBoolean("archived")) -1 else 0)

    private fun save() {
        val temp = File(file.path + ".tmp")
        temp.writeText(JSONArray(ops).toString())
        temp.renameTo(file)
    }

    fun clear() { ops = emptyList(); file.delete() }

    fun remove(op: JSONObject) { ops = ops.filter { it !== op }; save() }

    /** Adds a change. Later changes to the same thing replace earlier ones, so the file stays small. */
    fun add(op: JSONObject) {
        val kind = op.getString("op")
        val next = ops.toMutableList()
        when (kind) {
            "ranking" -> {
                val old = next.firstOrNull { it.getString("op") == "ranking" && sameProfile(it, op) }
                if (old != null) { op.put("base", old.getJSONArray("base")); next.remove(old) }
                next.add(op)
            }
            "roasters" -> { next.removeAll { it.getString("op") == "roasters" }; next.add(op) }
            "vote" -> {
                next.removeAll { it.getString("op") == "vote" && it.getString("id") == op.getString("id") && sameProfile(it, op) }
                if (op.getInt("vote") < 0) forgetWish(next, op)
                next.add(op)
            }
            "tried" -> {
                next.removeAll { it.getString("op") == "tried" && it.getString("id") == op.getString("id") && sameProfile(it, op) }
                if (op.getBoolean("tried")) forgetWish(next, op)
                next.add(op)
            }
            "task_add" -> next.add(op)
            "task_edit" -> {
                val id = op.getString("id")
                val added = next.firstOrNull { it.getString("op") == "task_add" && it.getJSONObject("task").getString("id") == id }
                val edit = next.firstOrNull { it.getString("op") == "task_edit" && it.getString("id") == id }
                when {
                    added != null -> applyFields(added.getJSONObject("task"), op.getJSONObject("fields"))
                    edit != null -> { val fields = edit.getJSONObject("fields"); val more = op.getJSONObject("fields"); more.keys().forEach { fields.put(it, more.get(it)) } }
                    else -> next.add(op)
                }
            }
            "task_delete" -> {
                val id = op.getString("id")
                val added = next.any { it.getString("op") == "task_add" && it.getJSONObject("task").getString("id") == id }
                next.removeAll { (it.getString("op") == "task_add" && it.getJSONObject("task").getString("id") == id) || (it.getString("op") == "task_edit" && it.getString("id") == id) }
                if (!added) next.add(op)
            }
            "decide" -> {
                next.removeAll { it.getString("op") == "decide" && it.getString("old") == op.getString("old") && it.getString("new") == op.getString("new") }
                next.add(op)
            }
            else -> next.add(op)
        }
        ops = next
        save()
    }
}

/** A downvote or a tried bag takes the bean off the Wish list, so a waiting Wish list change must forget it. */
private fun forgetWish(ops: List<JSONObject>, op: JSONObject) = ops.filter { it.getString("op") == "ranking" && sameProfile(it, op) }.forEach { r ->
    for (key in listOf("ids", "base")) r.put(key, without(r.getJSONArray(key), op.getString("id")))
}

private fun sameProfile(a: JSONObject, b: JSONObject) = a.optInt("profile") == b.optInt("profile")

private fun without(ids: JSONArray, id: String) = JSONArray((0 until ids.length()).map { ids.getString(it) }.filter { it != id })

/** Sets the given fields on a task. A null lane means Inbox, so the key is removed. */
fun applyFields(task: JSONObject, fields: JSONObject) {
    for (key in fields.keys()) {
        val value = fields.get(key)
        if (key == "lane" && value == JSONObject.NULL) task.remove("lane") else task.put(key, value)
    }
}

/** Applies one task change to the Mac's backlog document. Returns false if there is nothing to do (the task is gone, or already there). */
fun applyTaskOp(doc: JSONObject, op: JSONObject): Boolean {
    val list = doc.getJSONArray("tasks")
    fun indexOf(id: String): Int = (0 until list.length()).firstOrNull { list.getJSONObject(it).getString("id") == id } ?: -1
    when (op.getString("op")) {
        "task_add" -> {
            val task = op.getJSONObject("task")
            if (indexOf(task.getString("id")) >= 0) return false
            list.put(JSONObject(task.toString()))
        }
        "task_edit" -> {
            val i = indexOf(op.getString("id"))
            if (i < 0) return false
            applyFields(list.getJSONObject(i), op.getJSONObject("fields"))
        }
        "task_delete" -> {
            val i = indexOf(op.getString("id"))
            if (i < 0) return false
            list.remove(i)
        }
        else -> return false
    }
    return true
}
