package studio.lunabee.nouveaurecit.data.donation

import android.app.Activity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/**
 * A shop selling [sold], whose purchase sheet is ready once [preparation] is complete and ends as [ending] says.
 * It cannot be asked what it holds while [unconsumed] is null. Nothing is ever bought.
 */
class FakeDonationStore(
    sold: List<DonationTier> = DonationTier.entries,
    private val ending: DonationUpdate? = null,
    private val opensSheet: Boolean = true,
    private val preparation: CompletableDeferred<Unit> = CompletableDeferred(Unit),
    var unconsumed: List<DonationPurchase>? = emptyList(),
) : DonationStore {
    private val channel: Channel<DonationUpdate> = Channel(Channel.UNLIMITED)
    private val sold: Set<String> = sold.map { it.productId }.toSet()
    val consumed: MutableList<String> = mutableListOf()
    val openedOver: MutableList<Activity> = mutableListOf()
    var priceRequests: Int = 0
        private set

    override val updates: Flow<DonationUpdate> = channel.receiveAsFlow()

    override suspend fun prices(productIds: List<String>): Map<String, DonationPrice> {
        priceRequests += 1
        return productIds.filter { it in sold }.associateWith { DonationPrice(5_000_000, "EUR") }
    }

    override suspend fun purchases(): List<DonationPurchase>? = unconsumed

    override suspend fun preparePurchase(productId: String): PurchaseSheet? {
        preparation.await()
        if (productId !in sold) return null
        return PurchaseSheet { activity: Activity ->
            openedOver += activity
            ending?.let(::send)
            opensSheet
        }
    }

    override suspend fun consume(purchase: DonationPurchase) {
        consumed += purchase.token
        unconsumed = unconsumed?.minus(purchase)
    }

    fun send(update: DonationUpdate) {
        channel.trySend(update)
    }
}
