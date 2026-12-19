package studio.lunabee.nouveaurecit.ui.network.activity

import kotlin.math.floor
import studio.lunabee.nouveaurecit.data.network.NetworkPopularity
import studio.lunabee.nouveaurecit.ui.inventory.ShelfCardMetrics

/**
 * `ActivityPodiumShelf`'s measurements and hit-testing, in plain numbers (dp as `Float`) so they test without
 * Compose: the palmarès' spines on the plank of an étagère [width] wide — the same card metrics, one slot for each
 * of the eight places, [count] of them standing, the tallest for the best score.
 */
data class PodiumShelfGeometry(val width: Float, val count: Int) {
    private val metrics: ShelfCardMetrics = ShelfCardMetrics(width)

    val plankHeight: Float get() = metrics.plankHeight

    /** The band the tallest spine fills. */
    val zoneHeight: Float get() = metrics.zoneHeight

    val spineWidth: Float
        get() {
            val slots: Int = NetworkPopularity.PODIUM_LIMIT
            val available: Float = metrics.booksWidth - SPINE_GAP * (slots - 1)
            return (available / slots).coerceIn(0f, MAX_SPINE_WIDTH)
        }

    /** From the shortest spine for a score of nothing to the tallest for [topScore]. */
    fun spineHeight(score: Int, topScore: Int): Float {
        val share: Float = score.toFloat() / topScore.coerceAtLeast(1)
        val minimum: Float = zoneHeight * MINIMUM_HEIGHT_SHARE
        return minimum + (zoneHeight - minimum) * share
    }

    /** Where the spine of [rank], and the mark under it, start. */
    fun slotStart(rank: Int): Float = ShelfCardMetrics.HORIZONTAL_MARGIN + (rank - 1) * (spineWidth + SPINE_GAP)

    /** The rank a scrub selects at [x]: the slot under the finger, the nearest end past either side. */
    fun scrubRank(x: Float): Int? = slot(x)?.coerceIn(0, count - 1)?.plus(1)

    /**
     * The rank a tap at ([x], [y]) lands on: the spine standing over the slot, none beside the spines or below
     * [spinesBottom], where the plank starts.
     */
    fun tappedRank(x: Float, y: Float, spinesBottom: Float): Int? =
        slot(x)?.takeIf { it in 0 until count && y <= spinesBottom }?.plus(1)

    private fun slot(x: Float): Int? {
        if (count <= 0 || spineWidth <= 0f) return null
        return floor((x - ShelfCardMetrics.HORIZONTAL_MARGIN) / (spineWidth + SPINE_GAP)).toInt()
    }

    companion object {
        const val SPINE_GAP: Float = ShelfCardMetrics.COVER_GAP
        const val MAX_SPINE_WIDTH: Float = 40f
        const val MINIMUM_HEIGHT_SHARE: Float = 0.4f

        /** How much the selected spine grows. */
        const val SELECTED_GROWTH: Float = 1.15f

        /** The selected place, kept within the [count] places shown — the ranking may have shrunk under it. */
        fun clampedRank(rank: Int, count: Int): Int = rank.coerceIn(1, count.coerceAtLeast(1))
    }
}
