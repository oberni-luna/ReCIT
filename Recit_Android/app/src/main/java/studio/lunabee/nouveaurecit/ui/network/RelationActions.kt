package studio.lunabee.nouveaurecit.ui.network

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import studio.lunabee.nouveaurecit.AppContainer
import studio.lunabee.nouveaurecit.data.db.UserEntity
import studio.lunabee.nouveaurecit.data.model.UserRelation

/**
 * The relation writes every Réseau screen offers, and `InvitationAnswer`: each one optimistic
 * (the row moves at once, a failure reverts it and speaks through the shared snackbar), and an
 * accepted invitation pulls the new friend's shelves and books in straight away.
 */
class RelationActions(
    private val container: AppContainer,
    private val scope: CoroutineScope,
) {
    fun request(userId: String) {
        scope.launch { container.users.requestRelation(userId) }
    }

    /**
     * « Ajouter à mes ami·es »: asks [user] for the friendship, or accepts theirs, which makes it at once — then
     * [onAccepted] says so. Nothing for a friend, or while my own request waits.
     */
    fun befriend(user: UserEntity, onAccepted: () -> Unit) {
        when (user.relation) {
            UserRelation.None -> request(user.id)
            UserRelation.RequestReceived -> {
                accept(user.id)
                onAccepted()
            }
            UserRelation.Friend, UserRelation.RequestSent -> Unit
        }
    }

    fun cancel(userId: String) {
        scope.launch { container.users.cancelRelation(userId) }
    }

    fun accept(userId: String) {
        scope.launch { container.session.acceptFriend(userId) }
    }

    fun refuse(userId: String) {
        scope.launch { container.users.discardRelation(userId) }
    }

    fun unfriend(userId: String) {
        scope.launch { container.users.unfriend(userId) }
    }
}
