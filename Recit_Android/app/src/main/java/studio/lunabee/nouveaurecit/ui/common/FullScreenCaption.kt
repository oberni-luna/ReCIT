package studio.lunabee.nouveaurecit.ui.common

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing

/**
 * iOS `FullScreenCoverCaption`: the legend under a picture in the Plein écran — its [title], who made it and when
 * (« Vilhelm Hammershøi, 1901 »), and where it comes from (« Nationalmuseum, Stockholm · domaine public »).
 */
data class FullScreenCaption(val title: String, val byline: String, val provenance: String)

/** iOS `FullScreenCoverCaptionView`: three centred lines over the veil, read by TalkBack as one; it [scrolls] when they are cut. */
@Composable
internal fun FullScreenCaptionText(caption: FullScreenCaption, scrolls: Boolean, modifier: Modifier = Modifier) {
    val scrollState: ScrollState = rememberScrollState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(if (scrolls) Modifier.verticalScroll(scrollState) else Modifier)
            .padding(horizontal = Spacing.large)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.xSmall),
    ) {
        Text(
            text = caption.title,
            style = RecitTheme.typography.content300.copy(fontStyle = FontStyle.Italic),
            color = RecitTheme.colors.foregroundDefault,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "${caption.byline}\n${caption.provenance}",
            style = RecitTheme.typography.footnote200,
            color = RecitTheme.colors.foregroundSecondary,
            textAlign = TextAlign.Center,
        )
    }
}
