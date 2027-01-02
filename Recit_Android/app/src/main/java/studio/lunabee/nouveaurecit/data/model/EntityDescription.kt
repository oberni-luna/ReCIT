package studio.lunabee.nouveaurecit.data.model

import studio.lunabee.nouveaurecit.data.ContentLanguage

/**
 * `EntityDescription` (iOS feature 0063): the line under an author's or a work's name, picked from the descriptions
 * inventaire.io relays from Wikidata.
 *
 * The order: the phone's language, the one `by-uris` is asked for; then French and English; and, when none of those
 * exist, the smallest language code — the server, asked for a language it has no description in, answers with another.
 */
object EntityDescription {
    /** The description to display, or `null` when the entity has none. */
    fun resolve(descriptions: Map<String, String>?, preferredLanguage: String = ContentLanguage.preferred): String? {
        if (descriptions == null) return null
        return listOf(preferredLanguage, "fr", "en").firstNotNullOfOrNull { descriptions[it]?.takeIf(String::isNotEmpty) }
            ?: descriptions.filterValues(String::isNotEmpty).minByOrNull { it.key }?.value
    }
}
