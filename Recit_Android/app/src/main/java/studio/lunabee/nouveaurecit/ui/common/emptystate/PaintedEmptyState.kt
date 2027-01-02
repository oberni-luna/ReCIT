package studio.lunabee.nouveaurecit.ui.common.emptystate

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import studio.lunabee.nouveaurecit.designsystem.PrimaryButton
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.SecondaryButton
import studio.lunabee.nouveaurecit.designsystem.Spacing

/**
 * How long an empty state waits before it shows. Room answers a beat after a screen opens or a sync ends: what it
 * then fills must not have been announced empty for a few frames.
 */
private const val APPEARANCE_DELAY_MILLIS: Long = 150

/**
 * iOS `PaintedEmptyStateView` (feature 0106): an empty screen's first view — a framed painting with its credits, a
 * title, a sentence, and up to two ways out. It is as tall as what it holds: the screen decides where it goes, a page
 * of its own being [PaintedEmptyStatePage]. `EmptyState` stays for the other absences (no result, an empty
 * Présentation). Without [showsPainting], the painting and its credits leave: Recherche, while the keyboard is up.
 */
@Composable
internal fun PaintedEmptyState(
    painting: EmptyStatePainting,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    primary: PaintedEmptyStateAction? = null,
    secondary: PaintedEmptyStateAction? = null,
    showsPainting: Boolean = true,
) {
    var hasSettled: Boolean by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(APPEARANCE_DELAY_MILLIS)
        hasSettled = true
    }
    val appearance: Float by animateFloatAsState(if (hasSettled) 1f else 0f, label = "emptyStateAppearance")
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = appearance }
            .padding(horizontal = Spacing.medium, vertical = Spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(visible = showsPainting) {
            FramedPainting(painting, Modifier.padding(bottom = Spacing.large))
        }
        PaintedEmptyStateWords(title, message)
        if (primary != null || secondary != null) PaintedEmptyStateButtons(primary, secondary)
    }
}

@Composable
private fun PaintedEmptyStateWords(title: String, message: String) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.small),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.small),
    ) {
        Text(
            text = title,
            style = RecitTheme.typography.title50,
            color = RecitTheme.colors.foregroundDefault,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = message,
            style = RecitTheme.typography.content300,
            color = RecitTheme.colors.foregroundSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

/** As wide as their titles, not as the screen. */
@Composable
private fun PaintedEmptyStateButtons(primary: PaintedEmptyStateAction?, secondary: PaintedEmptyStateAction?) {
    Column(
        modifier = Modifier.padding(top = Spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.sMedium),
    ) {
        if (primary != null) {
            PrimaryButton(text = primary.title, onClick = primary.onClick, modifier = Modifier.width(IntrinsicSize.Max).testTag(primary.testTag))
        }
        if (secondary != null) {
            SecondaryButton(text = secondary.title, onClick = secondary.onClick, modifier = Modifier.testTag(secondary.testTag))
        }
    }
}
