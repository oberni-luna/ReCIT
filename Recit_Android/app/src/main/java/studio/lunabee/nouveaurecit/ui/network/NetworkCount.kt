package studio.lunabee.nouveaurecit.ui.network

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.data.model.UserRelation
import studio.lunabee.nouveaurecit.ui.lists.ListsTabSections

/**
 * `NetworkCount`: how many books and lists my network holds, mine included — what Réseau says under its title.
 *
 * The books of my friends and of my groups' members are not all in the store, their snapshot count is: each of them
 * adds their `itemCount`, once, however many groups we share. The lists are those the Listes tab shows, mine and
 * « Dans mon réseau ».
 */
data class NetworkCount(val books: Int, val lists: Int) {
    /** No book and no list: nothing to say. */
    val isEmpty: Boolean get() = books == 0 && lists == 0

    /** « 1 236 livres • 17 listes ». */
    @Composable
    fun label(): String = stringResource(
        R.string.network_count,
        pluralStringResource(R.plurals.network_count_books, books, books),
        pluralStringResource(R.plurals.network_count_lists, lists, lists),
    )

    companion object {
        /**
         * @param myBooks My own books, counted by the caller.
         * @param users Every reader the store holds. Those neither friends nor members of one of [groups] are left
         * out, and so am I.
         * @param groups The groups I belong to (`MyGroups.mine`).
         * @param lists Every list the store holds.
         */
        fun of(
            myBooks: Int,
            users: List<UserEntity>,
            groups: List<ReaderGroup>,
            lists: List<ListWithElements>,
            myUserId: String?,
        ): NetworkCount {
            val others: List<UserEntity> = users.filter { it.id != myUserId }
            val friends: List<UserEntity> = others.filter { it.relation == UserRelation.Friend }
            val members: Set<String> = groups.flatMap { it.memberIds }.toSet()
            val sections: ListsTabSections = ListsTabSections.of(lists, myUserId, friends, groups)
            return NetworkCount(
                books = myBooks + others.filter { it.relation == UserRelation.Friend || it.id in members }.sumOf { it.itemCount },
                lists = sections.mine.size + sections.network.size,
            )
        }
    }
}
