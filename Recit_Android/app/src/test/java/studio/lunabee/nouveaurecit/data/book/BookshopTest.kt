package studio.lunabee.nouveaurecit.data.book

import org.junit.Assert.assertEquals
import org.junit.Test

/** Port of `BookshopTests.swift`. */
class BookshopTest {
    @Test
    fun searchesChezMonLibraireByTitleThenAuthorAccentsAndSpacesEncoded() {
        assertEquals(
            "https://www.chez-mon-libraire.fr/listeliv.php?mots_recherche=Petit%20pays%20Ga%C3%ABl%20Faye",
            Bookshop.ChezMonLibraire.searchUrl("Petit pays", "Gaël Faye"),
        )
    }

    @Test
    fun searchesRecyclivreByTitleThenAuthorAccentsAndSpacesEncoded() {
        assertEquals(
            "https://www.recyclivre.com/search?q=L%E2%80%99%C3%89tranger%20Albert%20Camus",
            Bookshop.Recyclivre.searchUrl("L’Étranger", "Albert Camus"),
        )
    }

    @Test
    fun searchesByTheTitleAloneWhenTheWorkHasNoAuthor() {
        assertEquals("https://www.recyclivre.com/search?q=Beowulf", Bookshop.Recyclivre.searchUrl("Beowulf", null))
        assertEquals("https://www.recyclivre.com/search?q=Beowulf", Bookshop.Recyclivre.searchUrl("Beowulf", "  "))
        assertEquals("https://www.chez-mon-libraire.fr/listeliv.php?mots_recherche=Beowulf", Bookshop.ChezMonLibraire.searchUrl("Beowulf", null))
    }

    @Test
    fun trimsTheTitleAndTheAuthor() {
        Bookshop.entries.forEach { bookshop ->
            assertEquals(bookshop.searchUrl("Petit pays", "Gaël Faye"), bookshop.searchUrl(" Petit pays\n", " Gaël Faye "))
        }
    }

    @Test
    fun encodesTheCharactersAQueryWouldOtherwiseSplitOn() {
        val query: String = "C%2B%2B%20%26%20Java%20%3D%20%3F"
        assertEquals("https://www.chez-mon-libraire.fr/listeliv.php?mots_recherche=$query", Bookshop.ChezMonLibraire.searchUrl("C++ & Java = ?", null))
        assertEquals("https://www.recyclivre.com/search?q=$query", Bookshop.Recyclivre.searchUrl("C++ & Java = ?", null))
    }
}
