package studio.lunabee.nouveaurecit.ui.lists

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.EntityListEntity
import studio.lunabee.nouveaurecit.data.model.EntityListType
import studio.lunabee.nouveaurecit.ui.navigation.DeepLink

/** Port of `BookShareLinkTests`' list elements: what « Partager » sends for the element in front. */
class ListElementLinkTest {
    @Test
    fun an_element_of_a_list_of_works_shares_its_book() {
        assertEquals(DeepLink.Entity(URI, from = "ada_l"), list(EntityListType.Work).elementLink(ELEMENT_ID, URI, "ada_l"))
    }

    @Test
    fun an_element_of_a_list_of_authors_shares_the_list_opened_on_it() {
        assertEquals(DeepLink.EntityList(LIST_ID, ELEMENT_ID), list(EntityListType.Author).elementLink(ELEMENT_ID, URI, "ada_l"))
    }

    @Test
    fun an_element_or_a_list_not_created_yet_shares_nothing() {
        assertNull(list(EntityListType.Work).elementLink("optimistic:1", URI, "ada_l").url)
        assertNull(list(EntityListType.Work, id = "optimistic:$LIST_ID").elementLink(ELEMENT_ID, URI, "ada_l").url)
    }

    private fun list(type: EntityListType, id: String = LIST_ID): EntityListEntity = EntityListEntity(id = id, name = "Recommandés", type = type)

    private companion object {
        const val URI: String = "wd:Q535"
        const val LIST_ID: String = "88b00676d608d9d53c5974fd9bc1009a"
        const val ELEMENT_ID: String = "88b00676d608d9d53c5974fd9bc8a871"
    }
}
