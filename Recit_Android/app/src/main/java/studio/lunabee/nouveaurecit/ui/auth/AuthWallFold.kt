package studio.lunabee.nouveaurecit.ui.auth

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** How far the headline and the form give way to the keyboard. */
enum class AuthWallFold {
    Open,

    /** Only the app's name is left over the fields. */
    Name,

    /** Android only: the name leaves too, and the fields are lower, so the three stand over a small phone's keyboard. */
    Compact,
    ;

    companion object {
        /** What the folded name, the tabs, three fields and « Continuer » take together at the usual text size. */
        private val NameHeight: Dp = 400.dp

        /** [height] is what the keyboard and the system bars leave of the screen. */
        fun of(isTyping: Boolean, height: Dp): AuthWallFold = when {
            !isTyping -> Open
            height < NameHeight -> Compact
            else -> Name
        }
    }
}
