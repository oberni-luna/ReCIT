package studio.lunabee.nouveaurecit.data.shelves

/**
 * `SpineStripLoader`'s pure half: a spine is painted from the leftmost [WIDTH] pixels of its cover, at full height,
 * and its title is written in dark ink when that strip is bright enough, else in white.
 */
object SpineStrip {
    /** Width, in pixels, of the cover sliver the spine is painted from. */
    const val WIDTH: Int = 10

    /** Luminance above which a dark title reads best. */
    const val DARK_TITLE_THRESHOLD: Double = 0.6

    /** How many pixels of a cover [imageWidth] wide the strip takes. */
    fun cropWidth(imageWidth: Int): Int = minOf(WIDTH, imageWidth.coerceAtLeast(1))

    /** Rec. 709 luminance of a colour whose channels run 0–255. */
    fun luminance(red: Int, green: Int, blue: Int): Double = (0.2126 * red + 0.7152 * green + 0.0722 * blue) / 255

    fun titleIsDark(luminance: Double): Boolean = luminance > DARK_TITLE_THRESHOLD
}
