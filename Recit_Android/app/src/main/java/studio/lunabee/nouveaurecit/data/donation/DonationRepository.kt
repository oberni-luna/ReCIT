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
 *
 * Confined to the main thread, as [scope] must be: that is what makes the check for a donation under way safe.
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

    /** The last donation asked for. It is under way until its outcome is known, whatever became of the sheet it came from. */
    private var ongoing: OngoingDonation? = null

    /** Whether Google Play's own sheet was opened and has not said how it ended: from there, nothing calls a donation off. */
    val isGooglePlayOpen: Boolean get() = ongoing?.let { it.isLaunched && it.isUnderWay } == true

    /** Listens to the store, and consumes what an earlier launch left unconsumed. */
    fun start() {
        scope.launch { store.updates.collect(::receive) }
        scope.launch { store.purchases()?.forEach { settle(it) } }
    }

    /** Asks for the three prices, unless they are known or the card that needs them is put away. */
    suspend fun loadPrices() {
        if (_prices.value.isNotEmpty() || card.isPutAway.first()) return
        val found: Map<String, DonationPrice> = store.prices(DonationTier.entries.map { it.productId })
        val byTier: Map<DonationTier, DonationPrice> =
            DonationTier.entries.mapNotNull { tier -> found[tier.productId]?.let { tier to it } }.toMap()
        if (byTier.size == DonationTier.entries.size) _prices.value = byTier
    }

    /**
     * Opens Google Play's sheet for [tier] over the Activity [currentActivity] answers with, asked only once the sheet
     * is ready, and waits for how it ends. Null, and nothing opened, while another donation is under way.
     *
     * Cancelled before Google Play's sheet opens, it opens none. Cancelled after, the donation carries on without its
     * caller, and stays under way until Google Play answers.
     */
    suspend fun donate(tier: DonationTier, currentActivity: suspend () -> Activity): DonationOutcome? {
        if (ongoing?.isUnderWay == true) return null
        val donation: OngoingDonation = OngoingDonation(tier)
        ongoing = donation
        try {
            val sheet: PurchaseSheet? = store.preparePurchase(tier.productId)
            if (sheet == null) {
                scope.launch { endOnWhatIsHeld(donation) }
            } else {
                open(sheet, donation, currentActivity())
            }
            return donation.outcome.await()
        } finally {
            if (!donation.isLaunched) donation.outcome.cancel()
        }
    }

    /** In the application scope: closing the Profil at once must not bring the card back. */
    fun putCardAway() {
        scope.launch { card.putAway() }
    }

    /** A purchase of the same tier may have come in meanwhile, and ended the donation: it is not to be paid twice. */
    private fun open(sheet: PurchaseSheet, donation: OngoingDonation, activity: Activity) {
        if (!donation.isUnderWay) return
        donation.isLaunched = true
        if (!sheet.open(activity)) scope.launch { endOnWhatIsHeld(donation) }
    }

    private suspend fun receive(update: DonationUpdate) {
        val launched: OngoingDonation? = ongoing?.takeIf { it.isLaunched }
        when (update) {
            // Google Play can say a purchase was made without saying which.
            is DonationUpdate.Purchases ->
                if (update.purchases.isEmpty()) endOnWhatIsHeld(launched) else update.purchases.forEach { settle(it) }
            DonationUpdate.Cancelled -> launched?.outcome?.complete(DonationOutcome.Cancelled)
            DonationUpdate.Failed -> endOnWhatIsHeld(launched)
        }
    }

    /**
     * Settles what Google Play holds, which ends [donation] if its tier is there, and only then calls it failed.
     * Google Play also refuses to sell again a product whose last purchase is unconsumed: the next press works.
     */
    private suspend fun endOnWhatIsHeld(donation: OngoingDonation?) {
        val held: List<DonationPurchase>? = store.purchases()
        held?.forEach { settle(it) }
        val mayHaveBeenPaid: Boolean = held == null && donation?.isLaunched == true
        donation?.outcome?.complete(if (mayHaveBeenPaid) DonationOutcome.Pending else DonationOutcome.Failed)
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
        var isLaunched: Boolean = false
        val isUnderWay: Boolean get() = outcome.isActive
    }
}
