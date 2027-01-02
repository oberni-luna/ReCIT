package studio.lunabee.nouveaurecit.data.duplicates

/** Where a review stands: the pairs answered, and those « Suivant » left for later, by id. */
data class DuplicatesReviewProgress(
    val answered: Set<String> = emptySet(),
    val skipped: Set<String> = emptySet(),
) {
    private val seen: Int get() = (answered + skipped).size

    /** « Doublon 2 sur 3 »: the position of the pair on screen. */
    val position: Int get() = seen + 1

    fun remaining(pairs: List<EditionDuplicatePair>): List<EditionDuplicatePair> = pairs.filter { it.id !in answered && it.id !in skipped }

    fun total(pairs: List<EditionDuplicatePair>): Int = seen + remaining(pairs).size
}
