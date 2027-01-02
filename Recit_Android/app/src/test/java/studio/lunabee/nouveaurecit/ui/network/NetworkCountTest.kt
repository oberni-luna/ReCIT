package studio.lunabee.nouveaurecit.ui.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.EntityListEntity
import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.data.groups.group
import studio.lunabee.nouveaurecit.data.model.UserRelation

/** `NetworkCountTests`. Which figure stands for my own books, before and after the sync, is `ProfileItemCountTest`'s. */
class NetworkCountTest {
    private fun reader(id: String, itemCount: Int = 0, relation: UserRelation = UserRelation.None): UserEntity =
        UserEntity(id = id, username = id, itemCount = itemCount, relation = relation)

    private fun list(id: String, creator: String): ListWithElements =
        ListWithElements(EntityListEntity(id = id, name = id, creatorId = creator), emptyList())

    private fun count(
        myBooks: Int = 0,
        users: List<UserEntity> = emptyList(),
        groups: List<ReaderGroup> = emptyList(),
        lists: List<ListWithElements> = emptyList(),
    ): NetworkCount = NetworkCount.of(myBooks, users, groups, lists, myUserId = "me")

    @Test
    fun aFriendInTwoOfMyGroupsCountsOnce() {
        val count: NetworkCount = count(
            myBooks = 5,
            users = listOf(reader("lea", itemCount = 100, relation = UserRelation.Friend)),
            groups = listOf(
                group(id = "g1", admins = listOf("me"), members = listOf("lea")),
                group(id = "g2", admins = emptyList(), members = listOf("me", "lea")),
            ),
        )
        assertEquals(105, count.books)
    }

    @Test
    fun iAmLeftOutOfTheMembersAndMyLocalCountStandsForMe() {
        val count: NetworkCount = count(
            myBooks = 7,
            users = listOf(reader("me", itemCount = 999), reader("zoe", itemCount = 20)),
            groups = listOf(group(admins = listOf("me"), members = listOf("zoe"))),
        )
        assertEquals(27, count.books)
    }

    @Test
    fun aMemberWithoutACountAddsNothing() {
        val count: NetworkCount = count(
            myBooks = 3,
            users = listOf(reader("sam")),
            groups = listOf(group(admins = listOf("me"), members = listOf("sam", "ghost"))),
        )
        assertEquals(3, count.books)
    }

    @Test
    fun readersOutsideMyNetworkAreLeftOut() {
        val count: NetworkCount = count(
            myBooks = 3,
            users = listOf(reader("stranger", itemCount = 50), reader("asked", itemCount = 30, relation = UserRelation.RequestSent)),
            groups = listOf(group(admins = listOf("me"))),
        )
        assertEquals(3, count.books)
    }

    @Test
    fun myListsAndMyNetworksCountNotAStrangers() {
        val count: NetworkCount = count(
            users = listOf(reader("lea", relation = UserRelation.Friend), reader("zoe")),
            groups = listOf(group(admins = listOf("me"), members = listOf("zoe"))),
            lists = listOf(list("mine", "me"), list("lea", "lea"), list("zoe", "zoe"), list("stranger", "stranger")),
        )
        assertEquals(3, count.lists)
    }

    @Test
    fun neitherABookNorAListIsEmpty() {
        assertTrue(count(users = listOf(reader("lea", relation = UserRelation.Friend))).isEmpty)
        assertFalse(count(myBooks = 1).isEmpty)
        assertFalse(count(lists = listOf(list("mine", "me"))).isEmpty)
    }
}
