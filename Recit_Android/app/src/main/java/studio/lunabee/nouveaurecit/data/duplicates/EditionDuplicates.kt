package studio.lunabee.nouveaurecit.data.duplicates

/** What the detection found among a work's editions: the pairs to decide on, and each edition's tag, by uri. */
data class EditionDuplicates(
    val pairs: List<EditionDuplicatePair>,
    val tags: Map<String, EditionDuplicateTag>,
) {
    /** The pairs in one string: what closing the banner remembers, so that it comes back when they change and only then. */
    val signature: String get() = pairs.map { it.id }.sorted().joinToString(",")

    fun count(reason: EditionDuplicateReason): Int = pairs.count { it.reason == reason }

    companion object {
        val None: EditionDuplicates = EditionDuplicates(emptyList(), emptyMap())
    }
}
