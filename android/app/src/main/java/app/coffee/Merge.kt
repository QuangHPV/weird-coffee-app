package app.coffee

/**
 * A Wish list edited on the phone while the Mac was out of reach, merged with the list the Mac has now.
 * `base` is the list both sides last agreed on, `mine` the phone's list, `theirs` the Mac's list.
 * If the phone only added or removed beans, those changes are applied to the Mac's order.
 * If the phone reordered, the phone's order wins, minus what the Mac removed, plus what the Mac added.
 */
fun mergeRanking(base: List<String>, mine: List<String>, theirs: List<String>): List<String> {
    val baseSet = base.toSet()
    val mineSet = mine.toSet()
    val theirSet = theirs.toSet()
    val reordered = mine.filter { it in baseSet } != base.filter { it in mineSet }
    return if (!reordered) {
        val removedByMe = baseSet - mineSet
        theirs.filter { it !in removedByMe } + mine.filter { it !in baseSet && it !in theirSet }
    } else {
        val removedByThem = baseSet - theirSet
        mine.filter { it !in removedByThem } + theirs.filter { it !in baseSet && it !in mineSet }
    }
}

/** The Wish list after bean `id` was dropped between the shown beans `ids`; hidden beans keep their places. */
fun placeOnWishList(ranking: List<String>, id: String, ids: List<String>): List<String> {
    if (id in ranking) {
        val queue = ids.iterator()
        return ranking.map { if (it in ids) queue.next() else it }
    }
    val below = ranking.indexOf(ids.getOrNull(ids.indexOf(id) + 1))
    return if (below < 0) ranking + id else ranking.take(below) + id + ranking.drop(below)
}
