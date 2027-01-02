package studio.lunabee.nouveaurecit.data

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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

    @Test
    fun a_first_sync_completed_before_anyone_asks_is_still_known_after_a_failure() = runTest {
        val status = SyncStatus()
        status.mark(SyncStatus.Domain.Community, SyncStatus.State.Completed)
        status.mark(SyncStatus.Domain.Community, SyncStatus.State.Failed)
        assertTrue(status.hasCompletedFirstSync(SyncStatus.Domain.Community).first())

        status.reset()
        assertFalse(status.hasCompletedFirstSync(SyncStatus.Domain.Community).first())
    }

    @Test
    fun a_failure_settles_its_domain_and_no_other_and_a_refresh_does_not_unsettle_it() = runTest {
        val status = SyncStatus()
        status.mark(SyncStatus.Domain.Lists, SyncStatus.State.Failed)
        status.mark(SyncStatus.Domain.Lists, SyncStatus.State.Running)

        assertTrue(status.hasSettled(SyncStatus.Domain.Lists).first())
        assertFalse(status.hasSettled(SyncStatus.Domain.NetworkLists).first())
    }
}
