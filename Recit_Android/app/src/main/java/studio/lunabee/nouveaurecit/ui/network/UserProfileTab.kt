package studio.lunabee.nouveaurecit.ui.network

/** `UserProfileTab`: the pages of a reader's profile, in the order the capsule and the pager show them. */
enum class UserProfileTab {
    Inventory,
    Lists,
    Transactions,
    Presentation,
    ;

    companion object {
        /** Every page of a friend's profile; on mine no Échanges, as there is none with oneself. */
        fun pages(isMine: Boolean): List<UserProfileTab> = if (isMine) entries - Transactions else entries
    }
}
