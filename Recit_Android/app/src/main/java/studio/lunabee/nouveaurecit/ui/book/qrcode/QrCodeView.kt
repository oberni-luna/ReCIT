package studio.lunabee.nouveaurecit.ui.book.qrcode

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius as DrawnCornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import studio.lunabee.nouveaurecit.designsystem.CornerRadius
import studio.lunabee.nouveaurecit.designsystem.ShelfPalette

/** Dark on white whatever the theme: many readers refuse an inverted code. */
internal val QrCodeInk: Color = ShelfPalette.LabelInk
internal val QrCodePaper: Color = ShelfPalette.LabelPaper

/** A QR code on its square of paper, each module [moduleSide] pixels wide. [label] is what TalkBack calls the image. */
@Composable
internal fun QrCodeView(code: QrCode, moduleSide: Int, label: String, modifier: Modifier = Modifier) {
    val side: Dp = with(LocalDensity.current) { (code.side * moduleSide).toDp() }
    Canvas(modifier.size(side), contentDescription = label) {
        drawRoundRect(QrCodePaper, cornerRadius = DrawnCornerRadius(CornerRadius.medium.toPx()))
        for (row in 0 until code.side) {
            for (column in 0 until code.side) {
                if (!code.isDark(column, row)) continue
                drawRect(
                    color = QrCodeInk,
                    topLeft = Offset((column * moduleSide).toFloat(), (row * moduleSide).toFloat()),
                    size = Size(moduleSide.toFloat(), moduleSide.toFloat()),
                )
            }
        }
    }
}
