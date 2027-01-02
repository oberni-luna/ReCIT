package studio.lunabee.nouveaurecit.ui.network

import org.junit.Assert.assertEquals
import org.junit.Test

/** `UserProfileTabTests`. */
class UserProfileTabTest {
    @Test
    fun a_friends_profile_has_the_transactions_between_lists_and_presentation() {
        assertEquals(
            listOf(UserProfileTab.Inventory, UserProfileTab.Lists, UserProfileTab.Transactions, UserProfileTab.Presentation),
            UserProfileTab.pages(isMine = false),
        )
    }

    @Test
    fun mine_has_none() {
        assertEquals(
            listOf(UserProfileTab.Inventory, UserProfileTab.Lists, UserProfileTab.Presentation),
            UserProfileTab.pages(isMine = true),
        )
    }
}
