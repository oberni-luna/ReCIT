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
        val currency: Currency = Currency.getInstance(currencyCode)
        format.currency = currency
        // The format keeps the digits of the region's own currency: without cents, 4,99 € would read « 5 € » in Senegal.
        val fractionDigits: Int = if (amountMicros % MICROS_PER_UNIT == 0L) 0 else currency.defaultFractionDigits
        format.minimumFractionDigits = fractionDigits
        format.maximumFractionDigits = fractionDigits
        return format.format(BigDecimal.valueOf(amountMicros, MICROS_SCALE))
    }

    private companion object {
        const val MICROS_PER_UNIT: Long = 1_000_000
        const val MICROS_SCALE: Int = 6
    }
}
