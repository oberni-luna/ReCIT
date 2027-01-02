package studio.lunabee.nouveaurecit.data.donation

/**
 * `DonationTier`: the three amounts the donation sheet offers, smallest first, and the Google Play product
 * behind each, under iOS's identifiers. Consumables: a donation can be made again, and unlocks nothing.
 *
 * What a tier costs is Google Play's to say, per country: see [DonationPrice].
 */
enum class DonationTier(val productId: String) {
    Coffee("studio.lunabee.nouveaurecit.donation.coffee"),
    Paperback("studio.lunabee.nouveaurecit.donation.paperback"),
    Hardcover("studio.lunabee.nouveaurecit.donation.hardcover"),
    ;

    companion object {
        /** The tier the sheet opens on: the middle one. */
        val Preselected: DonationTier = Paperback

        /** The tier [productId] names, if it is one of ours. */
        fun of(productId: String): DonationTier? = entries.firstOrNull { it.productId == productId }
    }
}
