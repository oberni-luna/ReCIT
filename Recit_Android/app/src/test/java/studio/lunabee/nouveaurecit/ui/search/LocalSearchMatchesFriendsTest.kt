package studio.lunabee.nouveaurecit.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.model.UserRelation

/** `LocalSearchMatchesFriendsTests`: my friends only, by username. */
class LocalSearchMatchesFriendsTest {
    private fun user(id: String, username: String, relation: UserRelation = UserRelation.Friend): UserEntity =
        UserEntity(id = id, username = username, relation = relation)

    private fun ids(matches: LocalSearchMatches<UserEntity>): List<String> = matches.items.map { it.id }

    @Test
    fun keeps_friends_only_never_a_pending_invitation_or_another_reader() {
        val users: List<UserEntity> = listOf(
            user("friend", "bella"),
            user("sent", "belle", UserRelation.RequestSent),
            user("received", "belinda", UserRelation.RequestReceived),
            user("stranger", "isabel", UserRelation.None),
        )
        val matches: LocalSearchMatches<UserEntity> = LocalSearchMatches.friends(users, "bel")
        assertEquals(listOf("friend"), ids(matches))
        assertEquals(1, matches.totalCount)
    }

    @Test
    fun matches_the_username_whatever_its_case_and_accents() {
        val users: List<UserEntity> = listOf(user("helene", "Hélène"), user("marc", "marc"))
        assertEquals(listOf("helene"), ids(LocalSearchMatches.friends(users, "HELE")))
    }

    @Test
    fun sorts_friends_by_username() {
        val users: List<UserEntity> = listOf(user("zoe", "Zoé"), user("anna", "anna"), user("emile", "Émile"))
        assertEquals(listOf("emile", "zoe"), ids(LocalSearchMatches.friends(users, "e")))
    }

    @Test
    fun shows_three_of_four_and_all_of_them_without_a_limit() {
        val users: List<UserEntity> = listOf(user("d", "dabel"), user("a", "abel"), user("c", "cabel"), user("b", "babel"))
        val matches: LocalSearchMatches<UserEntity> = LocalSearchMatches.friends(users, "bel")
        assertEquals(listOf("a", "b", "c"), ids(matches))
        assertTrue(matches.isCapped)
        assertEquals(listOf("a", "b", "c", "d"), ids(LocalSearchMatches.friends(users, "bel", InventorySearchRanking.NO_LIMIT)))
    }

    @Test
    fun exactly_three_are_not_capped() {
        val users: List<UserEntity> = listOf(user("a", "abel"), user("b", "babel"), user("c", "cabel"))
        assertFalse(LocalSearchMatches.friends(users, "bel").isCapped)
    }

    @Test
    fun a_blank_query_matches_no_friend() {
        assertEquals(LocalSearchMatches<UserEntity>(), LocalSearchMatches.friends(listOf(user("a", "abel")), " "))
    }
}
