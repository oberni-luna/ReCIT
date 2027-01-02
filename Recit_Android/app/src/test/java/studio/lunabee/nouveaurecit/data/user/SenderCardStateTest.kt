package studio.lunabee.nouveaurecit.data.user

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.lunabee.nouveaurecit.data.model.UserRelation

/** Port of `SenderCardStateTests`: what the « Partagé par » card says, and when there is none. */
class SenderCardStateTest {
    @Test
    fun the_card_says_where_i_stand_with_the_sender() {
        mapOf(
            UserRelation.None to SenderCardState.CanBeAdded,
            UserRelation.RequestReceived to SenderCardState.CanBeAdded,
            UserRelation.RequestSent to SenderCardState.RequestSent,
            UserRelation.Friend to SenderCardState.Friend,
        ).forEach { (relation, expected) -> assertEquals(relation.name, expected, state(relation)) }
    }

    @Test
    fun no_card_before_my_relations_have_landed() {
        UserRelation.entries.forEach { assertNull(it.name, state(it, relationsAreSynced = false)) }
    }

    @Test
    fun no_card_for_my_own_link() {
        UserRelation.entries.forEach { assertNull(it.name, state(it, senderId = "me")) }
    }

    @Test
    fun no_card_while_i_am_unknown() {
        assertNull(state(UserRelation.None, myUserId = null))
    }

    private fun state(
        relation: UserRelation,
        senderId: String = "sender",
        myUserId: String? = "me",
        relationsAreSynced: Boolean = true,
    ): SenderCardState? = SenderCardState.of(senderId, myUserId, relation, relationsAreSynced)
}
