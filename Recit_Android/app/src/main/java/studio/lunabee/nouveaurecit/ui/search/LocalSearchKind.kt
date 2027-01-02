package studio.lunabee.nouveaurecit.ui.search

import androidx.annotation.StringRes
import kotlinx.serialization.Serializable
import studio.lunabee.nouveaurecit.R

/**
 * `LocalSearchKind`: one of Recherche's sections over what the phone holds. [title] heads the section and names the
 * screen behind its « Tout voir »; [rowTag] and [seeAllTag] are iOS's accessibility identifiers.
 */
@Serializable
enum class LocalSearchKind(@StringRes val title: Int, val rowTag: String) {
    Books(R.string.inventory_search_local_section, "e2e.searchLocal"),
    Lists(R.string.search_section_lists, "e2e.searchList"),
    Friends(R.string.search_section_friends, "e2e.searchFriend"),
    Groups(R.string.search_section_groups, "e2e.searchGroup"),
    ;

    val seeAllTag: String get() = "$rowTag.seeAll"
}
