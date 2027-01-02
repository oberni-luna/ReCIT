package studio.lunabee.nouveaurecit.ui.support

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import studio.lunabee.nouveaurecit.data.donation.DonationOutcome
import studio.lunabee.nouveaurecit.data.donation.DonationTier

class SupportSheetStateTest {
    @Test
    fun theSheetOpensOnTheFormAndTheMiddleAmount() {
        val state: SupportSheetState = SupportSheetState()

        assertEquals(DonationTier.Paperback, state.selection)
        assertNull(state.closing)
    }

    @Test
    fun aDonationMadeOrPendingTakesTheFormsPlace() {
        assertEquals(SupportClosing.Thanked, SupportSheetState(outcome = DonationOutcome.Thanked).closing)
        assertEquals(SupportClosing.Pending, SupportSheetState(outcome = DonationOutcome.Pending).closing)
    }

    @Test
    fun backingOutSaysNothingAndAFailureSaysSoOverTheForm() {
        val cancelled: SupportSheetState = SupportSheetState(outcome = DonationOutcome.Cancelled)
        val failed: SupportSheetState = SupportSheetState(outcome = DonationOutcome.Failed)

        assertNull(cancelled.closing)
        assertEquals(false, cancelled.hasFailed)
        assertNull(failed.closing)
        assertEquals(true, failed.hasFailed)
    }
}
