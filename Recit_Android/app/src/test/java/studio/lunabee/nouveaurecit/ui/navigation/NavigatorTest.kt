package studio.lunabee.nouveaurecit.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

/** Which screen leaves the stack when one closes by itself, as a deleted group does. */
class NavigatorTest {
    private val root: Destination = Destination.Author("wd:Q1")
    private val group: Destination = Destination.Group("group")
    private val profile: Destination = Destination.User("member")

    @Test
    fun theScreenOnTopIsRemoved() {
        val stack: NavBackStack<NavKey> = NavBackStack(root, group)
        Navigator(stack).remove(group)
        assertEquals(listOf<NavKey>(root), stack.toList())
    }

    @Test
    fun whatWasPushedOverItStays() {
        val stack: NavBackStack<NavKey> = NavBackStack(root, group, profile)
        Navigator(stack).remove(group)
        assertEquals(listOf<NavKey>(root, profile), stack.toList())
    }

    @Test
    fun theRootStays() {
        val stack: NavBackStack<NavKey> = NavBackStack(group)
        Navigator(stack).remove(group)
        assertEquals(listOf<NavKey>(group), stack.toList())
    }
}
