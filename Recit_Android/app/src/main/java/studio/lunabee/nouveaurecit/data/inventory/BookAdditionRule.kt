package studio.lunabee.nouveaurecit.data.inventory

/** « Ajouter à l'inventaire » on the book screen: not there, waiting for a tap, or spinning. */
enum class BookAdditionButton { Absent, Offered, Running }

/**
 * `BookAdditionRule` and the book screen's own condition on iOS: whether « Ajouter à l'inventaire » shows,
 * for an edition neither I nor anyone in the store has. A friend's copy of another edition does not count.
 *
 * A missing copy says nothing until the store has answered for this very edition ([areCopiesRead]) and my
 * inventory has been synced once ([isInventoryRead]).
 */
data class BookAdditionRule(
    val areCopiesRead: Boolean,
    val isInventoryRead: Boolean,
    val ownsCopy: Boolean,
    val isHeldByOthers: Boolean,
    val isBeingAdded: Boolean,
) {
    val button: BookAdditionButton
        get() = when {
            !areCopiesRead || ownsCopy || isHeldByOthers -> BookAdditionButton.Absent
            isBeingAdded -> BookAdditionButton.Running
            isInventoryRead -> BookAdditionButton.Offered
            else -> BookAdditionButton.Absent
        }

    companion object {
        /**
         * Whether the store can tell that I lack a book: a sync of my inventory has landed
         * ([hasBeenSynced]), or ended without landing ([hasSyncEnded]), and no first sync is running.
         */
        fun isInventoryRead(isFirstSyncRunning: Boolean, hasBeenSynced: Boolean, hasSyncEnded: Boolean): Boolean =
            !isFirstSyncRunning && (hasBeenSynced || hasSyncEnded)
    }
}
