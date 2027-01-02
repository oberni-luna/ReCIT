package studio.lunabee.nouveaurecit.data.inventory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.lunabee.nouveaurecit.data.db.InventoryItemEntity
import studio.lunabee.nouveaurecit.data.model.TransactionType
import studio.lunabee.nouveaurecit.data.model.Visibility

/** Port of `BookShareLinkTests`' copies: which one of mine a book's link names. */
class BorrowableCopyTest {
    @Test
    fun a_copy_to_lend_that_others_see_is_named() {
        Visibility.entries.forEach { key ->
            assertEquals(key.raw, "a", listOf(copy("a", visibility = listOf(key))).borrowableCopy("me")?.id)
        }
    }

    @Test
    fun a_copy_that_is_not_to_lend_is_not_named() {
        TransactionType.entries.filter { it != TransactionType.Lending }.forEach { type ->
            assertNull(type.name, listOf(copy("a", transaction = type)).borrowableCopy("me"))
        }
    }

    @Test
    fun a_copy_i_alone_see_is_not_named() {
        assertNull(listOf(copy("a", visibility = emptyList())).borrowableCopy("me"))
    }

    @Test
    fun someone_elses_copy_is_not_named_nor_any_while_i_am_unknown() {
        assertNull(listOf(copy("a", ownerId = "camille")).borrowableCopy("me"))
        assertNull(listOf(copy("a")).borrowableCopy(null))
    }

    @Test
    fun of_several_the_first_by_id_is_named() {
        val copies: List<InventoryItemEntity> = listOf(
            copy("e"),
            copy("a", transaction = TransactionType.Inventorying),
            copy("d"),
            copy("b", ownerId = "camille"),
        )
        assertEquals("d", copies.borrowableCopy("me")?.id)
    }

    private fun copy(
        id: String,
        ownerId: String = "me",
        transaction: TransactionType = TransactionType.Lending,
        visibility: List<Visibility> = listOf(Visibility.Friends),
    ): InventoryItemEntity = itemRow(id, ownerId = ownerId).item.copy(transaction = transaction, visibility = visibility)
}
