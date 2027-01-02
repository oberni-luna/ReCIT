package studio.lunabee.nouveaurecit.data.inventory

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** When the book screen shows « Ajouter à l'inventaire », and when it spins. */
class BookAdditionRuleTest {
    private fun button(
        areCopiesRead: Boolean = true,
        isInventoryRead: Boolean = true,
        ownsCopy: Boolean = false,
        isHeldByOthers: Boolean = false,
        isBeingAdded: Boolean = false,
    ): BookAdditionButton = BookAdditionRule(areCopiesRead, isInventoryRead, ownsCopy, isHeldByOthers, isBeingAdded).button

    @Test
    fun anEditionNobodyHasIsOffered() {
        assertEquals(BookAdditionButton.Offered, button())
    }

    @Test
    fun myCopyOrSomeoneElsesHidesIt() {
        assertEquals(BookAdditionButton.Absent, button(ownsCopy = true))
        assertEquals(BookAdditionButton.Absent, button(isHeldByOthers = true))
    }

    @Test
    fun nothingShowsWhileTheCopiesAreBeingRead() {
        assertEquals(BookAdditionButton.Absent, button(areCopiesRead = false))
        assertEquals(BookAdditionButton.Absent, button(areCopiesRead = false, isBeingAdded = true))
    }

    @Test
    fun nothingShowsBeforeMyInventoryIsRead() {
        assertEquals(BookAdditionButton.Absent, button(isInventoryRead = false))
    }

    @Test
    fun itSpinsWhileTheBookIsAddedAndGoesWithTheCopy() {
        assertEquals(BookAdditionButton.Running, button(isBeingAdded = true))
        assertEquals(BookAdditionButton.Absent, button(ownsCopy = true, isBeingAdded = true))
    }

    @Test
    fun anInventoryNeverSyncedIsNotRead() {
        assertFalse(isInventoryRead())
        assertFalse(isInventoryRead(isFirstSyncRunning = true))
    }

    @Test
    fun anInventorySyncedOnceIsRead() {
        assertTrue(isInventoryRead(hasBeenSynced = true))
    }

    @Test
    fun aFirstSyncLandedButStillRunningIsNotReadYet() {
        assertFalse(isInventoryRead(isFirstSyncRunning = true, hasBeenSynced = true))
    }

    @Test
    fun aFailedSyncCountsAsReadUntilTheNextAttempt() {
        assertTrue(isInventoryRead(hasSyncEnded = true))
        assertFalse(isInventoryRead(isFirstSyncRunning = true, hasSyncEnded = true))
    }

    private fun isInventoryRead(
        isFirstSyncRunning: Boolean = false,
        hasBeenSynced: Boolean = false,
        hasSyncEnded: Boolean = false,
    ): Boolean = BookAdditionRule.isInventoryRead(isFirstSyncRunning, hasBeenSynced, hasSyncEnded)
}
