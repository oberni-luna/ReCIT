package studio.lunabee.nouveaurecit.data

import java.util.Locale

/**
 * The locale the app's own words are written in: the phone's when the app is translated in its language — French in
 * `res/values`, English in `res/values-en` — and French otherwise, as the resources resolve. Language names, months and
 * dates are spelt in it, so that a date never sits in one language inside a sentence in another. A book's content
 * follows [ContentLanguage] instead, as on iOS (0063).
 */
object TextLocale {
    /** The languages of `res/values` and `res/values-en`, `res/xml/locales_config.xml`'s. */
    private val translated: Set<String> = setOf("fr", "en")

    /** Read at each call: the language can change while the app runs. */
    val current: Locale get() = of(Locale.getDefault())

    fun of(phone: Locale): Locale = if (phone.language in translated) phone else Locale.FRENCH
}
