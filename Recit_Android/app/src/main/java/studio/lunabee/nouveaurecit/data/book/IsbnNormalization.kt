package studio.lunabee.nouveaurecit.data.book

import studio.lunabee.nouveaurecit.data.search.IsbnQuery

/**
 * `IsbnNormalization.swift`: the one form two ISBNs are compared in, thirteen digits. An ISBN-10 becomes the ISBN-13
 * it stands for. Check digits are not verified: two records of the same mistyped number are still one number.
 */
object IsbnNormalization {
    fun normalized(raw: String?): String? {
        val characters: String = raw?.uppercase()?.filter { it in '0'..'9' || it == 'X' } ?: return null
        return when (characters.length) {
            13 -> characters.takeIf { 'X' !in it }
            10 -> if ('X' in characters.take(9)) null else IsbnQuery.isbn13Of(characters)
            else -> null
        }
    }
}
