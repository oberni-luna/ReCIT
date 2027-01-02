package studio.lunabee.nouveaurecit.data.donation

import android.app.Activity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DonationRepositoryTest {
    private val ledger: FakeSupportCardLedger = FakeSupportCardLedger()

    private fun TestScope.repository(store: DonationStore): DonationRepository =
        DonationRepository(store, ledger, CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)))

    private fun purchase(tier: DonationTier, isPending: Boolean = false): DonationPurchase =
        DonationPurchase(tier.productId, token = "token-${tier.name}", isPending = isPending)

    @Test
    fun threeProductsShowTheCardAndItsAmounts() = runTest {
        val donations: DonationRepository = repository(FakeDonationStore())

        assertFalse(donations.showsCard.first())
        donations.loadPrices()

        assertTrue(donations.showsCard.first())
        assertEquals(DonationTier.entries, donations.prices.value.keys.toList())
    }

    @Test
    fun twoProductsOrNoneShowNoCard() = runTest {
        listOf(listOf(DonationTier.Coffee, DonationTier.Paperback), emptyList()).forEach { sold ->
            val donations: DonationRepository = repository(FakeDonationStore(sold = sold))

            donations.loadPrices()

            assertFalse(donations.showsCard.first())
            assertTrue(donations.prices.value.isEmpty())
        }
    }

    @Test
    fun aCardPutAwayDoesNotComeBackAfterARestart() = runTest {
        val donations: DonationRepository = repository(FakeDonationStore())
        donations.loadPrices()
        donations.putCardAway()
        assertFalse(donations.showsCard.first())

        val store: FakeDonationStore = FakeDonationStore()
        val restarted: DonationRepository = repository(store)
        restarted.loadPrices()

        assertFalse(restarted.showsCard.first())
        assertEquals(0, store.priceRequests)
    }

    @Test
    fun aDonationIsThankedConsumedAndPutsTheCardAway() = runTest {
        val store: FakeDonationStore = FakeDonationStore(ending = DonationUpdate.Purchases(listOf(purchase(DonationTier.Coffee))))
        val donations: DonationRepository = repository(store).apply { start() }

        assertEquals(DonationOutcome.Thanked, donations.donate(Activity(), DonationTier.Coffee))

        assertEquals(listOf("token-Coffee"), store.consumed)
        assertTrue(ledger.isPutAway.value)
    }

    @Test
    fun aPendingDonationIsConsumedOnlyOnceApproved() = runTest {
        val store: FakeDonationStore =
            FakeDonationStore(ending = DonationUpdate.Purchases(listOf(purchase(DonationTier.Coffee, isPending = true))))
        val donations: DonationRepository = repository(store).apply { start() }

        assertEquals(DonationOutcome.Pending, donations.donate(Activity(), DonationTier.Coffee))
        assertTrue(store.consumed.isEmpty())
        assertFalse(ledger.isPutAway.value)

        store.send(DonationUpdate.Purchases(listOf(purchase(DonationTier.Coffee))))
        assertEquals(listOf("token-Coffee"), store.consumed)
        assertTrue(ledger.isPutAway.value)
    }

    @Test
    fun backingOutOrFailingKeepsTheCard() = runTest {
        val endings: Map<DonationUpdate, DonationOutcome> = mapOf(
            DonationUpdate.Cancelled to DonationOutcome.Cancelled,
            DonationUpdate.Failed to DonationOutcome.Failed,
        )
        endings.forEach { (ending, outcome) ->
            val donations: DonationRepository = repository(FakeDonationStore(ending = ending)).apply { start() }

            assertEquals(outcome, donations.donate(Activity(), DonationTier.Preselected))
            assertFalse(ledger.isPutAway.value)
        }
    }

    @Test
    fun aSheetThatDoesNotOpenIsAFailure() = runTest {
        val donations: DonationRepository = repository(FakeDonationStore(opensSheet = false)).apply { start() }

        assertEquals(DonationOutcome.Failed, donations.donate(Activity(), DonationTier.Preselected))
    }

    @Test
    fun anotherTiersPurchaseArrivingMeanwhileDoesNotEndTheDonation() = runTest {
        val store: FakeDonationStore = FakeDonationStore(
            ending = DonationUpdate.Purchases(listOf(purchase(DonationTier.Hardcover), purchase(DonationTier.Coffee, isPending = true))),
        )
        val donations: DonationRepository = repository(store).apply { start() }

        assertEquals(DonationOutcome.Pending, donations.donate(Activity(), DonationTier.Coffee))
        assertEquals(listOf("token-Hardcover"), store.consumed)
    }

    @Test
    fun theLaunchConsumesWhatWasLeftAndNothingElse() = runTest {
        val store: FakeDonationStore = FakeDonationStore(
            unconsumed = listOf(
                purchase(DonationTier.Paperback),
                purchase(DonationTier.Hardcover, isPending = true),
                DonationPurchase("studio.lunabee.other", token = "token-other", isPending = false),
            ),
        )

        repository(store).start()

        assertEquals(listOf("token-Paperback"), store.consumed)
        assertEquals(0, store.priceRequests)
    }

    @Test
    fun aRefusalConsumesThePurchaseThatBlocksTheNextOne() = runTest {
        val store: FakeDonationStore = FakeDonationStore(ending = DonationUpdate.Failed)
        val donations: DonationRepository = repository(store).apply { start() }
        store.unconsumed = listOf(purchase(DonationTier.Coffee))

        assertEquals(DonationOutcome.Failed, donations.donate(Activity(), DonationTier.Coffee))

        assertEquals(listOf("token-Coffee"), store.consumed)
    }
}
