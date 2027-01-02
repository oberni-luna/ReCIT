package studio.lunabee.nouveaurecit.ui.network.groups

/** Where the deletion of a group stands, for the screen that asked for it. */
sealed interface GroupDeletion {
    data object Idle : GroupDeletion

    data object Running : GroupDeletion

    /** Gone from inventaire.io. [name] is kept because the group is no longer there to give it. */
    data class Deleted(val name: String) : GroupDeletion

    /** The fresh read found another admin: nothing was sent. */
    data object OtherAdmins : GroupDeletion
}
