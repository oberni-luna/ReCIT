package studio.lunabee.nouveaurecit.ui.lists

import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup

/**
 * `ListsTabSections`: what the Lists tab shows, from every list the store holds — « Mes listes », by name,
 * then « Dans mon réseau », my friends' lists and those of my groups' members, mixed, the most recently changed
 * first (a list never changed counts from the day it was made).
 *
 * A friend is one of [of]'s `friends`, read from the `.friend` relations, and their lists show them even when we
 * share a group; a member's show the group (`networkOwner`). A stranger whose profile I opened, or a member of a
 * group I left, has lists in the store too, and they stay out. [matching] keeps the lists whose name holds the
 * text, in both sections.
 */
data class ListsTabSections(
    val mine: List<ListWithElements>,
    val network: List<NetworkListEntry>,
) {
    val isEmpty: Boolean get() = mine.isEmpty() && network.isEmpty()

    /** Both sections' lists, mine first — the ones whose covers the tab needs. */
    val lists: List<ListWithElements> get() = mine + network.map { it.list }

    fun matching(query: String): ListsTabSections {
        val matches: (String) -> Boolean = ListsPresentation.nameMatcher(query)
        return ListsTabSections(
            mine = mine.filter { matches(it.list.name) },
            network = network.filter { matches(it.list.list.name) },
        )
    }

    companion object {
        /** @param groups The groups I belong to (`MyGroups.mine`). */
        fun of(
            lists: List<ListWithElements>,
            myUserId: String?,
            friends: List<UserEntity>,
            groups: List<ReaderGroup> = emptyList(),
        ): ListsTabSections {
            val friendsById: Map<String, UserEntity> = friends.associateBy { it.id }
            return ListsTabSections(
                mine = ListsPresentation.filter(lists.filter { it.list.isCreatedByMe(myUserId) }, query = ""),
                network = lists
                    .mapNotNull { entry ->
                        entry.list.networkOwner(myUserId, friendsById, groups)?.let { NetworkListEntry(entry, it) }
                    }
                    .sortedByDescending { it.list.list.lastChanged },
            )
        }
    }
}
