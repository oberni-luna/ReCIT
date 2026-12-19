package studio.lunabee.nouveaurecit.ui.network.activity

import android.os.Build
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

/**
 * `ActivityBackdrop`: the cover of « Le livre du mois », blurred and faint, tinting the top of Réseau up under
 * the bar, as the Fiche livre's header does. Drawn behind the list, so it stays put while the list scrolls.
 */
@Composable
internal fun ActivityBackdrop(imageUrl: String?, modifier: Modifier = Modifier) {
    if (imageUrl == null) return
    AsyncImage(
        model = imageUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxWidth()
            .height(BackdropHeight)
            .blur(BackdropBlur, BlurredEdgeTreatment.Unbounded)
            .alpha(BackdropAlpha),
    )
}

/**
 * The backdrop's cover for [featured], or `null` when there is none to draw: below Android 12, where nothing blurs,
 * Réseau keeps its plain ground rather than a sharp cover.
 */
internal fun activityBackdropUrl(featured: ActivityFeatured?): String? =
    featured?.entity?.imageUrl?.takeIf { it.isNotEmpty() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S }

private val BackdropHeight: Dp = 560.dp
private val BackdropBlur: Dp = 80.dp
private const val BackdropAlpha: Float = 0.1f
