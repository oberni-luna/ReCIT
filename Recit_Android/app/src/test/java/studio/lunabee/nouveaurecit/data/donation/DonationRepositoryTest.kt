package studio.lunabee.nouveaurecit.data.donation

import android.app.Activity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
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

        assertEquals(DonationOutcome.Thanked, donations.donate(DonationTier.Coffee) { Activity() })

        assertEquals(listOf("token-Coffee"), store.consumed)
        assertTrue(ledger.isPutAway.value)
    }

    @Test
    fun aPendingDonationIsConsumedOnlyOnceApproved() = runTest {
        val store: FakeDonationStore =
            FakeDonationStore(ending = DonationUpdate.Purchases(listOf(purchase(DonationTier.Coffee, isPending = true))))
        val donations: DonationRepository = repository(store).apply { start() }

        assertEquals(DonationOutcome.Pending, donations.donate(DonationTier.Coffee) { Activity() })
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

            assertEquals(outcome, donations.donate(DonationTier.Preselected) { Activity() })
            assertFalse(ledger.isPutAway.value)
        }
    }

    @Test
    fun aSheetThatDoesNotOpenIsAFailure() = runTest {
        val donations: DonationRepository = repository(FakeDonationStore(opensSheet = false)).apply { start() }

        assertEquals(DonationOutcome.Failed, donations.donate(DonationTier.Preselected) { Activity() })
    }

    @Test
    fun anotherTiersPurchaseArrivingMeanwhileDoesNotEndTheDonation() = runTest {
        val store: FakeDonationStore = FakeDonationStore(
            ending = DonationUpdate.Purchases(listOf(purchase(DonationTier.Hardcover), purchase(DonationTier.Coffee, isPending = true))),
        )
        val donations: DonationRepository = repository(store).apply { start() }

        assertEquals(DonationOutcome.Pending, donations.donate(DonationTier.Coffee) { Activity() })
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
    fun aFailureIsThankedWhenTheDonationWasPaid() = runTest {
        val store: FakeDonationStore = FakeDonationStore(ending = DonationUpdate.Failed)
        val donations: DonationRepository = repository(store).apply { start() }
        store.unconsumed = listOf(purchase(DonationTier.Coffee))

        assertEquals(DonationOutcome.Thanked, donations.donate(DonationTier.Coffee) { Activity() })

        assertEquals(listOf("token-Coffee"), store.consumed)
        assertTrue(ledger.isPutAway.value)
    }

    @Test
    fun aFailureIsPendingWhenTheDonationWaits() = runTest {
        val store: FakeDonationStore = FakeDonationStore(ending = DonationUpdate.Failed)
        val donations: DonationRepository = repository(store).apply { start() }
        store.unconsumed = listOf(purchase(DonationTier.Coffee, isPending = true))

        assertEquals(DonationOutcome.Pending, donations.donate(DonationTier.Coffee) { Activity() })
        assertTrue(store.consumed.isEmpty())
    }

    @Test
    fun aFailureConsumesAnotherTiersPurchaseAndStaysAFailure() = runTest {
        val store: FakeDonationStore = FakeDonationStore(ending = DonationUpdate.Failed)
        val donations: DonationRepository = repository(store).apply { start() }
        store.unconsumed = listOf(purchase(DonationTier.Hardcover))

        assertEquals(DonationOutcome.Failed, donations.donate(DonationTier.Coffee) { Activity() })
        assertEquals(listOf("token-Hardcover"), store.consumed)
    }

    @Test
    fun aFailureGooglePlayCannotExplainIsNotCalledOne() = runTest {
        listOf(FakeDonationStore(ending = DonationUpdate.Failed), FakeDonationStore(opensSheet = false)).forEach { store ->
            store.unconsumed = null
            val donations: DonationRepository = repository(store).apply { start() }

            assertEquals(DonationOutcome.Pending, donations.donate(DonationTier.Coffee) { Activity() })
        }
    }

    @Test
    fun aSheetThatDoesNotOpenIsThankedWhenTheTierWasAlreadyPaid() = runTest {
        val store: FakeDonationStore = FakeDonationStore(opensSheet = false)
        val donations: DonationRepository = repository(store).apply { start() }
        store.unconsumed = listOf(purchase(DonationTier.Coffee))

        assertEquals(DonationOutcome.Thanked, donations.donate(DonationTier.Coffee) { Activity() })
        assertEquals(listOf("token-Coffee"), store.consumed)
    }

    @Test
    fun aSheetThatCannotBeGotReadyIsAFailureEvenOffline() = runTest {
        val store: FakeDonationStore = FakeDonationStore(sold = emptyList(), unconsumed = null)
        val donations: DonationRepository = repository(store).apply { start() }

        assertEquals(DonationOutcome.Failed, donations.donate(DonationTier.Coffee) { Activity() })
        assertTrue(store.openedOver.isEmpty())
    }

    @Test
    fun aPurchaseGooglePlayDoesNotNameIsLookedFor() = runTest {
        val held: Map<List<DonationPurchase>, DonationOutcome> = mapOf(
            listOf(purchase(DonationTier.Coffee)) to DonationOutcome.Thanked,
            listOf(purchase(DonationTier.Coffee, isPending = true)) to DonationOutcome.Pending,
            emptyList<DonationPurchase>() to DonationOutcome.Failed,
        )
        held.forEach { (purchases, outcome) ->
            val store: FakeDonationStore = FakeDonationStore(ending = DonationUpdate.Purchases(emptyList()))
            val donations: DonationRepository = repository(store).apply { start() }
            store.unconsumed = purchases

            assertEquals(outcome, donations.donate(DonationTier.Coffee) { Activity() })
        }
    }

    @Test
    fun aSecondDonationIsRefusedUntilGooglePlayAnswersTheFirst() = runTest {
        val store: FakeDonationStore = FakeDonationStore()
        val donations: DonationRepository = repository(store).apply { start() }
        val first: Job = launch { donations.donate(DonationTier.Coffee) { Activity() } }
        runCurrent()

        assertNull(donations.donate(DonationTier.Paperback) { Activity() })
        first.cancelAndJoin()
        assertNull(donations.donate(DonationTier.Paperback) { Activity() })
        assertEquals(1, store.openedOver.size)

        store.send(DonationUpdate.Purchases(listOf(purchase(DonationTier.Coffee))))
        assertEquals(listOf("token-Coffee"), store.consumed)
        assertFalse(donations.isGooglePlayOpen)
        launch { donations.donate(DonationTier.Paperback) { Activity() } }.also { runCurrent() }.cancel()
        assertEquals(2, store.openedOver.size)
    }

    @Test
    fun aDonationCancelledBeforeTheSheetIsReadyOpensNone() = runTest {
        val preparation: CompletableDeferred<Unit> = CompletableDeferred()
        val store: FakeDonationStore = FakeDonationStore(ending = DonationUpdate.Cancelled, preparation = preparation)
        val donations: DonationRepository = repository(store).apply { start() }
        val first: Job = launch { donations.donate(DonationTier.Coffee) { Activity() } }
        runCurrent()

        first.cancelAndJoin()
        preparation.complete(Unit)
        runCurrent()
        assertTrue(store.openedOver.isEmpty())

        assertEquals(DonationOutcome.Cancelled, donations.donate(DonationTier.Coffee) { Activity() })
    }

    @Test
    fun aPurchaseOfTheTierArrivingBeforeTheSheetOpensIsNotPaidTwice() = runTest {
        val preparation: CompletableDeferred<Unit> = CompletableDeferred()
        val store: FakeDonationStore = FakeDonationStore(preparation = preparation)
        val donations: DonationRepository = repository(store).apply { start() }
        val outcome: Deferred<DonationOutcome?> = async { donations.donate(DonationTier.Coffee) { Activity() } }
        runCurrent()

        store.send(DonationUpdate.Purchases(listOf(purchase(DonationTier.Coffee))))
        preparation.complete(Unit)

        assertEquals(DonationOutcome.Thanked, outcome.await())
        assertTrue(store.openedOver.isEmpty())
    }
}
