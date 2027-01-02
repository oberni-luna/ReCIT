package studio.lunabee.nouveaurecit.data.inventory

import studio.lunabee.nouveaurecit.data.db.InventoryItemEntity
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.model.TransactionType

/** A copy as the store reads it. A `null` [ownerName] is an owner the store does not hold. */
internal fun itemRow(
    id: String = "item",
    ownerId: String = "anne",
    ownerName: String? = ownerId,
    editionUri: String = "isbn:1",
): ItemRow = ItemRow(
    item = InventoryItemEntity(
        id = id,
        rev = "1",
        editionUri = editionUri,
        transaction = TransactionType.Lending,
        visibility = emptyList(),
        ownerId = ownerId,
        created = 0.0,
    ),
    edition = null,
    owner = ownerName?.let { UserEntity(id = ownerId, username = it) },
)
