package studio.lunabee.nouveaurecit.ui.common

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.designsystem.Spacing
import kotlin.math.roundToInt

/** How [CapsuleTabs] fits its words in the width it is given. */
internal object CapsuleTabsLayout {
    private val WidestPadding: Dp = Spacing.sMedium
    private val NarrowestPadding: Dp = Spacing.xSmall

    /**
     * The room on each side of a word: [WidestPadding] when everything fits with it, less when that makes the
     * words fit, and [WidestPadding] again when nothing would, since the row scrolls then.
     */
    fun wordPadding(wordWidths: List<Dp>, available: Dp): Dp {
        if (wordWidths.isEmpty()) return WidestPadding
        val room: Dp = (available - wordWidths.fold(0.dp, Dp::plus)) / (2 * wordWidths.size)
        return if (room < NarrowestPadding) WidestPadding else minOf(room, WidestPadding)
    }

    /** The scroll, in pixels, that centres a word starting at [left]; `animateScrollTo` holds it inside the row. */
    fun centeredScroll(left: Float, width: Float, viewportWidth: Int): Int =
        (left + width / 2 - viewportWidth / 2f).roundToInt().coerceAtLeast(0)
}
