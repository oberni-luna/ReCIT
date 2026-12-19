package studio.lunabee.nouveaurecit.data.lists

import studio.lunabee.nouveaurecit.data.groups.ReaderGroup

/**
 * `ListModel.syncNetworkLists`'s creators: whose lists « Dans mon réseau » asks `/api/lists/by-creators` for —
 * my friends, then the admins and members of the groups I belong to, each once, never me.
 */
object NetworkListCreators {
    /**
     * @param friendIds My friends.
     * @param myGroups The groups I belong to (`MyGroups.mine`).
     * @param myUserId The signed-in reader, left out: my lists have their own sync.
     */
    fun of(friendIds: List<String>, myGroups: List<ReaderGroup>, myUserId: String): List<String> =
        (friendIds + myGroups.flatMap { it.memberIds }).distinct() - myUserId
}
