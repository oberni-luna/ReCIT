package studio.lunabee.nouveaurecit.ui.search

import studio.lunabee.nouveaurecit.data.db.ListWithElements
import studio.lunabee.nouveaurecit.data.lists.NetworkListOwner

/** `ListSearchMatch`: a list Recherche found, and whom it is shown under — `null` for one of mine. */
data class ListSearchMatch(val list: ListWithElements, val owner: NetworkListOwner?)
