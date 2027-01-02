package studio.lunabee.nouveaurecit.data.book

import org.junit.Assert.assertEquals
import org.junit.Test

/** `AuthorNamesSummaryTests`: three names at most on a book row, then the count of the others. */
class AuthorNamesSummaryTest {
    private fun line(names: List<String>): String =
        AuthorNamesSummary(names).line { count -> if (count == 1) "et 1 autre" else "et $count autres" }

    @Test
    fun noNameShowsNothing() = assertEquals("", line(emptyList()))

    @Test
    fun aSingleNameIsShownAsItIs() = assertEquals("Greta Thunberg", line(listOf("Greta Thunberg")))

    @Test
    fun threeNamesAreAllShown() = assertEquals("A, B, C", line(listOf("A", "B", "C")))

    @Test
    fun theFourthNameBecomesOneOther() = assertEquals("A, B, C et 1 autre", line(listOf("A", "B", "C", "D")))

    @Test
    fun aHundredAndOneNamesLeaveNinetyEightOut() {
        val names: List<String> = listOf("Greta Thunberg", "Peter Brannen", "Beth Shapiro") + (4..101).map { "Author $it" }
        assertEquals("Greta Thunberg, Peter Brannen, Beth Shapiro et 98 autres", line(names))
    }
}
