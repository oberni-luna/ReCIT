package studio.lunabee.nouveaurecit.ui.support

import android.app.Activity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import studio.lunabee.nouveaurecit.data.donation.DonationOutcome
import studio.lunabee.nouveaurecit.data.donation.DonationPurchase
import studio.lunabee.nouveaurecit.data.donation.DonationRepository
import studio.lunabee.nouveaurecit.data.donation.DonationTier
import studio.lunabee.nouveaurecit.data.donation.DonationUpdate
import studio.lunabee.nouveaurecit.data.donation.FakeDonationStore
import studio.lunabee.nouveaurecit.data.donation.FakeSupportCardLedger

@OptIn(ExperimentalCoroutinesApi::class)
class SupportViewModelTest {
    private val preparation: CompletableDeferred<Unit> = CompletableDeferred()
    private val store: FakeDonationStore = FakeDonationStore(preparation = preparation)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): SupportViewModel {
        val scope: CoroutineScope = CoroutineScope(backgroundScope.coroutineContext + Dispatchers.Main)
        return SupportViewModel(DonationRepository(store, FakeSupportCardLedger(), scope).apply { start() })
    }

    @Test
    fun theActivityIsAskedForOnlyOnceGooglePlaysSheetIsReady() = runTest {
        val viewModel: SupportViewModel = viewModel()
        val activity: Activity = Activity()
        viewModel.openSheet()
        viewModel.donate()
        assertNull(viewModel.activityRequest.value)

        preparation.complete(Unit)
        viewModel.activityRequest.value?.complete(activity)

        assertEquals(listOf(activity), store.openedOver)
        assertNull(viewModel.activityRequest.value)
    }

    @Test
    fun closingTheSheetBeforeGooglePlaysOpensCallsTheDonationOff() = runTest {
        val viewModel: SupportViewModel = viewModel()
        viewModel.openSheet()
        viewModel.donate()

        viewModel.closeSheet()
        preparation.complete(Unit)

        assertNull(viewModel.activityRequest.value)
        assertTrue(store.openedOver.isEmpty())
        viewModel.openSheet()
        assertEquals(false, viewModel.sheet.value?.isDonating)
        viewModel.donate()
        assertNotNull(viewModel.activityRequest.value)
    }

    @Test
    fun aSheetReopenedOverGooglePlaysWaitsForItsEndAndSellsNothingMore() = runTest {
        val viewModel: SupportViewModel = viewModel()
        preparation.complete(Unit)
        viewModel.openSheet()
        viewModel.donate()
        viewModel.activityRequest.value?.complete(Activity())

        viewModel.closeSheet()
        viewModel.openSheet()
        viewModel.donate()
        assertEquals(true, viewModel.sheet.value?.isDonating)
        assertNull(viewModel.activityRequest.value)
        assertEquals(1, store.openedOver.size)

        store.send(DonationUpdate.Purchases(listOf(DonationPurchase(DonationTier.Preselected.productId, "token", isPending = false))))
        assertEquals(DonationOutcome.Thanked, viewModel.sheet.value?.outcome)
        assertEquals(listOf("token"), store.consumed)
    }
}
