package studio.lunabee.nouveaurecit.data.book

import studio.lunabee.nouveaurecit.network.dto.EntityResultDto
import studio.lunabee.nouveaurecit.network.dto.WikidataProperty

/**
 * `EditionBibliographicClaims.swift`: what tells two editions of one work apart, read off an edition's claims. A
 * field is `null`, or empty, when the claim is absent: removed in an answer that carries claims, not said in one without.
 */
data class EditionBibliographicClaims(
    /** The ISBN-13 as the server writes it, hyphens included, or else the ISBN-10. */
    val isbn: String?,
    val publisherUri: String?,
    val collectionUri: String?,
    val publicationDate: String?,
    val invUri: String?,
    val differentFromUris: List<String>,
) {
    companion object {
        fun of(dto: EntityResultDto): EditionBibliographicClaims {
            fun first(property: String): String? = dto.claimStrings(property).firstOrNull { it.isNotEmpty() }
            return EditionBibliographicClaims(
                isbn = first(WikidataProperty.ISBN_13) ?: first(WikidataProperty.ISBN_10),
                publisherUri = first(WikidataProperty.PUBLISHER),
                collectionUri = first(WikidataProperty.COLLECTION),
                publicationDate = first(WikidataProperty.PUBLICATION_DATE),
                invUri = dto.invId?.takeIf { it.isNotEmpty() && !dto.uri.startsWith("wd:") }?.let { "inv:$it" },
                differentFromUris = dto.claimStrings(WikidataProperty.DIFFERENT_FROM),
            )
        }

        /** The year of a publication date: `1995` from `1995`, `1995-03` or `1995-03-01`. */
        fun year(publicationDate: String?): String? =
            publicationDate?.substringBefore('-')?.takeIf { year -> year.isNotEmpty() && year.all(Char::isDigit) }
    }
}
