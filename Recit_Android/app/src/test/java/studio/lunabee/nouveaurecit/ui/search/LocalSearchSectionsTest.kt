package studio.lunabee.nouveaurecit.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.UserEntity

/** The sections are drawn under the query they answer, never under another word typed since. */
class LocalSearchSectionsTest {
    private val harry: LocalSearchSections = LocalSearchSections(
        query = "harry",
        friends = LocalSearchMatches(listOf(UserEntity(id = "harry", username = "harry")), totalCount = 1),
    )

    @Test
    fun answer_the_query_they_were_found_for() {
        assertEquals(harry, harry.answering("harry"))
    }

    @Test
    fun stay_while_the_same_word_is_typed_or_erased() {
        assertEquals(harry, harry.answering("harry p"))
        assertEquals(harry, harry.answering("harr"))
    }

    @Test
    fun answer_no_other_word() {
        assertNull(harry.answering("zola"))
    }

    @Test
    fun answer_nothing_before_the_store_was_read() {
        assertNull(LocalSearchSections().answering("harry"))
    }
}
