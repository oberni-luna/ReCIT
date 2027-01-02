package studio.lunabee.nouveaurecit.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import studio.lunabee.nouveaurecit.data.db.ItemRow
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.ShelfPalette
import studio.lunabee.nouveaurecit.designsystem.Spacing

/** A cover reserving its frame before the image lands, its title on parchment when there is none. */
@Composable
internal fun CarouselCover(row: ItemRow, width: Dp, height: Dp) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .shadow(elevation = 2.dp, shape = shape)
            .clip(shape)
            .background(ShelfPalette.Parchment),
    ) {
        if (!row.image.isNullOrEmpty()) {
            AsyncImage(model = row.image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Text(
                text = row.title,
                style = RecitTheme.typography.footnote200,
                color = ShelfPalette.LabelInk,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(Spacing.xSmall),
            )
        }
    }
}
