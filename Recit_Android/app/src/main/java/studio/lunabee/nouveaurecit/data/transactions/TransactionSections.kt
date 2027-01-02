package studio.lunabee.nouveaurecit.data.transactions

import studio.lunabee.nouveaurecit.data.db.TransactionRow

/**
 * `TransactionSections.swift`: the Échanges under way and those that are over, each by its last action, the
 * newest first — all of mine, or only those with [userId], whichever of us owns the copy.
 */
class TransactionSections(rows: List<TransactionRow>, userId: String? = null) {
    private val kept: List<TransactionRow> = rows
        .filter { userId == null || userId == it.transaction.ownerId || userId == it.transaction.requesterId }
        .sortedByDescending { it.transaction.lastActionAt }

    val current: List<TransactionRow> = kept.filter { it.transaction.isCurrent }
    val finished: List<TransactionRow> = kept.filterNot { it.transaction.isCurrent }

    val count: Int get() = kept.size
    val isEmpty: Boolean get() = kept.isEmpty()

    /** Whether one of them waits to be read on my side. */
    fun hasUnread(myUserId: String?): Boolean = kept.any { !it.transaction.isRead(myUserId) }
}
