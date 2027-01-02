package studio.lunabee.nouveaurecit.ui.support

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.CornerRadius
import studio.lunabee.nouveaurecit.designsystem.PillButton
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing

/**
 * `SupportExLibrisCard`: the card at the top of the Profil that asks for a coffee. Night green, the app's
 * illustration spilling off its right edge, and the half that goes to inventaire.io said before anything is asked.
 *
 * The text keeps clear of the illustration by a fixed reserve: at large text sizes the card grows taller.
 */
@Composable
fun SupportExLibrisCard(onDonate: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(CornerRadius.roundedLarge)
    val ink: Color = RecitTheme.colors.foregroundInverse
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 2.dp, shape = shape)
            .clip(shape)
            .background(RecitTheme.colors.backgroundTintedInverse)
            .testTag("e2e.profile.support"),
    ) {
        Image(
            painter = painterResource(R.drawable.books_on_shelf),
            contentDescription = null,
            modifier = Modifier
                .matchParentSize()
                .wrapContentSize(Alignment.BottomEnd, unbounded = true)
                .offset(x = ART_OVERHANG_X, y = ART_OVERHANG_Y)
                .size(ART_SIDE),
        )
        Column(
            modifier = Modifier.padding(start = Spacing.medium, top = Spacing.medium, end = ART_RESERVE, bottom = Spacing.medium),
            verticalArrangement = Arrangement.spacedBy(Spacing.small),
        ) {
            Text(
                text = stringResource(R.string.support_card_title),
                style = RecitTheme.typography.content400Bold,
                color = ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.support_card_body), style = RecitTheme.typography.content300, color = ink)
            InventaireShare(ink)
            PillButton(
                text = stringResource(R.string.support_card_donate),
                onClick = onDonate,
                modifier = Modifier.padding(top = Spacing.xSmall).testTag("e2e.profile.support.donate"),
            )
        }
        IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).testTag("e2e.profile.support.dismiss")) {
            Icon(Icons.Outlined.Cancel, contentDescription = stringResource(R.string.support_card_dismiss), tint = ink)
        }
    }
}

/** « 50 % pour inventaire.io », with its logo, on a veil of the card's own ink. */
@Composable
private fun InventaireShare(ink: Color) {
    Row(
        modifier = Modifier
            .background(ink.copy(alpha = 0.14f), CircleShape)
            .padding(start = Spacing.xSmall, top = Spacing.xSmall, end = Spacing.small, bottom = Spacing.xSmall),
        horizontalArrangement = Arrangement.spacedBy(Spacing.xSmall),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painter = painterResource(R.drawable.inventaire_io),
            contentDescription = null,
            modifier = Modifier.size(LOGO_SIDE).clip(RoundedCornerShape(CornerRadius.minimal)),
        )
        Text(stringResource(R.string.support_card_share), style = RecitTheme.typography.caption200, color = ink)
    }
}

private val ART_SIDE: Dp = 190.dp
private val ART_OVERHANG_X: Dp = 40.dp
private val ART_OVERHANG_Y: Dp = 15.dp

/** What the text leaves to the illustration on its right. */
private val ART_RESERVE: Dp = 128.dp
private val LOGO_SIDE: Dp = 18.dp
