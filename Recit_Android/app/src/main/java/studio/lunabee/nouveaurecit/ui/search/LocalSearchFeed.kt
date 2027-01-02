package studio.lunabee.nouveaurecit.ui.search

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.data.model.UserRelation
import studio.lunabee.nouveaurecit.ui.lists.ListRowFeed
import studio.lunabee.nouveaurecit.ui.lists.ListsPresentation
import studio.lunabee.nouveaurecit.ui.lists.ListsTabSections

/**
 * `LocalSearchSectionsReader`: the lists, friends and groups [query] finds on the phone, at most [limit] of each,
 * kept up with the store. One reading for Recherche's sections and for their « Tout voir », so the two never
 * disagree. The matching runs off the main thread; the covers stay on [scope], [ListRowFeed] not being thread-safe.
 * My groups' lists stay out, as on iOS: Recherche shows mine and my friends'.
 */
class LocalSearchFeed(container: AppContainer, scope: CoroutineScope, query: Flow<String>, limit: Int) {
    private val matches: SharedFlow<Matches> = combine(
        combine(
            container.lists.observeAllLists(),
            container.users.myUserId,
            container.users.observeByRelation(UserRelation.Friend),
        ) { lists, myUserId, friends -> ListsTabSections.of(lists, myUserId, friends) to friends },
        container.groups.myGroups,
        query,
    ) { (lists, friends), myGroups, text ->
        Matches(
            query = text,
            lists = LocalSearchMatches.lists(lists, text, limit),
            friends = LocalSearchMatches.friends(friends, text, limit),
            groups = LocalSearchMatches.groups(myGroups, text, limit),
        )
    }
        .flowOn(Dispatchers.Default)
        .shareIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), replay = 1)

    val sections: StateFlow<LocalSearchSections> = combine(
        matches,
        ListRowFeed(container.entities, scope).images(matches.map { found -> found.lists.items.map(ListSearchMatch::list) }),
        container.syncStatus.firstSyncProgress,
        container.users.myUserId,
    ) { found, images, progress, myUserId ->
        LocalSearchSections(
            query = found.query,
            lists = found.lists.map { ListsPresentation.row(it.list, images, it.owner) },
            friends = found.friends,
            groups = found.groups,
            syncProgress = progress,
            myUserId = myUserId,
        )
    }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), LocalSearchSections())

    private data class Matches(
        val query: String,
        val lists: LocalSearchMatches<ListSearchMatch>,
        val friends: LocalSearchMatches<UserEntity>,
        val groups: LocalSearchMatches<ReaderGroup>,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS: Long = 5_000
    }
}
