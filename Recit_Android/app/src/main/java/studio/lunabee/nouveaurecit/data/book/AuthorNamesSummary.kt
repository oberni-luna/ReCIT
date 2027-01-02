package studio.lunabee.nouveaurecit.data.book

/** `AuthorNamesSummary` (iOS feature 0078): the authors a book row names, the first three, then how many it leaves out. */
class AuthorNamesSummary(names: List<String>) {
    val shownNames: List<String> = names.take(MAXIMUM_SHOWN_NAMES)
    val hiddenCount: Int = names.size - shownNames.size

    /** « A, B, C », or « A, B, C et 98 autres » past three names; [others] words the count. */
    inline fun line(others: (Int) -> String): String {
        val shown: String = shownNames.joinToString(", ")
        return if (hiddenCount > 0) "$shown ${others(hiddenCount)}" else shown
    }

    private companion object {
        const val MAXIMUM_SHOWN_NAMES: Int = 3
    }
}
