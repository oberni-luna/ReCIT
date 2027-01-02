package studio.lunabee.nouveaurecit.ui.auth

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class AuthWallFoldTest {
    @Test
    fun without_the_keyboard_nothing_folds_however_short_the_screen() {
        assertEquals(AuthWallFold.Open, AuthWallFold.of(isTyping = false, height = 300.dp))
    }

    @Test
    fun the_name_stays_over_the_keyboard_of_a_tall_phone_and_leaves_on_a_small_one() {
        assertEquals(AuthWallFold.Name, AuthWallFold.of(isTyping = true, height = 560.dp))
        assertEquals(AuthWallFold.Compact, AuthWallFold.of(isTyping = true, height = 304.dp))
    }
}
