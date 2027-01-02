package studio.lunabee.nouveaurecit.ui.book

import studio.lunabee.nouveaurecit.data.book.EditionLanguageFilter
import studio.lunabee.nouveaurecit.data.db.EditionEntity
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicateDetector
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicateTag
import studio.lunabee.nouveaurecit.data.duplicates.EditionDuplicates
import studio.lunabee.nouveaurecit.data.duplicates.EditionFacts
import java.text.Collator

/**
 * `EditionListing.swift` (iOS features 0051, 0058): what « Éditions » lists — the language resolved, the one picked or
 * else the phone's when the work has editions in it, the menu, and the editions of that language with the duplicates
 * among them alone. Worked out once per change of the editions or of the choice, not at every recomposition.
 */
data class EditionListing(
    val language: EditionLanguageFilter,
    val options: List<EditionLanguageFilter.Option>,
    val rows: List<Row>,
    val duplicates: EditionDuplicates,
    val total: Int,
) {
    /** One edition of a work, said so that it can be told apart from the others. */
    data class Row(
        val uri: String,
        val title: String,
        val image: String?,
        /** « Gallimard · Folio classique · 1998 », with whatever of the three is known. */
        val details: String?,
        val isbn: String?,
        val tag: EditionDuplicateTag? = null,
    ) {
        companion object {
            fun of(edition: EditionEntity, tag: EditionDuplicateTag? = null): Row = Row(
                uri = edition.uri,
                title = edition.title,
                image = edition.image,
                details = listOfNotNull(edition.publisherName, edition.collectionName, edition.publicationYear)
                    .filter { it.isNotEmpty() }
                    .joinToString(" · ")
                    .ifEmpty { null },
                isbn = edition.isbn,
                tag = tag,
            )
        }
    }

    companion object {
        fun of(editions: List<EditionEntity>, chosen: EditionLanguageFilter?, phoneLanguage: String?): EditionListing {
            val options: List<EditionLanguageFilter.Option> = EditionLanguageFilter.options(editions.map { it.lang })
            val language: EditionLanguageFilter = chosen ?: EditionLanguageFilter.preferred(phoneLanguage, options)
            val shown: List<EditionEntity> = editions.filter { language.admits(it.lang) }
            val duplicates: EditionDuplicates = EditionDuplicateDetector.detect(shown.map(EditionFacts::of))
            return EditionListing(
                language = language,
                options = options,
                rows = shown.sortedWith(oldestFirst()).map { Row.of(it, duplicates.tags[it.uri]) },
                duplicates = duplicates,
                total = editions.size,
            )
        }

        /** An edition without a date last; then by title and by uri, so the order never moves between two visits. */
        private fun oldestFirst(): Comparator<EditionEntity> =
            compareBy<EditionEntity, String?>(nullsLast()) { it.publicationYear }
                .thenBy(Collator.getInstance()) { it.title }
                .thenBy { it.uri }
    }
}
