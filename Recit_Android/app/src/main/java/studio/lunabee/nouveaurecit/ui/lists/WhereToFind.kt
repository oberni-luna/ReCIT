package studio.lunabee.nouveaurecit.ui.lists

import studio.lunabee.nouveaurecit.data.inventory.WorkCopies

/** What « Où trouver ce livre ? » shows for the selected work. */
data class WhereToFind(
    val workUri: String,
    val title: String,
    val firstAuthor: String?,
    /** `null` until the store has answered for this work. */
    val copies: WorkCopies?,
)
