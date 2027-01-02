package studio.lunabee.nouveaurecit.data.donation

/** A purchase Google Play knows of and that has not been consumed. [token] is what consuming it takes. */
data class DonationPurchase(val productId: String, val token: String, val isPending: Boolean)
