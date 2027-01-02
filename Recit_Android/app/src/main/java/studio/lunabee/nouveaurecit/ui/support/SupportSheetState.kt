package studio.lunabee.nouveaurecit.ui.support

import studio.lunabee.nouveaurecit.data.donation.DonationOutcome
import studio.lunabee.nouveaurecit.data.donation.DonationTier

/** The donation sheet while it is open: the amount chosen, and how the last press on « Donner » ended. */
data class SupportSheetState(
    val selection: DonationTier = DonationTier.Preselected,
    val isDonating: Boolean = false,
    val outcome: DonationOutcome? = null,
) {
    val hasFailed: Boolean get() = outcome == DonationOutcome.Failed

    /** What takes the form's place, if anything does. */
    val closing: SupportClosing?
        get() = when (outcome) {
            DonationOutcome.Thanked -> SupportClosing.Thanked
            DonationOutcome.Pending -> SupportClosing.Pending
            DonationOutcome.Cancelled, DonationOutcome.Failed, null -> null
        }
}
