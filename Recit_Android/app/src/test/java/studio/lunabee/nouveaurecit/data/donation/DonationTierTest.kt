package studio.lunabee.nouveaurecit.data.donation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** `DonationTierTests`: the three amounts, and the Google Play products behind them. */
class DonationTierTest {
    @Test
    fun theSheetOffersThreeAmountsSmallestFirstAndOpensOnTheMiddleOne() {
        assertEquals(listOf(DonationTier.Coffee, DonationTier.Paperback, DonationTier.Hardcover), DonationTier.entries)
        assertEquals(DonationTier.Paperback, DonationTier.Preselected)
    }

    @Test
    fun theProductsAreTheOnesOfIos() {
        assertEquals(
            listOf(
                "studio.lunabee.nouveaurecit.donation.coffee",
                "studio.lunabee.nouveaurecit.donation.paperback",
                "studio.lunabee.nouveaurecit.donation.hardcover",
            ),
            DonationTier.entries.map { it.productId },
        )
    }

    @Test
    fun everyTierFindsItselfBackFromItsProduct() {
        DonationTier.entries.forEach { tier -> assertEquals(tier, DonationTier.of(tier.productId)) }
    }

    @Test
    fun aProductThatIsNotOursNamesNoTier() {
        assertNull(DonationTier.of("studio.lunabee.other"))
    }
}
