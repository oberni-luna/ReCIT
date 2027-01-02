package studio.lunabee.nouveaurecit.ui.support

import android.app.Activity
import androidx.activity.compose.LocalActivity
import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.util.Locale
import kotlinx.coroutines.CompletableDeferred
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.data.donation.DonationPrice
import studio.lunabee.nouveaurecit.data.donation.DonationTier
import studio.lunabee.nouveaurecit.designsystem.PrimaryButton
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SheetHeader
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.navigation.CoversTabs

/**
 * `SupportSheet`, « Faire un don »: where the money goes, the three amounts, the small print, and « Donner » pinned
 * under it all with the chosen price. A donation made or pending takes the form's place; one that failed adds a line
 * over the button; backing out of Google Play's sheet says nothing.
 *
 * The card that opens it only shows once the three prices are known, so there is always something to choose.
 */
@Composable
fun SupportSheet(viewModel: SupportViewModel) {
    val state: SupportSheetState = viewModel.sheet.collectAsStateWithLifecycle().value ?: return
    val prices: Map<DonationTier, DonationPrice> by viewModel.prices.collectAsStateWithLifecycle()
    val locale: Locale = LocalConfiguration.current.locales[0]
    val activity: Activity? = LocalActivity.current
    val activityRequest: CompletableDeferred<Activity>? by viewModel.activityRequest.collectAsStateWithLifecycle()

    LaunchedEffect(activityRequest, activity) {
        activity?.let { activityRequest?.complete(it) }
    }

    CoversTabs()
    ModalBottomSheet(
        onDismissRequest = viewModel::closeSheet,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = RecitTheme.colors.backgroundRaised,
        modifier = Modifier.testTag("e2e.support"),
    ) {
        Column(Modifier.fillMaxSize().padding(horizontal = Spacing.medium)) {
            SheetHeader(
                title = stringResource(R.string.support_sheet_title),
                closeLabel = stringResource(R.string.action_close),
                onClose = viewModel::closeSheet,
            )
            Crossfade(targetState = state.closing, modifier = Modifier.weight(1f), label = "support") { closing: SupportClosing? ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(top = Spacing.small, bottom = Spacing.large),
                    verticalArrangement = Arrangement.spacedBy(Spacing.large),
                ) {
                    SupportIllustration()
                    if (closing != null) {
                        SupportHeadline(closing.title, closing.detail, Modifier.testTag("e2e.support.closing"))
                    } else {
                        SupportHeadline(R.string.support_headline, R.string.support_tagline)
                        SupportSplitCard()
                        SupportAmountPicker(
                            selection = state.selection,
                            priceLabels = prices.mapValues { (_, price: DonationPrice) -> price.label(locale) },
                            onSelect = viewModel::select,
                        )
                        SupportSmallPrint()
                    }
                }
            }
            Column(Modifier.padding(vertical = Spacing.small), verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
                if (state.hasFailed) {
                    Text(
                        text = stringResource(R.string.support_failed),
                        style = RecitTheme.typography.footnote200,
                        color = RecitTheme.colors.foregroundError,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (state.closing == null) {
                    PrimaryButton(
                        text = stringResource(R.string.support_donate, prices[state.selection]?.label(locale).orEmpty()),
                        onClick = viewModel::donate,
                        isLoading = state.isDonating,
                        modifier = Modifier.testTag("e2e.support.donate"),
                    )
                } else {
                    PrimaryButton(
                        text = stringResource(R.string.action_close),
                        onClick = viewModel::closeSheet,
                        modifier = Modifier.testTag("e2e.support.close"),
                    )
                }
            }
        }
    }
}

@Composable
private fun SupportHeadline(@StringRes title: Int, @StringRes detail: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.small),
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = stringResource(title),
            style = RecitTheme.typography.title200,
            color = RecitTheme.colors.foregroundDefault,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(detail),
            style = RecitTheme.typography.content300,
            color = RecitTheme.colors.foregroundSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

/** A one-off, no subscription, the app whole either way, and Google Play's commission. */
@Composable
private fun SupportSmallPrint() {
    Row(
        modifier = Modifier.padding(horizontal = Spacing.small),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Icon(
            imageVector = Icons.Outlined.CheckCircle,
            contentDescription = null,
            tint = RecitTheme.colors.foregroundSecondary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = stringResource(R.string.support_reassurance),
            style = RecitTheme.typography.footnote200,
            color = RecitTheme.colors.foregroundSecondary,
        )
    }
}
