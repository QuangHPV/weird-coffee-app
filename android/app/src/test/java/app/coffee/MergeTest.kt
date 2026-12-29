package app.coffee

import org.junit.Assert.assertEquals
import org.junit.Test

class MergeTest {
    @Test fun addsAndRemovalsApplyToTheMacOrder() {
        // phone added d and removed b; the Mac meanwhile added e and moved c first
        val merged = mergeRanking(base = listOf("a", "b", "c"), mine = listOf("a", "c", "d"), theirs = listOf("c", "a", "b", "e"))
        assertEquals(listOf("c", "a", "e", "d"), merged)
    }

    @Test fun phoneReorderKeepsPhoneOrderAndTakesMacAdditions() {
        val merged = mergeRanking(base = listOf("a", "b", "c"), mine = listOf("c", "b", "a"), theirs = listOf("a", "b", "c", "e"))
        assertEquals(listOf("c", "b", "a", "e"), merged)
    }

    @Test fun phoneReorderDropsWhatTheMacRemoved() {
        val merged = mergeRanking(base = listOf("a", "b", "c"), mine = listOf("c", "b", "a"), theirs = listOf("a", "c"))
        assertEquals(listOf("c", "a"), merged)
    }

    @Test fun nothingChangedOnThePhone() {
        val merged = mergeRanking(base = listOf("a", "b"), mine = listOf("a", "b"), theirs = listOf("b", "a", "z"))
        assertEquals(listOf("b", "a", "z"), merged)
    }

    @Test fun phoneAddAlreadyOnTheMacIsNotDoubled() {
        val merged = mergeRanking(base = listOf("a"), mine = listOf("a", "x"), theirs = listOf("a", "x"))
        assertEquals(listOf("a", "x"), merged)
    }

    @Test fun aBagDroppedOnTheShelfKeepsHiddenBeansInPlace() {
        // "x" is on the list but not shown.
        assertEquals(listOf("b", "x", "a", "c"), placeOnWishList(listOf("a", "x", "b", "c"), "a", listOf("b", "a", "c")))
        assertEquals(listOf("a", "x", "new", "b"), placeOnWishList(listOf("a", "x", "b"), "new", listOf("a", "new", "b")))
        assertEquals(listOf("a", "x", "new"), placeOnWishList(listOf("a", "x"), "new", listOf("a", "new")))
    }

    @Test fun searchFindsALotByNameWhateverTheFiltersSay() {
        val bean = Bean("a", "Homeground", "El Diviso - Sidra", "", 54.0, 100.0, 54.0, false, true, "", null, "", null)
        fun found(search: String, roasters: Set<String> = setOf("Homeground")) = matches(bean, Filters(search = search), roasters, emptySet())
        assertEquals(listOf(true, true, false, false), listOf(found("sidra diviso"), found("homeground"), found("kenya"), found("")))
        assertEquals(false, found("sidra", setOf("Nylon")))
        assertEquals(false, Filters(search = "x").custom)
    }
}
