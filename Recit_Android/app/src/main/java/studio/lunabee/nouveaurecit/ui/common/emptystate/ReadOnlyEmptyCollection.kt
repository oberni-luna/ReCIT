package studio.lunabee.nouveaurecit.ui.common.emptystate

import androidx.annotation.StringRes
import studio.lunabee.nouveaurecit.R

/**
 * iOS `ReadOnlyEmptyCollection`: an étagère or a list someone else made, empty, and what its empty state says about
 * it — in the third person with its maker's name, or without one when the maker is not in the store: a list opened
 * from a link whose creator never synced.
 */
enum class ReadOnlyEmptyCollection(@param:StringRes private val named: Int, @param:StringRes private val unnamed: Int) {
    Shelf(R.string.empty_state_shelf_friend_message, R.string.empty_state_shelf_nobody_message),
    List(R.string.empty_state_list_friend_message, R.string.empty_state_list_nobody_message),
    ;

    /** The sentence, which takes [ownerName] as its argument when there is one. */
    @StringRes
    fun message(ownerName: String?): Int = if (ownerName != null) named else unnamed
}
