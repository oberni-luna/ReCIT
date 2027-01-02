package studio.lunabee.nouveaurecit.data.donation

import android.app.Activity
import kotlinx.coroutines.flow.Flow

/** The shop donations are made through. A shop that cannot be reached sells nothing and holds no purchase. */
interface DonationStore {
    val updates: Flow<DonationUpdate>

    /** The price of each of [productIds] the shop sells, by product. */
    suspend fun prices(productIds: List<String>): Map<String, DonationPrice>

    suspend fun purchases(): List<DonationPurchase>

    /** Opens the shop's purchase sheet over [activity]; how it ends comes through [updates]. False if it did not open. */
    suspend fun launchPurchase(activity: Activity, productId: String): Boolean

    /** Closes a purchase made, so that the product can be bought again and the shop does not refund it. */
    suspend fun consume(purchase: DonationPurchase)
}
