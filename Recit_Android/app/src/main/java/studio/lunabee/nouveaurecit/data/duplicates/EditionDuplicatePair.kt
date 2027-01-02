package studio.lunabee.nouveaurecit.data.duplicates

/** Two editions to decide on, and why. Their order means nothing: which one is kept is [MergeChoice]'s call, and the reader's. */
data class EditionDuplicatePair(
    val first: EditionFacts,
    val second: EditionFacts,
    val reason: EditionDuplicateReason,
) {
    val editions: List<EditionFacts> get() = listOf(first, second)

    /** The two uris in a fixed order, whichever way round the pair was built. */
    val id: String get() = listOf(first.uri, second.uri).sorted().joinToString("|")

    fun other(uri: String): EditionFacts = if (first.uri == uri) second else first
}
