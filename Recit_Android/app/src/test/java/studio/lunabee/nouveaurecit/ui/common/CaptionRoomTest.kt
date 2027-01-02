package studio.lunabee.nouveaurecit.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptionRoomTest {
    private val room: CaptionRoom = CaptionRoom(screenHeight = 600f, gap = 24f, bottomInset = 48f)

    @Test
    fun aShortCaptionReservesItsHeightTheGapAndTheBottomInset() {
        assertEquals(172f, room.reserve(captionHeight = 100))
        assertFalse(room.isFull(captionHeight = 100))
    }

    @Test
    fun theTallestCaptionFillsAThirdOfTheScreenAndScrolls() {
        assertEquals(128f, room.maxCaptionHeight)
        assertEquals(200f, room.reserve(captionHeight = 128))
        assertTrue(room.isFull(captionHeight = 128))
    }

    @Test
    fun aHeightRoundedDownToWholePixelsIsStillFull() {
        assertTrue(room.copy(screenHeight = 601f).isFull(captionHeight = 128))
    }

    @Test
    fun aScreenNotMeasuredYetHasNoRoomAndNothingToScroll() {
        val unmeasured: CaptionRoom = room.copy(screenHeight = 0f)
        assertEquals(0f, unmeasured.maxCaptionHeight)
        assertEquals(0f, unmeasured.reserve(captionHeight = 0))
        assertFalse(unmeasured.isFull(captionHeight = 0))
    }
}
