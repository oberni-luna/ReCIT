package studio.lunabee.nouveaurecit.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing

/** The height of the back button the folded name stands beside. */
private val FoldedHeight: Dp = 48.dp

/** What is left of it once the name is gone too: the tabs then stand beside the back button. */
private val CompactHeight: Dp = 8.dp

/** How much sooner than the fold the tagline and the promise are gone, before the fields reach their place. */
private const val FADING_PACE: Float = 3f

/**
 * `AuthWallHeadline`: the welcome's name, tagline and promise, which stay over the form. Folded, only the name
 * is left, at the size of a bar's title, and nothing at all once [compacting]. The three lines are always laid out at the same distances: folding
 * fades the last two and takes back their room.
 */
@Composable
fun AuthWallHeadline(folding: () -> Float, compacting: () -> Float, modifier: Modifier = Modifier) {
    val foldedScale: Float = RecitTheme.typography.title50.fontSize.value / RecitTheme.typography.title200.fontSize.value
    Column(
        modifier = modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val placeable: Placeable = measurable.measure(constraints)
                val foldedHeight: Int = lerp(FoldedHeight.roundToPx(), CompactHeight.roundToPx(), compacting())
                layout(placeable.width, lerp(placeable.height, foldedHeight, folding())) { placeable.place(0, 0) }
            }
            .padding(horizontal = Spacing.medium),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xSmall),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = FoldedHeight)) {
            Text(
                stringResource(R.string.welcome_app_name),
                style = RecitTheme.typography.title200,
                color = RecitTheme.colors.foregroundDefault,
                modifier = Modifier
                    .semantics { heading() }
                    .graphicsLayer {
                        val scale: Float = lerp(1f, foldedScale, folding())
                        scaleX = scale
                        scaleY = scale
                        alpha = 1 - compacting()
                    },
            )
        }
        Text(
            stringResource(R.string.welcome_tagline),
            style = RecitTheme.typography.content300,
            color = RecitTheme.colors.foregroundTinted,
            textAlign = TextAlign.Center,
            modifier = Modifier.foldedAway(folding),
        )
        Text(
            stringResource(R.string.welcome_pitch),
            style = RecitTheme.typography.content400,
            color = RecitTheme.colors.foregroundDefault,
            textAlign = TextAlign.Center,
            modifier = Modifier.foldedAway(folding).padding(horizontal = Spacing.small, vertical = Spacing.sMedium),
        )
    }
}

private fun Modifier.foldedAway(folding: () -> Float): Modifier =
    graphicsLayer { alpha = (1 - folding() * FADING_PACE).coerceAtLeast(0f) }
