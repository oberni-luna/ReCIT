package studio.lunabee.nouveaurecit.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.EntityListEntity
import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.model.EntityListType
import studio.lunabee.nouveaurecit.data.model.UserRelation
import studio.lunabee.nouveaurecit.ui.lists.ListsTabSections

/** `LocalSearchMatchesListsTests`: mine by name, then my friends', the most recently changed first. */
class LocalSearchMatchesListsTest {
    private val lea: UserEntity = UserEntity(id = "lea", username = "lea", relation = UserRelation.Friend)

    private fun list(
        id: String,
        name: String,
        creator: String = "me",
        explanation: String = "",
        type: EntityListType = EntityListType.Work,
        created: Double = 0.0,
    ): ListWithElements = ListWithElements(
        EntityListEntity(id = id, name = name, explanation = explanation, type = type, creatorId = creator, created = created),
        emptyList(),
    )

    private fun search(query: String, vararg lists: ListWithElements): LocalSearchMatches<ListSearchMatch> =
        LocalSearchMatches.lists(ListsTabSections.of(lists.toList(), "me", listOf(lea)), query)

    private fun ids(matches: LocalSearchMatches<ListSearchMatch>): List<String> = matches.items.map { it.list.list.id }

    @Test
    fun shows_mine_by_name_then_my_friends_latest_first_each_with_its_owner() {
        val matches: LocalSearchMatches<ListSearchMatch> = LocalSearchMatches.lists(
            ListsTabSections.of(
                listOf(
                    list("lea-old", "Belles histoires", creator = "lea", created = 1.0),
                    list("lea-new", "Rebelles", creator = "lea", created = 2.0),
                    list("mine-z", "Zut, belle lecture"),
                    list("mine-a", "À la belle étoile"),
                ),
                "me",
                listOf(lea),
            ),
            "bel",
            InventorySearchRanking.NO_LIMIT,
        )
        assertEquals(listOf("mine-a", "mine-z", "lea-new", "lea-old"), ids(matches))
        assertEquals(listOf(null, null, "lea", "lea"), matches.items.map { it.owner?.name })
    }

    @Test
    fun matches_every_type_of_list_on_its_name_only() {
        val matches: LocalSearchMatches<ListSearchMatch> = search(
            "bel",
            list("authors", "Belles plumes", type = EntityListType.Author),
            list("described", "Polars", explanation = "De bels polars"),
        )
        assertEquals(listOf("authors"), ids(matches))
    }

    @Test
    fun leaves_out_the_list_of_a_reader_who_is_not_my_friend() {
        assertTrue(search("bel", list("stranger", "Belles", creator = "stranger")).items.isEmpty())
    }

    @Test
    fun shows_three_of_four_and_is_capped_exactly_three_is_not() {
        val mine: Array<ListWithElements> = arrayOf(list("a", "Bel A"), list("b", "Bel B"), list("c", "Bel C"))
        val matches: LocalSearchMatches<ListSearchMatch> = search("bel", *mine, list("lea", "Bel D", creator = "lea"))
        assertEquals(listOf("a", "b", "c"), ids(matches))
        assertEquals(4, matches.totalCount)
        assertTrue(matches.isCapped)
        assertFalse(search("bel", *mine).isCapped)
    }

    @Test
    fun a_blank_query_matches_no_list() {
        assertEquals(LocalSearchMatches<ListSearchMatch>(), search("  ", list("a", "Bel")))
    }
}
