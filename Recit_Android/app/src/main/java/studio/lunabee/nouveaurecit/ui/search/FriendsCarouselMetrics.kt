package studio.lunabee.nouveaurecit.ui.search

/**
 * `SortGridMetrics`' book column, which Nouveautés shares with « Ranger mes livres » on iOS:
 * three cards, three gutters, one margin, and 40 dp of the fourth card showing — the peek is the only
 * thing that says the row scrolls. Plain numbers (dp as `Float`), so they test without Compose.
 */
data class FriendsCarouselMetrics(val containerWidth: Float) {
    val cardWidth: Float
        get() = ((containerWidth - (MARGIN + SPACING * COLUMNS + PEEK)) / COLUMNS).coerceAtLeast(0f)

    /** As wide as the card allows without touching its neighbour, capped at the art's height. */
    val coverWidth: Float get() = cardWidth * COVER_WIDTH_SHARE
    val coverHeight: Float get() = minOf(ART_HEIGHT, coverWidth / COVER_ASPECT_RATIO)

    companion object {
        const val MARGIN: Float = 16f
        const val SPACING: Float = 12f
        const val PEEK: Float = 40f
        const val COLUMNS: Int = 3
        const val ART_HEIGHT: Float = 100f
        const val COVER_WIDTH_SHARE: Float = 0.62f
        const val COVER_ASPECT_RATIO: Float = 2f / 3f
    }
}
