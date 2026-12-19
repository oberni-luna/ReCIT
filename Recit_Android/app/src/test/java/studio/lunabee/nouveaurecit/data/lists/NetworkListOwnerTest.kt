package studio.lunabee.nouveaurecit.data.lists

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.EntityListEntity
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.GroupMembership
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.data.model.UserRelation

/** `EntityListGroupTests`: the friend who made a list, else the first group I share with its maker, by name. */
class NetworkListOwnerTest {
    private val lea: UserEntity = UserEntity(id = "lea", username = "Léa", relation = UserRelation.Friend)
    private val friendsById: Map<String, UserEntity> = mapOf(lea.id to lea)

    private fun member(id: String): GroupMembership = GroupMembership(user = id, invitor = null, timestamp = 0.0)

    private val polars: ReaderGroup = ReaderGroup(
        id = "g1",
        name = "Polars",
        admins = listOf(member("me")),
        members = listOf(member("lea"), member("sam")),
    )
    private val bibliotheque: ReaderGroup = ReaderGroup(
        id = "g2",
        name = "Bibliothèque",
        admins = listOf(member("sam")),
        members = listOf(member("me")),
    )
    private val invitedOnly: ReaderGroup = ReaderGroup(
        id = "g3",
        name = "Atelier",
        members = listOf(member("me")),
        invited = listOf(member("sam"), member("zoe")),
    )
    private val groups: List<ReaderGroup> = listOf(polars, bibliotheque, invitedOnly)

    private fun owner(creator: String?): NetworkListOwner? =
        EntityListEntity(id = "list", name = "Liste", creatorId = creator).networkOwner("me", friendsById, groups)

    @Test
    fun a_friends_list_shows_the_friend_even_when_we_share_a_group() {
        assertEquals(NetworkListOwner.Friend(lea), owner("lea"))
        assertEquals("Léa", owner("lea")?.name)
    }

    @Test
    fun a_members_list_shows_the_first_shared_group_by_name() {
        assertEquals(NetworkListOwner.Group(bibliotheque), owner("sam"))
        assertEquals("Bibliothèque", owner("sam")?.name)
    }

    @Test
    fun my_own_list_has_no_owner() {
        assertNull(owner("me"))
        assertNull(owner(null))
    }

    @Test
    fun a_strangers_list_has_no_owner() {
        assertNull(owner("stranger"))
    }

    @Test
    fun someone_only_invited_to_a_group_is_not_shared_through_it() {
        assertNull(owner("zoe"))
    }
}
