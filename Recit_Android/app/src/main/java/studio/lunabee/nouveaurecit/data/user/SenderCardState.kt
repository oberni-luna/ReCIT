package studio.lunabee.nouveaurecit.data.user

import studio.lunabee.nouveaurecit.data.model.UserRelation

/**
 * What the « Partagé par » card says of the reader who sent a book's link. The link proves nothing about who sent it,
 * so no state changes a relation by itself.
 */
enum class SenderCardState {
    /** Not friends: « Ajouter à mes ami·es », which accepts their request when they sent me one. */
    CanBeAdded,

    /** My request is waiting for their answer: « Demande envoyée ». */
    RequestSent,

    /** Friends: the name alone. */
    Friend,
    ;

    companion object {
        /**
         * `null` when there is no card: the link is my own, or my relations have not landed yet
         * ([relationsAreSynced]), when everyone reads as a stranger.
         */
        fun of(senderId: String, myUserId: String?, relation: UserRelation, relationsAreSynced: Boolean): SenderCardState? {
            if (myUserId == null || senderId == myUserId || !relationsAreSynced) return null
            return when (relation) {
                UserRelation.None, UserRelation.RequestReceived -> CanBeAdded
                UserRelation.RequestSent -> RequestSent
                UserRelation.Friend -> Friend
            }
        }
    }
}
