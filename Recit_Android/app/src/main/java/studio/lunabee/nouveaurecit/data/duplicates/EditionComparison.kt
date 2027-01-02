package studio.lunabee.nouveaurecit.data.duplicates

import studio.lunabee.nouveaurecit.data.book.IsbnNormalization
import studio.lunabee.nouveaurecit.data.db.EditionEntity

/**
 * `EditionComparison.swift`: « Ce qui diffère » between the two editions of a pair, and « Pareil » for the rest. Two
 * ISBNs are compared normalized, and shown as each edition writes them.
 */
data class EditionComparison(val differences: List<Row>, val sameProperties: List<Property>) {
    enum class Property { Title, Isbn, Publisher, PublicationDate, Pages, Cover, Language, Work }

    /** What is compared of one edition. */
    data class Side(
        val title: String,
        val isbn: String? = null,
        val publisher: String? = null,
        val publicationDate: String? = null,
        val pages: Int? = null,
        val hasCover: Boolean = false,
        val language: String? = null,
        val workUris: Set<String> = emptySet(),
    ) {
        companion object {
            fun of(edition: EditionEntity, workUris: List<String>): Side = Side(
                title = edition.title,
                isbn = edition.isbn,
                publisher = edition.publisherName ?: edition.publisherUri,
                publicationDate = edition.publicationDate,
                pages = edition.numberOfPages,
                hasCover = !edition.image.isNullOrEmpty(),
                language = edition.lang,
                workUris = workUris.toSet(),
            )
        }
    }

    sealed interface Value {
        data class Text(val text: String) : Value

        data class Cover(val isThere: Boolean) : Value
    }

    /** One line of « Ce qui diffère »; a side is `null` when the edition lacks the value. */
    data class Row(val property: Property, val first: Value?, val second: Value?)

    companion object {
        fun of(first: Side, second: Side): EditionComparison {
            val (same: List<Property>, different: List<Property>) = Property.entries.partition { key(it, first) == key(it, second) }
            return EditionComparison(
                // Two editions of one work that differ by another work they gather have nothing to show on a line.
                differences = (different - Property.Work).map { Row(it, value(it, first), value(it, second)) },
                sameProperties = same,
            )
        }

        private fun value(property: Property, side: Side): Value? = when (property) {
            Property.Title -> Value.Text(side.title)
            Property.Isbn -> side.isbn?.let(Value::Text)
            Property.Publisher -> side.publisher?.let(Value::Text)
            Property.PublicationDate -> side.publicationDate?.let(Value::Text)
            Property.Pages -> side.pages?.let { Value.Text(it.toString()) }
            Property.Cover -> Value.Cover(side.hasCover)
            Property.Language -> side.language?.let(Value::Text)
            Property.Work -> Value.Text(side.workUris.sorted().joinToString("|"))
        }

        private fun key(property: Property, side: Side): Value? = when (property) {
            Property.Isbn -> (IsbnNormalization.normalized(side.isbn) ?: side.isbn)?.let(Value::Text)
            else -> value(property, side)
        }
    }
}
