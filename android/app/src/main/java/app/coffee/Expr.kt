package app.coffee

/* The process filter is an expression typed with keys: a list of process names, "and", "or", "not", "(" and ")".
   Same rules as the Mac page. NOT binds tightest, then AND, then OR. An unfinished expression counts as far as it goes. */

private val OPERATORS = listOf("and", "or", "not", "(")

/** True for a token that completes a value: a name or ")". */
fun isTerm(token: String?) = token != null && token !in OPERATORS

fun openBrackets(expr: List<String>) = expr.count { it == "(" } - expr.count { it == ")" }

fun exprMatches(expr: List<String>, has: List<String>): Boolean {
    val tokens = expr.dropLastWhile { it in OPERATORS }
    if (tokens.isEmpty()) return true
    var at = 0
    var either: () -> Boolean = { true }
    fun one(): Boolean {
        val token = tokens.getOrNull(at++)
        if (token == "not") return !one()
        if (token != "(") return token in has
        val inside = either()
        at++  // the ")", or the end
        return inside
    }
    fun both(): Boolean {
        var result = one()
        while (tokens.getOrNull(at) == "and") { at++; result = one() && result }
        return result
    }
    either = {
        var result = both()
        while (tokens.getOrNull(at) == "or") { at++; result = both() || result }
        result
    }
    return either()
}

/** Adds a key or a process name. Where an AND or OR is missing, OR is put in. */
fun typeExpr(expr: List<String>, token: String): List<String> {
    val last = expr.lastOrNull()
    return when {
        token == "and" || token == "or" -> {
            val base = if (last == "and" || last == "or") expr.dropLast(1) else expr
            if (isTerm(base.lastOrNull())) base + token else expr
        }
        token == ")" -> if (isTerm(last) && openBrackets(expr) > 0) expr + token else expr
        token == "not" && last == "not" -> expr.dropLast(1)
        isTerm(last) -> expr + "or" + token
        else -> expr + token
    }
}

/** Takes a name out, with its NOT and its AND or OR, and any brackets left empty. */
fun dropTerm(expr: List<String>, index: Int): List<String> {
    val out = expr.toMutableList()
    fun drop(start: Int) {
        var at = start
        out.removeAt(at)
        while (out.getOrNull(at - 1) == "not") out.removeAt(--at)
        if (out.getOrNull(at - 1).let { it == "and" || it == "or" }) out.removeAt(at - 1)
        else if (out.getOrNull(at).let { it == "and" || it == "or" }) out.removeAt(at)
        else if (out.getOrNull(at - 1) == "(" && out.getOrNull(at) == ")") { out.removeAt(at); drop(at - 1) }
    }
    drop(index)
    return out
}

// Which brew styles suit a lot: our own judgement from flavour, roast and what the roaster roasted it for. Same as the Mac page.
class Brew(val key: String, val name: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

val BREWS by lazy {
    listOf(
        Brew("filter", "Filter", Icons.BrewFilter), Brew("espresso", "Espresso", Icons.BrewEspresso),
        Brew("ice", "On the rocks", Icons.BrewIce), Brew("moka", "Moka pot", Icons.BrewMoka),
    )
}

fun brewKeys(label: Label?): List<String> {
    val major = label?.major ?: return emptyList()
    val roast = label.roast?.lowercase()
    val heavy = major == "nutty_cocoa" || major == "roasted"  // needs body, which filter lacks
    return listOfNotNull(
        "filter".takeIf { label.use != "espresso" && !heavy && roast != "dark" },
        "espresso".takeIf { label.use != "filter" || major == "nutty_cocoa" },
        "ice".takeIf { roast != "dark" && (label.minor == "fermented" || major in listOf("fermented", "berry", "other_fruit", "citrus")) },
        "moka".takeIf { roast != "light" && major in listOf("nutty_cocoa", "roasted", "spice", "sweet", "dried_fruit") },
    )
}
