package studio.lunabee.nouveaurecit.data.donation

/** `DonationOutcome`: how a press on « Donner » ended. */
enum class DonationOutcome {
    /** Google Play took the donation. */
    Thanked,

    /**
     * It waits on someone or something else — a parent, a payment in cash. Google Play will say when it is made.
     * Also the answer when Google Play's sheet failed and Google Play cannot be asked whether it took the donation.
     */
    Pending,

    /** The person backed out of Google Play's own sheet. */
    Cancelled,

    /** Anything else, once Google Play holds no purchase of this tier, or when its sheet could not be got ready. */
    Failed,
}
