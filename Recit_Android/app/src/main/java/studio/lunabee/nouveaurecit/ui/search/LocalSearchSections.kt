package studio.lunabee.nouveaurecit.ui.search

import studio.lunabee.nouveaurecit.data.SyncStatus
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.ui.lists.ListRowModel

/** `LocalSearchSections`: the lists, friends and groups one query found, with what their rows say besides. */
data class LocalSearchSections(
    val lists: LocalSearchMatches<ListRowModel> = LocalSearchMatches(),
    val friends: LocalSearchMatches<UserEntity> = LocalSearchMatches(),
    val groups: LocalSearchMatches<ReaderGroup> = LocalSearchMatches(),
    /** How far each friend's first inventory sync has got, by id. */
    val syncProgress: Map<String, SyncStatus.Progress> = emptyMap(),
    val myUserId: String? = null,
)
