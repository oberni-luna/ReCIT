package studio.lunabee.nouveaurecit.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FriendsCarouselMetricsTest {
    @Test
    fun theRowLeavesRoomForAPeekAtEveryWidth() {
        for (width in listOf(320f, 360f, 393f, 430f)) {
            val metrics = FriendsCarouselMetrics(width)
            val laidOut: Float = FriendsCarouselMetrics.MARGIN + (metrics.cardWidth + FriendsCarouselMetrics.SPACING) * 3
            assertTrue(width - laidOut > FriendsCarouselMetrics.PEEK - 0.01f)
        }
    }

    @Test
    fun theCardMatchesTheMockupOnAThreeNinetyThreeScreen() {
        assertEquals(100.333f, FriendsCarouselMetrics(393f).cardWidth, 0.01f)
    }

    @Test
    fun aCoverIsCappedAtTheArtsHeightAndNeverNegative() {
        assertTrue(FriendsCarouselMetrics(2000f).coverHeight <= FriendsCarouselMetrics.ART_HEIGHT)
        assertEquals(0f, FriendsCarouselMetrics(8f).cardWidth)
    }
}
