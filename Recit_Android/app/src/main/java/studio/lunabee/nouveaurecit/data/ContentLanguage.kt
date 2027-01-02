package studio.lunabee.nouveaurecit.data

import android.os.LocaleList
import java.util.Locale

/**
 * `ContentLanguage` (iOS feature 0063): the language inventaire.io is asked to answer in — names, titles,
 * descriptions, Wikipedia summaries, search results. It is the phone's, whatever the app is translated in: the app's
 * own words follow [TextLocale].
 *
 * Read from the phone's list of languages rather than `Locale.getDefault()`, which Android narrows to the ones the app
 * has strings for: on a phone in Japanese then English it answers English, where Wikidata has a Japanese name.
 *
 * What the store holds stays in the language it was fetched in until the entity is fetched again.
 */
object ContentLanguage {
    /** French when the phone names no language, as the app always read. */
    private const val FALLBACK: String = "fr"

    /** The phone's first language, as a bare code — `en` for `en-FR`, `pt` for `pt-BR`. */
    val preferred: String get() = code(phoneLocale()) ?: FALLBACK

    /** The language code of [locale], `null` when it names none. Read from the tag: `Locale.language` can still answer `iw` for `he`. */
    fun code(locale: Locale?): String? =
        locale?.toLanguageTag()?.substringBefore('-')?.lowercase()?.takeIf { it.isNotEmpty() && it != "und" }

    private fun phoneLocale(): Locale? {
        // `null` in the unit tests, where the Android classes are stubs.
        val phone: LocaleList? = LocaleList.getDefault()
        return phone?.get(0) ?: Locale.getDefault()
    }
}
