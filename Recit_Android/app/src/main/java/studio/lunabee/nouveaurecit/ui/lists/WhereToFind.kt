package studio.lunabee.nouveaurecit.ui.lists

import studio.lunabee.nouveaurecit.data.inventory.WorkCopies
import studio.lunabee.nouveaurecit.data.model.EntityListType

/** What « Où trouver ce livre ? » shows for the selected work. */
data class WhereToFind(
    val workUri: String,
    val title: String,
    val firstAuthor: String?,
    /** `null` until the store has answered for this work. */
    val copies: WorkCopies?,
) {
    companion object {
        /**
         * The section for the selected [row] of a list of [type]: `null` unless the list holds works and one is
         * selected. [copies] may still be those of the book just left: they are then not shown.
         */
        fun of(type: EntityListType?, row: ListElementRowModel?, copies: WorkCopies?): WhereToFind? {
            if (type != EntityListType.Work || row == null) return null
            return WhereToFind(row.uri, row.title, row.firstAuthor, copies?.takeIf { it.workUri == row.uri })
        }
    }
}
