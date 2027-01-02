package studio.lunabee.nouveaurecit.data.donation

import kotlinx.coroutines.flow.Flow

/** The shop donations are made through. A shop that cannot be reached sells nothing. */
interface DonationStore {
    val updates: Flow<DonationUpdate>

    /** The price of each of [productIds] the shop sells, by product. */
    suspend fun prices(productIds: List<String>): Map<String, DonationPrice>

    /** The purchases not consumed yet, or null when the shop could not be asked. */
    suspend fun purchases(): List<DonationPurchase>?

    /** Gets the purchase sheet of [productId] ready, or null when the shop cannot be reached or does not sell it. */
    suspend fun preparePurchase(productId: String): PurchaseSheet?

    /** Closes a purchase made, so that the product can be bought again and the shop does not refund it. */
    suspend fun consume(purchase: DonationPurchase)
}
