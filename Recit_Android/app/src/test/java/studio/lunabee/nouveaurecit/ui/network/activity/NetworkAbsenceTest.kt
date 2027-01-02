package studio.lunabee.nouveaurecit.ui.network.activity

import org.junit.Assert.assertEquals
import org.junit.Test
import studio.lunabee.nouveaurecit.ui.network.groups.GroupsSegmentState

class NetworkAbsenceTest {
    @Test
    fun nothingIsSaidBeforeFriendsAndGroupsHaveBothBeenRead() {
        assertEquals(NetworkAbsence.Syncing, networkAbsence(hasCommunitySettled = false, groups = GroupsSegmentState.Empty))
        assertEquals(NetworkAbsence.Syncing, networkAbsence(hasCommunitySettled = true, groups = GroupsSegmentState.Syncing))
    }

    @Test
    fun groupsThatNeverLoadedAreNotAnEmptyNetwork() {
        assertEquals(NetworkAbsence.GroupsFailed, networkAbsence(hasCommunitySettled = true, groups = GroupsSegmentState.Failed))
    }

    @Test
    fun aNetworkReadWholeAndEmptyIsEmpty() {
        assertEquals(NetworkAbsence.Empty, networkAbsence(hasCommunitySettled = true, groups = GroupsSegmentState.Empty))
    }
}
