package studio.lunabee.nouveaurecit.ui.common.emptystate

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class NineSliceTest {
    private val slice = NineSlice(source = IntSize(510, 342), sourceInset = 39, targetInset = 34)

    @Test
    fun theCornersKeepTheirSizeAndTheSidesStretch() {
        val pieces: List<NineSlice.Piece> = slice.pieces(IntSize(500, 400))

        assertEquals(NineSlice.Piece(IntRect(0, 0, 39, 39), IntRect(0, 0, 34, 34)), pieces.first())
        assertEquals(NineSlice.Piece(IntRect(39, 0, 471, 39), IntRect(34, 0, 466, 34)), pieces[1])
        assertEquals(NineSlice.Piece(IntRect(471, 303, 510, 342), IntRect(466, 366, 500, 400)), pieces.last())
    }

    @Test
    fun thePiecesCoverTheWholeTargetOnce() {
        val target = IntSize(501, 399)
        assertEquals(target.width * target.height, slice.pieces(target).sumOf { it.to.width * it.to.height })
    }

    @Test
    fun aTargetSmallerThanItsCornersHasThemMeet() {
        val pieces: List<NineSlice.Piece> = slice.pieces(IntSize(40, 40))
        assertEquals(IntRect(0, 0, 20, 20), pieces.first().to)
        assertEquals(0, pieces[4].to.width)
    }
}
