package studio.lunabee.nouveaurecit.ui.auth

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextAlign
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.network.ApiService

private const val SITE_NAME: String = "inventaire.io"

/** A small line about who hosts the account, its « inventaire.io » a link to the site. */
@Composable
fun InventaireFootnote(text: String, modifier: Modifier = Modifier) {
    val linkStyles = TextLinkStyles(SpanStyle(color = RecitTheme.colors.foregroundTinted))
    Text(
        text = buildAnnotatedString {
            append(text)
            val start: Int = text.indexOf(SITE_NAME)
            if (start >= 0) addLink(LinkAnnotation.Url(ApiService.BASE_URL, linkStyles), start, start + SITE_NAME.length)
        },
        style = RecitTheme.typography.footnote200,
        color = RecitTheme.colors.foregroundSecondary,
        textAlign = TextAlign.Center,
        modifier = modifier,
    )
}
