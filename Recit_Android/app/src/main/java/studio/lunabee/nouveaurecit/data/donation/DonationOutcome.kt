package studio.lunabee.nouveaurecit.data.donation

/** `DonationOutcome`: how a press on « Donner » ended. */
enum class DonationOutcome {
    /** Google Play took the donation. */
    Thanked,

    /** It waits on someone or something else — a parent, a payment in cash. Google Play will say when it is made. */
    Pending,

    /** The person backed out of Google Play's own sheet. */
    Cancelled,

    /** Anything else. Nothing was taken. */
    Failed,
}
