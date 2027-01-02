package studio.lunabee.nouveaurecit.ui.common.emptystate

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import studio.lunabee.nouveaurecit.R

class EmptyStatePaintingTest {
    @Test
    fun everyPaintingHasItsOwnImageAtItsProportions() {
        EmptyStatePainting.entries.forEach { painting ->
            val (width, height) = webpSize(imageFile(painting))
            assertEquals(painting.name, width.toFloat() / height, painting.aspectRatio, 0.001f)
            assertTrue(painting.name, maxOf(width, height) <= 1600)
        }
        assertEquals(EmptyStatePainting.entries.size, EmptyStatePainting.entries.map { it.image }.toSet().size)
    }

    @Test
    fun everyPaintingHasATitleAYearAndAMuseumInBothLanguages() {
        listOf(EmptyStateStrings.French, EmptyStateStrings.English).forEach { strings ->
            EmptyStatePainting.entries.forEach { painting ->
                assertTrue(painting.name, strings.get(painting.title).isNotBlank())
                assertTrue(painting.name, strings.get(painting.museum).isNotBlank())
                assertTrue(painting.name, painting.year in 1864..1916)
            }
        }
    }

    @Test
    fun theFrameHangsInOakAndInWalnut() {
        assertTrue(File("src/main/res/drawable-nodpi/painting_frame.webp").exists())
        assertTrue(File("src/main/res/drawable-night-nodpi/painting_frame.webp").exists())
    }

    @Test
    fun talkBackReadsThePaintingThePainterAndTheYear() {
        val rest: EmptyStatePainting = EmptyStatePainting.Rest
        assertEquals("Peinture\u202F: Repos, Vilhelm Hammershøi, 1905", label(rest, EmptyStateStrings.French))
        assertEquals("Painting: Rest, Vilhelm Hammershøi, 1905", label(rest, EmptyStateStrings.English))
    }

    @Test
    fun theCaptionNamesTheMuseumAndThePublicDomain() {
        val painting: EmptyStatePainting = EmptyStatePainting.DrawingRoom
        assertEquals("Vilhelm Hammershøi, 1903", painting.byline)
        assertEquals("Nationalmuseum, Stockholm · domaine public", provenance(painting, EmptyStateStrings.French))
        assertEquals("Nationalmuseum, Stockholm · public domain", provenance(painting, EmptyStateStrings.English))
    }

    @Test
    fun bothLanguagesHaveTheSameStrings() {
        assertEquals(EmptyStateStrings.French.names, EmptyStateStrings.English.names)
    }

    private fun label(painting: EmptyStatePainting, strings: EmptyStateStrings): String = strings.get(
        R.string.empty_state_painting_accessibility_label,
        strings.get(painting.title),
        EmptyStatePainting.ARTIST,
        painting.year.toString(),
    )

    private fun provenance(painting: EmptyStatePainting, strings: EmptyStateStrings): String =
        strings.get(R.string.empty_state_painting_provenance, strings.get(painting.museum))

    private fun imageFile(painting: EmptyStatePainting): File =
        File("src/main/res/drawable-nodpi/${EmptyStateStrings.nameOf(R.drawable::class.java, painting.image)}.webp")

    /** A lossy WebP's width and height: fourteen bits each, from byte 26. */
    private fun webpSize(file: File): Pair<Int, Int> {
        val header: List<Int> = file.inputStream().use { input -> ByteArray(30).also(input::read) }.map { it.toInt() and 0xFF }
        fun size(at: Int): Int = (header[at] or (header[at + 1] shl 8)) and 0x3FFF
        return size(26) to size(28)
    }
}
