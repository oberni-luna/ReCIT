package studio.lunabee.nouveaurecit.data

import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class SyncStatusTest {
    @Test
    fun a_first_sync_once_completed_stays_so_through_a_refresh_and_its_failure() = runTest(UnconfinedTestDispatcher()) {
        val status = SyncStatus()
        val seen: MutableList<Boolean> = mutableListOf()
        status.hasCompletedFirstSync(SyncStatus.Domain.Community).onEach(seen::add).launchIn(backgroundScope)

        status.mark(SyncStatus.Domain.Lists, SyncStatus.State.Completed)
        status.mark(SyncStatus.Domain.Community, SyncStatus.State.Running)
        assertEquals(listOf(false), seen)

        status.mark(SyncStatus.Domain.Community, SyncStatus.State.Completed)
        status.mark(SyncStatus.Domain.Community, SyncStatus.State.Running)
        status.mark(SyncStatus.Domain.Community, SyncStatus.State.Failed)
        assertEquals(listOf(false, true), seen)
    }
}
