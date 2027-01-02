package studio.lunabee.nouveaurecit.data.duplicates

import studio.lunabee.nouveaurecit.data.book.IsbnNormalization
import studio.lunabee.nouveaurecit.data.db.EditionEntity

/** `EditionFacts.swift`: what the duplicate detection knows of one edition. */
data class EditionFacts(
    val uri: String,
    /** The `inv:` uri a merge takes as `from`; `null` for a Wikidata edition, which can only be kept. */
    val mergeUri: String?,
    /** Normalized ([IsbnNormalization]). */
    val isbn: String? = null,
    val publisherUri: String? = null,
    val year: String? = null,
    val differentFrom: Set<String> = emptySet(),
    /** The editions an open merge task would merge this one into. */
    val reportedMergeTargets: Set<String> = emptySet(),
    /** One point per datum the edition carries: what « the most complete » means. */
    val completeness: Int = 0,
) {
    /** Both uris this edition goes by: a claim or a task may be written with either. */
    val uris: Set<String> get() = setOfNotNull(uri, mergeUri)

    val isWikidata: Boolean get() = isWikidata(uri)

    companion object {
        fun of(edition: EditionEntity): EditionFacts = EditionFacts(
            uri = edition.uri,
            mergeUri = if (isWikidata(edition.uri)) null else edition.invUri ?: edition.uri.takeIf { it.startsWith("inv:") },
            isbn = IsbnNormalization.normalized(edition.isbn),
            publisherUri = edition.publisherUri,
            year = edition.publicationYear,
            differentFrom = edition.differentFromUris.toSet(),
            reportedMergeTargets = edition.pendingMergeTargetUris.toSet(),
            completeness = listOf(
                edition.isbn,
                edition.image,
                edition.numberOfPages?.toString(),
                edition.publisherUri,
                edition.publicationDate,
                edition.subtitle,
                edition.lang,
            ).count { !it.isNullOrEmpty() },
        )

        private fun isWikidata(uri: String): Boolean = uri.startsWith("wd:")
    }
}
