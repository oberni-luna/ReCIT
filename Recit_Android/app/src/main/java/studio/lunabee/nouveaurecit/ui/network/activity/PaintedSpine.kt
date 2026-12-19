package studio.lunabee.nouveaurecit.ui.network.activity

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import studio.lunabee.nouveaurecit.data.shelves.SpineStrip
import studio.lunabee.nouveaurecit.designsystem.RecitTheme
import studio.lunabee.nouveaurecit.designsystem.ShelfPalette

/**
 * `PaintedBookView` + `ShelfBookTitle`, standing: a spine painted from a narrow strip of the cover at [imageUrl],
 * its [title] written along it, bottom to top, in the ink the strip calls for. Parchment while the cover loads, and
 * for a book without one.
 */
@Composable
internal fun PaintedSpine(imageUrl: String?, title: String, width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val strip: PaintedStrip? = rememberPaintedStrip(imageUrl)
    val shape: Shape = RoundedCornerShape(1.dp)
    Box(
        modifier = modifier
            .size(width, height)
            .shadow(elevation = 2.dp, shape = shape)
            .clip(shape)
            .background(ShelfPalette.Parchment),
        contentAlignment = Alignment.Center,
    ) {
        if (strip != null) {
            Canvas(Modifier.fillMaxSize()) {
                drawImage(
                    image = strip.image,
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                    filterQuality = FilterQuality.Medium,
                )
            }
        }
        Text(
            text = title,
            style = RecitTheme.typography.footnote200Bold,
            color = strip?.ink ?: ShelfPalette.ParchmentInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.requiredWidth((height - TitleInset).coerceAtLeast(MinimumTitleWidth)).rotate(-90f),
        )
    }
}

/** The strip a spine is painted with, and the ink its title takes on it. */
private class PaintedStrip(val image: ImageBitmap, val ink: Color)

/** `SpineStripLoader.strip(forEditionUri:url:)`: the cover read through Coil's cache, cut to its leftmost pixels. */
@Composable
private fun rememberPaintedStrip(imageUrl: String?): PaintedStrip? {
    val context: Context = LocalContext.current
    var strip: PaintedStrip? by remember(imageUrl) { mutableStateOf(null) }
    LaunchedEffect(imageUrl) {
        if (imageUrl.isNullOrEmpty()) return@LaunchedEffect
        // Software pixels: the ink is read off them.
        val request: ImageRequest = ImageRequest.Builder(context).data(imageUrl).allowHardware(false).size(SourceSize).build()
        val result: SuccessResult = context.imageLoader.execute(request) as? SuccessResult ?: return@LaunchedEffect
        strip = withContext(Dispatchers.Default) { paint(result.image.toBitmap()) }
    }
    return strip
}

private fun paint(cover: Bitmap): PaintedStrip {
    val sliver: Bitmap = Bitmap.createBitmap(cover, 0, 0, SpineStrip.cropWidth(cover.width), cover.height.coerceAtLeast(1))
    val average: Int = Bitmap.createScaledBitmap(sliver, 1, 1, true).getPixel(0, 0)
    val luminance: Double = SpineStrip.luminance(
        red = android.graphics.Color.red(average),
        green = android.graphics.Color.green(average),
        blue = android.graphics.Color.blue(average),
    )
    return PaintedStrip(sliver.asImageBitmap(), if (SpineStrip.titleIsDark(luminance)) ShelfPalette.SpineInk else Color.White)
}

/** The longest side the cover is decoded at: a spine needs only its leftmost pixels. */
private const val SourceSize: Int = 360
private val TitleInset: Dp = 12.dp
private val MinimumTitleWidth: Dp = 10.dp
