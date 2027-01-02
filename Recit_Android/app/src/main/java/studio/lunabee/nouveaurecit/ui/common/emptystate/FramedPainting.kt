package studio.lunabee.nouveaurecit.ui.common.emptystate

import android.content.Context
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import studio.lunabee.nouveaurecit.designsystem.PaintingPalette
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.ui.common.FullScreenCoverDialog
import studio.lunabee.nouveaurecit.ui.common.FullScreenPicture

/** The largest box the frame and its shadow take. */
private val MaximumWidth: Dp = 361.dp
private val MaximumHeight: Dp = 200.dp

/** Room around the frame for its shadow. */
private val ShadowMargin: Dp = 7.dp

/**
 * iOS `FramedPaintingView`: [painting] in its mat and frame, its credits underneath. The frame hugs the painting's
 * proportions inside a 361 × 200 dp box and shrinks with the width it is offered; the image is decoded at the size it
 * is drawn at. A tap opens the painting alone in the Plein écran. TalkBack reads the whole as one button.
 */
@Composable
internal fun FramedPainting(painting: EmptyStatePainting, modifier: Modifier = Modifier) {
    var showsFullScreen: Boolean by rememberSaveable { mutableStateOf(false) }
    val picture: FullScreenPicture = FullScreenPicture.Resource(painting.image)
    val label: String = painting.accessibilityLabel()
    val context: Context = LocalContext.current
    val request: ImageRequest = remember(context, picture) {
        ImageRequest.Builder(context).data(painting.image).memoryCacheKey(picture.memoryCacheKey).build()
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.small)) {
        Box(
            Modifier
                .sizeIn(maxWidth = MaximumWidth, maxHeight = MaximumHeight)
                .padding(ShadowMargin)
                .clearAndSetSemantics {
                    contentDescription = label
                    role = Role.Button
                    testTag = "e2e.emptyState.painting"
                    onClick {
                        showsFullScreen = true
                        true
                    }
                }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { showsFullScreen = true }
                .paintingFrame(),
        ) {
            AsyncImage(
                model = request,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.aspectRatio(painting.aspectRatio).border(1.dp, PaintingPalette.MatBevel),
            )
        }
        PaintingCredits(painting)
    }
    if (showsFullScreen) {
        FullScreenCoverDialog(
            picture = picture,
            contentDescription = stringResource(painting.title),
            onDismiss = { showsFullScreen = false },
            caption = painting.caption(),
        )
    }
}

/** The title in italic with its year, then the painter. TalkBack has read them already, on the painting. */
@Composable
private fun PaintingCredits(painting: EmptyStatePainting) {
    val title: String = stringResource(painting.title)
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(title) }
            append(", ${painting.year}\n${EmptyStatePainting.ARTIST} ${EmptyStatePainting.ARTIST_LIFESPAN}")
        },
        style = RecitTheme.typography.footnote200,
        color = RecitTheme.colors.foregroundSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.clearAndSetSemantics {},
    )
}
