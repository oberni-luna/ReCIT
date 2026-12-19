package studio.lunabee.nouveaurecit.ui.network.activity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.ui.inventory.ShelfCardMetrics

/** The palmarès' plank: eight slots, spines by score, taps on a spine only, scrubs clamped to the ends. */
class PodiumShelfGeometryTest {
    private val geometry: PodiumShelfGeometry = PodiumShelfGeometry(width = 393f, count = 5)
    private val step: Float = geometry.spineWidth + PodiumShelfGeometry.SPINE_GAP

    private fun middleOf(rank: Int): Float = geometry.slotStart(rank) + geometry.spineWidth / 2

    @Test
    fun eight_slots_fit_between_the_margins() {
        val end: Float = geometry.slotStart(8) + geometry.spineWidth
        assertTrue(end <= 393f - ShelfCardMetrics.HORIZONTAL_MARGIN + 0.01f)
        assertTrue(geometry.spineWidth <= PodiumShelfGeometry.MAX_SPINE_WIDTH)
    }

    @Test
    fun the_best_score_fills_the_band_and_none_stands_at_its_minimum() {
        assertEquals(geometry.zoneHeight, geometry.spineHeight(score = 6, topScore = 6), 0.001f)
        assertEquals(geometry.zoneHeight * PodiumShelfGeometry.MINIMUM_HEIGHT_SHARE, geometry.spineHeight(score = 0, topScore = 6), 0.001f)
    }

    @Test
    fun a_tap_lands_on_the_spine_under_it_and_nowhere_else() {
        assertEquals(3, geometry.tappedRank(middleOf(3), y = 10f, spinesBottom = 100f))
        assertNull(geometry.tappedRank(middleOf(3), y = 120f, spinesBottom = 100f))
        assertNull(geometry.tappedRank(middleOf(7), y = 10f, spinesBottom = 100f))
        assertNull(geometry.tappedRank(ShelfCardMetrics.HORIZONTAL_MARGIN - 2f, y = 10f, spinesBottom = 100f))
    }

    @Test
    fun a_scrub_selects_the_nearest_end_past_either_side() {
        assertEquals(1, geometry.scrubRank(0f))
        assertEquals(2, geometry.scrubRank(middleOf(1) + step))
        assertEquals(5, geometry.scrubRank(390f))
    }

    @Test
    fun the_selection_is_clamped_when_the_ranking_shrinks() {
        assertEquals(3, PodiumShelfGeometry.clampedRank(7, count = 3))
        assertEquals(1, PodiumShelfGeometry.clampedRank(4, count = 0))
        assertEquals(2, PodiumShelfGeometry.clampedRank(2, count = 8))
    }
}
