package studio.lunabee.nouveaurecit.ui.common.emptystate

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize

/**
 * iOS `resizable(capInsets:)`: an image cut in nine, its corners drawn at a fixed size and what lies between them
 * stretched. The corners are [sourceInset] pixels square in the image and [targetInset] on screen.
 */
data class NineSlice(val source: IntSize, val sourceInset: Int, val targetInset: Int) {
    /** A piece of the image, and where it goes. */
    data class Piece(val from: IntRect, val to: IntRect)

    /** The nine pieces filling [target], edge to edge. One too small for its corners has them meet halfway. */
    fun pieces(target: IntSize): List<Piece> {
        val fromX: List<Int> = edges(source.width, sourceInset)
        val fromY: List<Int> = edges(source.height, sourceInset)
        val toX: List<Int> = edges(target.width, targetInset)
        val toY: List<Int> = edges(target.height, targetInset)
        return (0..2).flatMap { row ->
            (0..2).map { column -> Piece(from = cell(fromX, fromY, column, row), to = cell(toX, toY, column, row)) }
        }
    }

    private fun edges(length: Int, inset: Int): List<Int> {
        val corner: Int = inset.coerceAtMost(length / 2)
        return listOf(0, corner, length - corner, length)
    }

    private fun cell(x: List<Int>, y: List<Int>, column: Int, row: Int): IntRect =
        IntRect(topLeft = IntOffset(x[column], y[row]), bottomRight = IntOffset(x[column + 1], y[row + 1]))
}
