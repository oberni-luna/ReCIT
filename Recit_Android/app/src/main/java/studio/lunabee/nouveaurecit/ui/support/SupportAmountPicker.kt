package studio.lunabee.nouveaurecit.ui.support

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.donation.DonationTier
import studio.lunabee.nouveaurecit.designsystem.CornerRadius
import studio.lunabee.nouveaurecit.designsystem.RecitColors
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing

/** `SupportAmountPicker`: « Choisir un montant », the three amounts side by side as equal tiles. */
@Composable
internal fun SupportAmountPicker(
    selection: DonationTier,
    priceLabels: Map<DonationTier, String>,
    onSelect: (DonationTier) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Text(
            text = stringResource(R.string.support_amounts),
            style = RecitTheme.typography.caption200,
            color = RecitTheme.colors.foregroundSecondary,
            modifier = Modifier.semantics { heading() },
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            priceLabels.forEach { (tier: DonationTier, price: String) ->
                SupportAmountTile(
                    price = price,
                    caption = stringResource(tier.caption),
                    isSelected = tier == selection,
                    onClick = { onSelect(tier) },
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                )
            }
        }
    }
}

/** `SupportAmountTile`: the price over what it buys. Chosen, it takes the primary button's couple of colours. */
@Composable
private fun SupportAmountTile(
    price: String,
    caption: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors: RecitColors = RecitTheme.colors
    val shape = RoundedCornerShape(CornerRadius.rounded)
    Column(
        modifier = modifier
            .clip(shape)
            .background(if (isSelected) colors.backgroundTintedInverse else Color.Transparent)
            .border(1.dp, if (isSelected) Color.Transparent else colors.borderDefault, shape)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = Spacing.xSmall, vertical = Spacing.sMedium),
        verticalArrangement = Arrangement.spacedBy(Spacing.xxSmall, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = price,
            style = RecitTheme.typography.title50,
            color = if (isSelected) colors.foregroundTintedInverse else colors.foregroundDefault,
            textAlign = TextAlign.Center,
        )
        Text(
            text = caption,
            style = RecitTheme.typography.footnote200,
            color = if (isSelected) colors.foregroundTintedInverse else colors.foregroundSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

/** What each amount is worth, in things a reader buys. */
@get:StringRes
private val DonationTier.caption: Int
    get() = when (this) {
        DonationTier.Coffee -> R.string.support_tier_coffee
        DonationTier.Paperback -> R.string.support_tier_paperback
        DonationTier.Hardcover -> R.string.support_tier_hardcover
    }
