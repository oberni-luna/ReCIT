package studio.lunabee.nouveaurecit.ui.book.qrcode

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.WriterException
import com.google.zxing.common.BitMatrix
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

/** A link as a QR code, made on the phone: what a camera reads back is that link, unchanged. */
class QrCode private constructor(private val modules: BitMatrix) {
    /** The modules along one side, quiet zone included. */
    val side: Int get() = modules.width

    /** The modules along one side of the code itself. */
    val moduleCount: Int get() = side - 2 * QUIET_ZONE

    fun isDark(column: Int, row: Int): Boolean = modules[column, row]

    /**
     * The side to draw one module at: a whole number of pixels, so that they are all alike; 0 when there is no room.
     *
     * @param codeSide the side the code itself should come close to, without exceeding it, in pixels.
     * @param availableSide the room there is for the code and its quiet zone, in pixels.
     */
    fun moduleSide(codeSide: Float, availableSide: Float): Int =
        minOf(codeSide / moduleCount, availableSide / side).toInt()

    companion object {
        /** The empty modules a reader needs on every side of a code to find it. */
        const val QUIET_ZONE: Int = 4

        /** The code of [url], an encoded one, so in ASCII; `null` when it is empty, or longer than a QR code can hold. */
        fun of(url: String): QrCode? {
            if (url.isEmpty()) return null
            val hints: Map<EncodeHintType, Any> = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to QUIET_ZONE,
            )
            return try {
                // Asked for no size, the writer gives one pixel per module.
                QrCode(QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 0, 0, hints))
            } catch (_: WriterException) {
                null
            }
        }
    }
}
