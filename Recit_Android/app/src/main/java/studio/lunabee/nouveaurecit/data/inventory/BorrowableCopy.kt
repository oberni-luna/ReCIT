package studio.lunabee.nouveaurecit.data.inventory

import studio.lunabee.nouveaurecit.data.db.InventoryItemEntity
import studio.lunabee.nouveaurecit.data.model.TransactionType

/**
 * `Edition.borrowableCopy(from:)`: the copy a link to the edition names — of [ownerId]'s copies, the first by id that
 * is to lend and seen by someone else. The store gives them in no order, and there may be several. A copy without a
 * visibility key counts as seen by its owner alone. None while the owner is unknown.
 */
fun List<InventoryItemEntity>.borrowableCopy(ownerId: String?): InventoryItemEntity? = this
    .filter { it.ownerId == ownerId && it.transaction == TransactionType.Lending && it.visibility.isNotEmpty() }
    .minByOrNull(InventoryItemEntity::id)
