package studio.lunabee.nouveaurecit.data.shelves

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** `SpineStripLoaderTests`: the sliver a spine is painted from, and the ink its title takes. */
class SpineStripTest {
    @Test
    fun the_strip_is_the_leftmost_ten_pixels_or_the_whole_of_a_narrower_cover() {
        assertEquals(10, SpineStrip.cropWidth(600))
        assertEquals(4, SpineStrip.cropWidth(4))
        assertEquals(1, SpineStrip.cropWidth(0))
    }

    @Test
    fun a_bright_strip_takes_dark_ink_and_a_dark_one_white() {
        assertTrue(SpineStrip.titleIsDark(SpineStrip.luminance(240, 230, 200)))
        assertFalse(SpineStrip.titleIsDark(SpineStrip.luminance(30, 40, 60)))
        assertFalse(SpineStrip.titleIsDark(SpineStrip.DARK_TITLE_THRESHOLD))
    }
}
