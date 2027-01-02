package studio.lunabee.nouveaurecit.ui.network.activity

import studio.lunabee.nouveaurecit.ui.network.groups.GroupsSegmentState

/** What Activité shows while the store holds neither friends nor groups of mine. */
enum class NetworkAbsence { Syncing, GroupsFailed, Empty }

/**
 * An empty network is one only once my friends and my groups have both been read. The groups are kept in memory
 * alone: a first read that failed leaves them unknown, as it does on the Groupes segment, whose [groups] state this is.
 */
fun networkAbsence(hasCommunitySettled: Boolean, groups: GroupsSegmentState): NetworkAbsence = when {
    !hasCommunitySettled || groups == GroupsSegmentState.Syncing -> NetworkAbsence.Syncing
    groups == GroupsSegmentState.Failed -> NetworkAbsence.GroupsFailed
    else -> NetworkAbsence.Empty
}
