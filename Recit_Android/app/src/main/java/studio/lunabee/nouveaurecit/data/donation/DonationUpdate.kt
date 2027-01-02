package studio.lunabee.nouveaurecit.data.donation

/** What Google Play says on its own: how its purchase sheet ended, or a pending purchase made at last. */
sealed interface DonationUpdate {
    data class Purchases(val purchases: List<DonationPurchase>) : DonationUpdate

    data object Cancelled : DonationUpdate

    data object Failed : DonationUpdate
}
