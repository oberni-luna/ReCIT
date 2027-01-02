package studio.lunabee.nouveaurecit.ui.common.emptystate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.innerShadow
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.PaintingPalette

/** The frame's width on screen, its corners cut square to it. */
private val FrameWidth: Dp = 13.dp

/** The same in `painting_frame`, three pixels to a point. */
private const val FRAME_SOURCE_INSET: Int = 39

/** The mat's width between the frame and the painting. */
private val MatWidth: Dp = 9.dp

/** How far the mat goes under the frame's inner lip, so that its edge never shows the screen through. */
private val MatOverlap: Dp = 1.dp

/** Hangs what it wraps in a mat and a wooden frame: oak in light, walnut in dark, by `painting_frame`'s night variant. */
@Composable
internal fun Modifier.paintingFrame(): Modifier {
    val frame: ImageBitmap = ImageBitmap.imageResource(R.drawable.painting_frame)
    val frameSize: IntSize = remember(frame) { IntSize(frame.width, frame.height) }
    return this
        .dropShadow(RectangleShape, Shadow(radius = 5.dp, color = PaintingPalette.FrameShadow, offset = DpOffset(0.dp, 1.5.dp)))
        .drawBehind {
            val target = IntSize(size.width.roundToInt(), size.height.roundToInt())
            NineSlice(frameSize, FRAME_SOURCE_INSET, FrameWidth.roundToPx()).pieces(target).forEach { piece ->
                drawImage(
                    image = frame,
                    srcOffset = piece.from.topLeft,
                    srcSize = piece.from.size,
                    dstOffset = piece.to.topLeft,
                    dstSize = piece.to.size,
                )
            }
        }
        .padding(FrameWidth - MatOverlap)
        .background(PaintingPalette.Mat)
        .innerShadow(RectangleShape, Shadow(radius = 4.dp, color = PaintingPalette.MatShadow))
        .padding(MatWidth + MatOverlap)
}
