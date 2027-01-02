package studio.lunabee.nouveaurecit.ui.support

import androidx.annotation.StringRes
import studio.lunabee.nouveaurecit.R

/** `SupportClosingView.Reason`: what the donation sheet ends on. */
enum class SupportClosing(@param:StringRes val title: Int, @param:StringRes val detail: Int) {
    Thanked(R.string.support_thanks_title, R.string.support_thanks_body),
    Pending(R.string.support_pending_title, R.string.support_pending_body),
}
