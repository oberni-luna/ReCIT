package studio.lunabee.nouveaurecit.ui.common

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.designsystem.Spacing

class CapsuleTabsLayoutTest {
    /** « Inventaire • 138 », « Listes • 2 », « Échanges • 1 » and its dot, « Présentation »: 300 dp of words in all. */
    private val friendTabs: List<Dp> = listOf(95.dp, 58.dp, 72.dp, 75.dp)

    @Test
    fun words_with_room_to_spare_keep_the_widest_padding() {
        assertEquals(Spacing.sMedium, CapsuleTabsLayout.wordPadding(listOf(60.dp, 75.dp), 360.dp))
    }

    @Test
    fun four_tabs_fit_a_360_dp_phone_by_drawing_closer() {
        val padding: Dp = CapsuleTabsLayout.wordPadding(friendTabs, 352.dp)
        assertEquals(6.5.dp, padding)
        assertTrue(300.dp + padding * 8 <= 352.dp)
    }

    @Test
    fun words_too_wide_for_the_screen_scroll_at_the_widest_padding() {
        assertEquals(Spacing.sMedium, CapsuleTabsLayout.wordPadding(friendTabs.map { it * 1.3f }, 352.dp))
    }

    @Test
    fun the_selected_word_is_centred_without_scrolling_before_the_start() {
        assertEquals(0, CapsuleTabsLayout.centeredScroll(left = 10f, width = 100f, viewportWidth = 1_000))
        assertEquals(350, CapsuleTabsLayout.centeredScroll(left = 800f, width = 100f, viewportWidth = 1_000))
    }
}
