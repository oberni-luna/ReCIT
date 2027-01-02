package studio.lunabee.nouveaurecit.ui.support

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import studio.lunabee.nouveaurecit.R

/** `SupportIllustration`: the app icon's books on their shelf, over the watercolour wash iOS paints its étagères on. */
@Composable
internal fun SupportIllustration(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth().height(ART_SIDE), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.shelf_wash),
            contentDescription = null,
            alpha = 0.92f,
            modifier = Modifier.widthIn(max = WASH_WIDTH),
        )
        Image(painter = painterResource(R.drawable.books_on_shelf), contentDescription = null, modifier = Modifier.size(ART_SIDE))
    }
}

private val ART_SIDE: Dp = 176.dp
private val WASH_WIDTH: Dp = 330.dp
