package studio.lunabee.nouveaurecit.ui.search

import studio.lunabee.nouveaurecit.data.SyncStatus
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.groups.ReaderGroup
import studio.lunabee.nouveaurecit.ui.lists.ListRowModel

/** `LocalSearchSections`: the lists, friends and groups one query found, with what their rows say besides. */
data class LocalSearchSections(
    /** The query these matches answer: they come a moment after it was typed. */
    val query: String = "",
    val lists: LocalSearchMatches<ListRowModel> = LocalSearchMatches(),
    val friends: LocalSearchMatches<UserEntity> = LocalSearchMatches(),
    val groups: LocalSearchMatches<ReaderGroup> = LocalSearchMatches(),
    /** How far each friend's first inventory sync has got, by id. */
    val syncProgress: Map<String, SyncStatus.Progress> = emptyMap(),
    val myUserId: String? = null,
) {
    /**
     * These sections when they answer [query], or the same word a few letters shorter or longer: they stay while the
     * next matches are looked for, rather than blink at each letter. `null` once another word was typed.
     */
    fun answering(query: String): LocalSearchSections? =
        takeIf { this.query.isNotEmpty() && (query.startsWith(this.query) || this.query.startsWith(query)) }
}
