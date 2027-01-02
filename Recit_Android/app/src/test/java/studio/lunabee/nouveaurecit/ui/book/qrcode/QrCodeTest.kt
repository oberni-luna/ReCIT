package studio.lunabee.nouveaurecit.ui.book.qrcode

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.ui.navigation.DeepLink

/** Port of `QRCodeTests`: the code is read back by a reader, drawn with the colours the app draws it with. */
class QrCodeTest {
    @Test
    fun a_reader_finds_exactly_the_shared_link() {
        listOf(
            DeepLink.entity("isbn:9782070360024", sender = "ada_l", copyId = ITEM_ID),
            DeepLink.entity("isbn:9782070360024", sender = "Anaïs"),
            DeepLink.entity("wd:Q535", sender = null),
        ).forEach { link ->
            val url: String = requireNotNull(link.url)
            assertEquals(url, read(requireNotNull(QrCode.of(url))))
        }
    }

    @Test
    fun the_ink_is_dark_and_the_paper_white_with_no_theme_to_change_them() {
        assertEquals(Color.White, QrCodePaper)
        assertTrue(QrCodeInk.luminance() < 0.05f)
    }

    @Test
    fun the_smallest_code_has_21_modules_inside_its_quiet_zone() {
        val code: QrCode = requireNotNull(QrCode.of("a"))

        assertEquals(21, code.moduleCount)
        assertEquals(21 + 2 * QrCode.QUIET_ZONE, code.side)
        assertTrue(code.isDark(QrCode.QUIET_ZONE, QrCode.QUIET_ZONE))
        repeat(QrCode.QUIET_ZONE) { margin ->
            repeat(code.side) { assertFalse(code.isDark(margin, it) || code.isDark(it, margin)) }
        }
    }

    @Test
    fun a_text_no_code_can_hold_has_no_code() {
        assertNull(QrCode.of(""))
        assertNull(QrCode.of("a".repeat(3_000)))
        assertNotNull(QrCode.of("a".repeat(300)))
    }

    @Test
    fun a_module_always_covers_a_whole_number_of_pixels() {
        val code: QrCode = requireNotNull(QrCode.of("a"))

        assertEquals(34, code.moduleSide(codeSide = 720f, availableSide = 1_200f))
        assertEquals(6, code.moduleSide(codeSide = 480f, availableSide = 200f))
        assertEquals(0, code.moduleSide(codeSide = 720f, availableSide = 0f))
    }

    private fun read(code: QrCode): String {
        val side: Int = code.side * MODULE_SIDE
        val pixels = IntArray(side * side) { index ->
            val isDark: Boolean = code.isDark(index % side / MODULE_SIDE, index / side / MODULE_SIDE)
            (if (isDark) QrCodeInk else QrCodePaper).toArgb()
        }
        return QRCodeReader().decode(BinaryBitmap(HybridBinarizer(RGBLuminanceSource(side, side, pixels)))).text
    }

    private companion object {
        const val MODULE_SIDE: Int = 6
        const val ITEM_ID: String = "d3e1127cfc074506949a3c9396e4bccb"
    }
}
