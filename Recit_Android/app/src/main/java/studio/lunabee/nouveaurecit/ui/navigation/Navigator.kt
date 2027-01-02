package studio.lunabee.nouveaurecit.ui.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey

/**
 * What a screen is handed to move: the `path: Binding<NavigationPath>` threaded through every iOS
 * detail view. It acts on the back stack of the tab the screen lives in.
 */
class Navigator(private val backStack: NavBackStack<NavKey>) {
    fun push(destination: Destination) {
        backStack.add(destination)
    }

    fun pop() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }

    /** Takes [destination] out of the stack, wherever it stands but at the root: what was pushed over it stays on screen. */
    fun remove(destination: Destination) {
        val index: Int = backStack.lastIndexOf(destination)
        if (index > 0) backStack.removeAt(index)
    }

    fun popToRoot() {
        while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
    }
}
