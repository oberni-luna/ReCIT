package studio.lunabee.nouveaurecit.data.donation

import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/** What Google Play asks for a tier: an amount in millionths of [currencyCode], an ISO 4217 code. */
data class DonationPrice(val amountMicros: Long, val currencyCode: String) {
    /** « 5 € » rather than « 5,00 € »; a price that does have cents keeps them, « 4,99 € ». */
    fun label(locale: Locale): String {
        val format: NumberFormat = NumberFormat.getCurrencyInstance(locale)
        format.currency = Currency.getInstance(currencyCode)
        if (amountMicros % MICROS_PER_UNIT == 0L) {
            format.minimumFractionDigits = 0
            format.maximumFractionDigits = 0
        }
        return format.format(BigDecimal.valueOf(amountMicros, MICROS_SCALE))
    }

    private companion object {
        const val MICROS_PER_UNIT: Long = 1_000_000
        const val MICROS_SCALE: Int = 6
    }
}
