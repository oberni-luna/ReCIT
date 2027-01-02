package studio.lunabee.nouveaurecit.data.duplicates

import studio.lunabee.nouveaurecit.network.dto.EditionMergeRequest

/**
 * `MergeChoice.swift`: which edition of a pair is kept, and which may be. inventaire.io merges only *from* an `inv:`
 * edition, so a Wikidata one is always the one kept.
 */
object MergeChoice {
    /** The edition the app proposes to keep: the more complete, then the more copies, then the uri so that it never moves. */
    fun proposedKeep(pair: EditionDuplicatePair, copyCounts: Map<String, Int> = emptyMap()): EditionFacts {
        val order: Comparator<EditionFacts> = compareByDescending<EditionFacts> { canKeep(it, pair) }
            .thenByDescending { it.completeness }
            .thenByDescending { copyCounts[it.uri] ?: 0 }
            .thenBy { it.uri }
        return pair.editions.sortedWith(order).first()
    }

    /** Whether [edition] may be the one kept: the other one must be able to disappear. */
    fun canKeep(edition: EditionFacts, pair: EditionDuplicatePair): Boolean = pair.other(edition.uri).mergeUri != null

    /** What to send to keep [kept], or `null` when it cannot be kept. */
    fun request(kept: EditionFacts, pair: EditionDuplicatePair): EditionMergeRequest? =
        pair.other(kept.uri).mergeUri?.let { EditionMergeRequest(from = it, to = kept.mergeUri ?: kept.uri) }
}
