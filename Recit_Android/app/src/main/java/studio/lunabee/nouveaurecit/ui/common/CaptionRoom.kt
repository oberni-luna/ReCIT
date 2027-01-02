package studio.lunabee.nouveaurecit.ui.common

/**
 * The room a Plein écran keeps for its caption, in pixels: [gap] under the picture, the caption, then [bottomInset]
 * clear of the navigation bar — a third of [screenHeight] at most, so the picture keeps its own third. A caption
 * taller than [maxCaptionHeight] scrolls.
 */
data class CaptionRoom(val screenHeight: Float, val gap: Float, val bottomInset: Float) {
    val maxCaptionHeight: Float get() = (screenHeight / 3f - gap - bottomInset).coerceAtLeast(0f)

    /** What the picture leaves free under it for a caption laid out [captionHeight] tall. */
    fun reserve(captionHeight: Int): Float = (gap + captionHeight + bottomInset).coerceAtMost(screenHeight / 3f)

    /** Whether a caption laid out [captionHeight] tall takes all it is allowed, and may be cut. */
    fun isFull(captionHeight: Int): Boolean = captionHeight > 0 && captionHeight >= maxCaptionHeight.toInt()
}
