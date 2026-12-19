package studio.lunabee.nouveaurecit.ui.lists

import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.lists.NetworkListOwner

/**
 * One row of « Dans mon réseau » in the Lists tab: a list of my network, and whom it is shown under — the friend
 * whose picture and name head it, or the group I share with its maker.
 */
data class NetworkListEntry(val list: ListWithElements, val owner: NetworkListOwner)
