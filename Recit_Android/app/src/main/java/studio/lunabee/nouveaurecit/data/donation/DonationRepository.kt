package studio.lunabee.nouveaurecit.data.donation

import android.app.Activity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * `DonationModel`: donations to Ex-libris — the three prices, the purchase, and the purchases to consume.
 *
 * App-scoped, because a purchase can be made while no donation sheet is open: a pending one approved hours
 * later, or one the app was killed in the middle of. Google Play refunds a purchase left unconsumed three days,
 * hence [start], at each launch.
 */
class DonationRepository(
    private val store: DonationStore,
    private val card: SupportCardLedger,
    private val scope: CoroutineScope,
) {
    private val _prices: MutableStateFlow<Map<DonationTier, DonationPrice>> = MutableStateFlow(emptyMap())

    /** What each tier costs: all three, or none as long as Google Play has not answered with the three products. */
    val prices: StateFlow<Map<DonationTier, DonationPrice>> = _prices.asStateFlow()

    /** The card shows once there is something to give, until it is put away. */
    val showsCard: Flow<Boolean> = combine(card.isPutAway, prices) { isPutAway: Boolean, prices: Map<DonationTier, DonationPrice> ->
        !isPutAway && prices.isNotEmpty()
    }

    private var ongoing: OngoingDonation? = null

    /** Listens to the store, and consumes what an earlier launch left unconsumed. */
    fun start() {
        scope.launch { store.updates.collect(::receive) }
        scope.launch { settleLeftovers() }
    }

    /** Asks for the three prices, unless they are known or the card that needs them is put away. */
    suspend fun loadPrices() {
        if (_prices.value.isNotEmpty() || card.isPutAway.first()) return
        val found: Map<String, DonationPrice> = store.prices(DonationTier.entries.map { it.productId })
        val byTier: Map<DonationTier, DonationPrice> =
            DonationTier.entries.mapNotNull { tier -> found[tier.productId]?.let { tier to it } }.toMap()
        if (byTier.size == DonationTier.entries.size) _prices.value = byTier
    }

    /** Opens Google Play's sheet for [tier] over [activity], and waits for how it ends. */
    suspend fun donate(activity: Activity, tier: DonationTier): DonationOutcome {
        val donation: OngoingDonation = OngoingDonation(tier)
        ongoing = donation
        if (!store.launchPurchase(activity, tier.productId)) return DonationOutcome.Failed
        return donation.outcome.await()
    }

    /** In the application scope: closing the Profil at once must not bring the card back. */
    fun putCardAway() {
        scope.launch { card.putAway() }
    }

    private suspend fun receive(update: DonationUpdate) {
        when (update) {
            is DonationUpdate.Purchases -> update.purchases.forEach { settle(it) }
            DonationUpdate.Cancelled -> ongoing?.outcome?.complete(DonationOutcome.Cancelled)
            DonationUpdate.Failed -> {
                ongoing?.outcome?.complete(DonationOutcome.Failed)
                // Google Play refuses to sell again a product whose last purchase is unconsumed: the next press works.
                settleLeftovers()
            }
        }
    }

    private suspend fun settleLeftovers() {
        store.purchases().forEach { settle(it) }
    }

    /** Thanks before consuming: the money is taken, and a consumption that fails is made again at the next launch. */
    private suspend fun settle(purchase: DonationPurchase) {
        val tier: DonationTier = DonationTier.of(purchase.productId) ?: return
        val outcome: CompletableDeferred<DonationOutcome>? = ongoing?.takeIf { it.tier == tier }?.outcome
        if (purchase.isPending) {
            outcome?.complete(DonationOutcome.Pending)
            return
        }
        outcome?.complete(DonationOutcome.Thanked)
        card.putAway()
        store.consume(purchase)
    }

    private class OngoingDonation(val tier: DonationTier) {
        val outcome: CompletableDeferred<DonationOutcome> = CompletableDeferred()
    }
}
