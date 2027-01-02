package studio.lunabee.nouveaurecit.ui.search

import java.text.Collator
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.MyGroups
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.data.model.Merges
import studio.lunabee.nouveaurecit.data.model.UserRelation
import studio.lunabee.nouveaurecit.ui.lists.ListsTabSections

/**
 * `LocalSearchMatches` (iOS feature 0098): what one section of Recherche draws from the phone's own store —
 * [items], capped — and how many matches there were before the cap.
 */
data class LocalSearchMatches<out T>(val items: List<T> = emptyList(), val totalCount: Int = 0) {
    /** Whether the cap hid at least one match: the section then offers « Tout voir ». */
    val isCapped: Boolean get() = totalCount > items.size

    fun <R> map(transform: (T) -> R): LocalSearchMatches<R> = LocalSearchMatches(items.map(transform), totalCount)

    companion object {
        /**
         * What [find] returns for [query], in its order, capped at [limit]. [find] is handed the query folded
         * ([Merges.fold]); a blank one matches nothing rather than everything.
         */
        fun <T> matching(query: String, limit: Int, find: (String) -> List<T>): LocalSearchMatches<T> {
            val folded: String = Merges.fold(query)
            if (folded.isEmpty()) return LocalSearchMatches()
            val matches: List<T> = find(folded)
            return LocalSearchMatches(matches.take(limit.coerceAtLeast(0)), matches.size)
        }

        /** The lists whose name holds [query]: mine by name, then my friends', the most recently changed first. */
        fun lists(
            sections: ListsTabSections,
            query: String,
            limit: Int = InventorySearchRanking.DISPLAY_LIMIT,
        ): LocalSearchMatches<ListSearchMatch> = matching(query, limit) { text ->
            val kept: ListsTabSections = sections.matching(text)
            kept.mine.map { ListSearchMatch(it, owner = null) } + kept.network.map { ListSearchMatch(it.list, it.owner) }
        }

        /** My friends among [users] whose username holds [query], by username. */
        fun friends(
            users: List<UserEntity>,
            query: String,
            limit: Int = InventorySearchRanking.DISPLAY_LIMIT,
        ): LocalSearchMatches<UserEntity> = matching(query, limit) { text ->
            users
                .filter { it.relation == UserRelation.Friend && Merges.fold(it.username).contains(text) }
                .sortedWith(compareBy<UserEntity, String>(Collator.getInstance()) { it.username }.thenBy { it.id })
        }

        /** The groups I belong to whose name holds [query], by name. */
        fun groups(
            myGroups: MyGroups,
            query: String,
            limit: Int = InventorySearchRanking.DISPLAY_LIMIT,
        ): LocalSearchMatches<ReaderGroup> = matching(query, limit) { text ->
            myGroups.mine.filter { Merges.fold(it.name).contains(text) }
        }
    }
}
