package studio.lunabee.nouveaurecit.data

import org.junit.rules.ExternalResource
import java.util.Locale

/** Sets the phone's language for a test, and gives the machine's back after it. */
class PhoneLocaleRule(private val locale: Locale) : ExternalResource() {
    private val machine: Locale = Locale.getDefault()

    override fun before() = Locale.setDefault(locale)

    override fun after() = Locale.setDefault(machine)
}
