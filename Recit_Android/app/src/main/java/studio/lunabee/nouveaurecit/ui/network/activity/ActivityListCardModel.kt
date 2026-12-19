package studio.lunabee.nouveaurecit.ui.network.activity

import studio.lunabee.nouveaurecit.data.sorting.SortPile
import studio.lunabee.nouveaurecit.ui.lists.ListRowModel

/**
 * One list of Listes récentes, as `ActivityListCard` reads it: its row as the Lists tab draws it — whose it is, how
 * much it holds, its name, what it is for — and its first covers piled as on the étagères of « Ranger mes livres ».
 */
data class ActivityListCardModel(val row: ListRowModel, val pile: SortPile)
