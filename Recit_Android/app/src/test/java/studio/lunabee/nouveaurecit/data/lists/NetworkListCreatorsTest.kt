package studio.lunabee.nouveaurecit.data.lists

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import studio.lunabee.nouveaurecit.data.groups.GroupMembership
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup

/** `NetworkListsTests`: my friends and my groups' members, each asked about once, fifty per request, never me. */
class NetworkListCreatorsTest {
    private fun member(id: String): GroupMembership = GroupMembership(user = id, invitor = null, timestamp = 0.0)

    @Test
    fun friends_and_members_together_make_three_requests_each_reader_once() {
        val friends: List<String> = (1..80).map { "reader$it" }
        val group: ReaderGroup = ReaderGroup(
            id = "g1",
            name = "Polars",
            admins = listOf(member("me")),
            // reader71…reader80 are friends too.
            members = (71..120).map { member("reader$it") },
        )
        val batches: List<Set<String>> = ListCreatorBatches.of(NetworkListCreators.of(friends, listOf(group), "me"))
        assertEquals(listOf(50, 50, 20), batches.map { it.size })
        assertEquals((1..120).map { "reader$it" }.toSet(), batches.flatten().toSet())
        assertFalse(batches.flatten().contains("me"))
    }

    @Test
    fun without_groups_only_friends_are_asked_about() {
        assertEquals(listOf("lea", "ines"), NetworkListCreators.of(listOf("lea", "ines"), emptyList(), "me"))
    }
}
