package studio.lunabee.nouveaurecit.data.duplicates

/**
 * `EditionDuplicateDetector.swift` (iOS feature 0051): which editions of one work look like the same book.
 *
 * Two editions are linked when their ISBNs are the same once normalized, or when one at least has no ISBN and both
 * name the same publisher and year. Two different ISBNs never make a duplicate: inventaire.io refuses that merge.
 *
 * A link is proposed only when somebody can act on it: one of the two can be merged from, they were not declared
 * different, and no merge task waits on them — those are tagged [EditionDuplicateTag.Reported].
 *
 * A group of n linked editions gives n − 1 pairs, each of two editions linked directly, the same ISBN first, then the
 * most complete: three editions with one ISBN are two merges.
 *
 * Only editions that can be linked are compared, never every pair: a work can have 7 742 of them.
 */
object EditionDuplicateDetector {
    fun detect(unsorted: List<EditionFacts>): EditionDuplicates {
        val editions: List<EditionFacts> = unsorted.sortedBy { it.uri }
        val reported: Set<IndexPair> = reportedPairs(editions)
        val pairs: List<EditionDuplicatePair> = spanning(
            comparablePairs(editions)
                .filter { it !in reported }
                .mapNotNull { proposable(editions[it.first], editions[it.second]) },
        )

        val tags: MutableMap<String, EditionDuplicateTag> = mutableMapOf()
        // The weakest first: a tag written later wins.
        for (pair in pairs.sortedByDescending { it.reason }) {
            pair.editions.forEach { tags[it.uri] = EditionDuplicateTag.of(pair.reason) }
        }
        for (pair in reported) {
            tags[editions[pair.first].uri] = EditionDuplicateTag.Reported
            tags[editions[pair.second].uri] = EditionDuplicateTag.Reported
        }
        return EditionDuplicates(pairs, tags)
    }

    private fun proposable(first: EditionFacts, second: EditionFacts): EditionDuplicatePair? {
        val reason: EditionDuplicateReason = reason(first, second) ?: return null
        if (first.mergeUri == null && second.mergeUri == null) return null
        val isDeclaredDifferent: Boolean = first.differentFrom.any { it in second.uris } || second.differentFrom.any { it in first.uris }
        return if (isDeclaredDifferent) null else EditionDuplicatePair(first, second, reason)
    }

    private fun reason(first: EditionFacts, second: EditionFacts): EditionDuplicateReason? = when {
        first.isbn != null && second.isbn != null -> EditionDuplicateReason.SameIsbn.takeIf { first.isbn == second.isbn }
        first.publisherUri == null || first.publisherUri != second.publisherUri -> null
        first.year == null || first.year != second.year -> null
        else -> EditionDuplicateReason.Probable
    }

    /** Kruskal over the links, the best first: each pair kept joins two groups not joined yet. */
    private fun spanning(candidates: List<EditionDuplicatePair>): List<EditionDuplicatePair> {
        val parents: MutableMap<String, String> = mutableMapOf()
        fun root(uri: String): String = generateSequence(uri) { parents[it] }.last()

        val order: Comparator<EditionDuplicatePair> = compareBy<EditionDuplicatePair> { it.reason }
            .thenByDescending { it.first.completeness + it.second.completeness }
            .thenBy { it.id }
        return candidates.sortedWith(order).filter { pair ->
            val left: String = root(pair.first.uri)
            val right: String = root(pair.second.uri)
            if (left != right) parents[left] = right
            left != right
        }
    }

    /** The pairs one of which has an open merge task towards the other, found from the tasks. */
    private fun reportedPairs(editions: List<EditionFacts>): Set<IndexPair> {
        val positions: Map<String, List<Int>> = editions
            .flatMapIndexed { index, edition -> edition.uris.map { it to index } }
            .groupBy({ it.first }, { it.second })
        return editions.flatMapIndexedTo(mutableSetOf()) { index, edition ->
            edition.reportedMergeTargets
                .flatMap { positions[it].orEmpty() }
                .filter { it != index }
                .map { IndexPair(minOf(index, it), maxOf(index, it)) }
        }
    }

    /** The pairs [reason] can link, each once. */
    private fun comparablePairs(editions: List<EditionFacts>): List<IndexPair> {
        val byIsbn: Collection<List<Int>> = editions.indices.filter { editions[it].isbn != null }.groupBy { editions[it].isbn }.values
        val byPublisherAndYear: Collection<List<Int>> = editions.indices
            .filter { editions[it].publisherUri != null && editions[it].year != null }
            .groupBy { editions[it].publisherUri to editions[it].year }
            .values
        return byIsbn.flatMap(::allPairs) +
            byPublisherAndYear.flatMap(::allPairs).filter { editions[it.first].isbn == null || editions[it.second].isbn == null }
    }

    private fun allPairs(group: List<Int>): List<IndexPair> =
        group.flatMapIndexed { offset, first -> group.drop(offset + 1).map { IndexPair(first, it) } }

    /** Two positions in the editions sorted by uri, the smaller first. */
    private data class IndexPair(val first: Int, val second: Int)
}
