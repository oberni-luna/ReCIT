package studio.lunabee.nouveaurecit.ui.support

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.CornerRadius
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.profile.AppIconTile

/** `SupportSplitCard`: where a donation goes, in two halves. Neither is tinted: 50 / 50 has no favourite side. */
@Composable
internal fun SupportSplitCard(modifier: Modifier = Modifier) {
    val borderColor = RecitTheme.colors.borderDefault
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .border(1.dp, borderColor, RoundedCornerShape(CornerRadius.rounded)),
    ) {
        SupportSplitHalf(name = "Ex-libris", detail = R.string.support_split_app, modifier = Modifier.weight(1f)) {
            AppIconTile(size = LOGO_SIDE)
        }
        VerticalDivider(color = borderColor)
        SupportSplitHalf(name = "inventaire.io", detail = R.string.support_split_inventaire, modifier = Modifier.weight(1f)) {
            Image(
                painter = painterResource(R.drawable.inventaire_io),
                contentDescription = null,
                modifier = Modifier.size(LOGO_SIDE).clip(RoundedCornerShape(CornerRadius.medium)),
            )
        }
    }
}

/** `SupportSplitHalf`: a logo and its share, the name — never translated — and what that half pays for. */
@Composable
private fun SupportSplitHalf(
    name: String,
    @StringRes detail: Int,
    modifier: Modifier = Modifier,
    logo: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {}.padding(Spacing.medium),
        verticalArrangement = Arrangement.spacedBy(Spacing.xSmall),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.small), verticalAlignment = Alignment.CenterVertically) {
            logo()
            Text(
                text = NumberFormat.getPercentInstance(LocalConfiguration.current.locales[0]).format(SHARE),
                style = RecitTheme.typography.title50,
                color = RecitTheme.colors.foregroundTinted,
            )
        }
        Text(name, style = RecitTheme.typography.content400Bold, color = RecitTheme.colors.foregroundDefault)
        Text(stringResource(detail), style = RecitTheme.typography.footnote200, color = RecitTheme.colors.foregroundSecondary)
    }
}

private const val SHARE: Double = 0.5
private val LOGO_SIDE: Dp = 32.dp
