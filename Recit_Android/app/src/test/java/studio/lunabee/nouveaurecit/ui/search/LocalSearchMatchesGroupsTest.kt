package studio.lunabee.nouveaurecit.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.groups.GroupMembership
import studio.lunabee.nouveaurecit.data.groups.MyGroups
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup

/** `LocalSearchMatchesGroupsTests`: the groups I belong to only, by name. */
class LocalSearchMatchesGroupsTest {
    private val me: List<GroupMembership> = listOf(GroupMembership(user = "me"))

    private fun member(id: String, name: String): ReaderGroup = ReaderGroup(id = id, name = name, members = me)

    private fun search(groups: List<ReaderGroup>, query: String, reader: String? = "me"): LocalSearchMatches<ReaderGroup> =
        LocalSearchMatches.groups(MyGroups.of(groups, reader), query)

    @Test
    fun keeps_my_groups_never_an_invitation_or_a_request() {
        val groups: List<ReaderGroup> = listOf(
            member("member", "Belles lettres"),
            ReaderGroup(id = "admin", name = "Club Bel-Air", admins = me),
            ReaderGroup(id = "invited", name = "Bellevue", invited = me),
            ReaderGroup(id = "requested", name = "Belleville", requested = me),
            ReaderGroup(id = "unknown", name = "Bel ami"),
        )
        val matches: LocalSearchMatches<ReaderGroup> = search(groups, "bel")
        assertEquals(listOf("member", "admin"), matches.items.map { it.id })
        assertEquals(2, matches.totalCount)
    }

    @Test
    fun matches_the_name_whatever_its_case_and_accents_and_only_the_name() {
        val groups: List<ReaderGroup> = listOf(
            member("accent", "Lecteurs de l'Été"),
            member("other", "Polars").copy(description = "Les polars de l'été"),
        )
        assertEquals(listOf("accent"), search(groups, "ete").items.map { it.id })
    }

    @Test
    fun shows_three_of_four_by_name_and_is_capped() {
        val groups: List<ReaderGroup> = listOf("D", "A", "C", "B").map { member(it, "Club $it") }
        val matches: LocalSearchMatches<ReaderGroup> = search(groups, "club")
        assertEquals(listOf("A", "B", "C"), matches.items.map { it.id })
        assertTrue(matches.isCapped)
        assertFalse(search(groups.take(3), "club").isCapped)
    }

    @Test
    fun matches_none_for_a_blank_query_or_without_a_signed_in_reader() {
        val groups: List<ReaderGroup> = listOf(member("a", "Club"))
        assertTrue(search(groups, "").items.isEmpty())
        assertTrue(search(groups, "club", reader = null).items.isEmpty())
    }
}
