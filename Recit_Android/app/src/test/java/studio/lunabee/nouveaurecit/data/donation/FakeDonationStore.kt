package studio.lunabee.nouveaurecit.data.donation

import android.app.Activity
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** A shop selling [sold], whose purchase sheet ends as [ending] says. Nothing is ever bought. */
class FakeDonationStore(
    sold: List<DonationTier> = DonationTier.entries,
    private val ending: DonationUpdate? = null,
    private val opensSheet: Boolean = true,
    var unconsumed: List<DonationPurchase> = emptyList(),
) : DonationStore {
    private val channel: Channel<DonationUpdate> = Channel(Channel.UNLIMITED)
    private val sold: Set<String> = sold.map { it.productId }.toSet()
    val consumed: MutableList<String> = mutableListOf()
    var priceRequests: Int = 0
        private set

    override val updates: Flow<DonationUpdate> = channel.receiveAsFlow()

    override suspend fun prices(productIds: List<String>): Map<String, DonationPrice> {
        priceRequests += 1
        return productIds.filter { it in sold }.associateWith { DonationPrice(5_000_000, "EUR") }
    }

    override suspend fun purchases(): List<DonationPurchase> = unconsumed

    override suspend fun launchPurchase(activity: Activity, productId: String): Boolean {
        ending?.let(::send)
        return opensSheet
    }

    override suspend fun consume(purchase: DonationPurchase) {
        consumed += purchase.token
        unconsumed = unconsumed - purchase
    }

    fun send(update: DonationUpdate) {
        channel.trySend(update)
    }
}
