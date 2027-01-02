package studio.lunabee.nouveaurecit.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.Spacing
import studio.lunabee.nouveaurecit.designsystem.ThumbnailSize

private val LogoSide: Dp = 28.dp
private val LogoShape: Shape = RoundedCornerShape(6.dp)

/**
 * `ExternalLinkRow`: a row leaving the app for a site, opened in the phone's browser — the site's [logo],
 * what it is for, and an arrow pointing out. Figma `Cell / External Link`. A phone without a browser does
 * nothing. The logo sits in a column as wide as a friend's picture, so the title lines up with the names of the
 * rows above it. It draws no background: the caller's card does.
 */
@Composable
internal fun ExternalLinkRow(title: String, subtitle: String, @DrawableRes logo: Int, url: String) {
    val uriHandler: UriHandler = LocalUriHandler.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { runCatching { uriHandler.openUri(url) } }
            .padding(horizontal = Spacing.medium, vertical = Spacing.sMedium),
        horizontalArrangement = Arrangement.spacedBy(Spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(ThumbnailSize.Medium.width), contentAlignment = Alignment.Center) {
            // The hairline gives a white logo an edge on a white cell.
            Image(
                painter = painterResource(logo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(LogoSide).clip(LogoShape).border(1.dp, RecitTheme.colors.borderDefault, LogoShape),
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xxSmall)) {
            Text(title, style = RecitTheme.typography.content400Bold, color = RecitTheme.colors.foregroundDefault)
            Text(subtitle, style = RecitTheme.typography.footnote200, color = RecitTheme.colors.foregroundSecondary)
        }
        Icon(Icons.Filled.ArrowOutward, contentDescription = null, tint = RecitTheme.colors.foregroundSecondary)
    }
}
