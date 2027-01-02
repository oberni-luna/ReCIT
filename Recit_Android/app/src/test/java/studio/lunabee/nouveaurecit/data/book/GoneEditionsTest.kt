package studio.lunabee.nouveaurecit.data.book

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.EditionEntity

/** What the book screen loads again after a merge took its edition away. */
class GoneEditionsTest {
    private val stored: MutableStateFlow<Map<String, EditionEntity>> =
        MutableStateFlow(listOf("inv:A", "inv:B").associateWith { EditionEntity(uri = it, title = it) })

    @Test
    fun anEditionThatLeavesTheStoreIsToldOnceAndOnlyWhileShown() = runTest {
        val shown: MutableStateFlow<String?> = MutableStateFlow(null)
        val gone: MutableList<String> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            shown.goneEditions { uri -> stored.map { it[uri] } }.collect { gone += it }
        }

        shown.value = "inv:A"
        assertEquals(emptyList<String>(), gone)

        stored.value = stored.value - "inv:A"
        stored.value = stored.value + ("inv:C" to EditionEntity(uri = "inv:C", title = "C"))
        assertEquals(listOf("inv:A"), gone)

        shown.value = "inv:B"
        assertEquals(listOf("inv:A"), gone)

        shown.value = null
        stored.value = emptyMap()
        assertEquals(listOf("inv:A"), gone)
    }
}
