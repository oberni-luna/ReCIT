package studio.lunabee.nouveaurecit.ui.common.emptystate

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import studio.lunabee.nouveaurecit.R
import studio.lunabee.nouveaurecit.ui.common.FullScreenCaption

/**
 * iOS `EmptyStatePainting` (feature 0106): a Vilhelm Hammershøi painting hung on an empty screen, one per screen.
 * Each [image] is iOS's, from Wikimedia Commons, in the public domain, at 1600 px at most; its source is in
 * `docs/wiki/design-system/figma-library.md`. [aspectRatio] is its width over its height, for the frame to take its
 * shape before the image is decoded; [museum] is where it hangs, city included.
 */
enum class EmptyStatePainting(
    @param:DrawableRes val image: Int,
    @param:StringRes val title: Int,
    val year: Int,
    @param:StringRes val museum: Int,
    val aspectRatio: Float,
) {
    Strandgade(R.drawable.painting_strandgade, R.string.painting_strandgade_title, 1901, R.string.painting_museum_smk, 1600f / 1403f),
    Easel(R.drawable.painting_easel, R.string.painting_easel_title, 1912, R.string.painting_museum_getty, 1431f / 1600f),
    DrawingRoom(R.drawable.painting_drawing_room, R.string.painting_drawing_room_title, 1903, R.string.painting_museum_nationalmuseum, 1600f / 1306f),
    Letter(R.drawable.painting_letter, R.string.painting_letter_title, 1899, R.string.painting_museum_private, 799f / 903f),
    FourRooms(R.drawable.painting_four_rooms, R.string.painting_four_rooms_title, 1914, R.string.painting_museum_ordrupgaard, 1328f / 1600f),
    TallWindows(R.drawable.painting_tall_windows, R.string.painting_tall_windows_title, 1913, R.string.painting_museum_ordrupgaard, 1298f / 1600f),
    Sunbeams(R.drawable.painting_sunbeams, R.string.painting_sunbeams_title, 1900, R.string.painting_museum_ordrupgaard, 1371f / 1600f),
    ReadingLady(R.drawable.painting_reading_lady, R.string.painting_reading_lady_title, 1900, R.string.painting_museum_nationalmuseum, 1326f / 1600f),
    Rest(R.drawable.painting_rest, R.string.painting_rest_title, 1905, R.string.painting_museum_orsay, 1446f / 1600f),
    ;

    /** « Vilhelm Hammershøi, 1901 ». */
    val byline: String get() = "$ARTIST, $year"

    /** « Peinture : Repos, Vilhelm Hammershøi, 1905 »: what TalkBack reads for the framed painting, its credits included. */
    @Composable
    fun accessibilityLabel(): String =
        stringResource(R.string.empty_state_painting_accessibility_label, stringResource(title), ARTIST, year.toString())

    /** The legend under the painting in the Plein écran. */
    @Composable
    fun caption(): FullScreenCaption = FullScreenCaption(
        title = stringResource(title),
        byline = byline,
        provenance = stringResource(R.string.empty_state_painting_provenance, stringResource(museum)),
    )

    companion object {
        const val ARTIST: String = "Vilhelm Hammershøi"
        const val ARTIST_LIFESPAN: String = "(1864–1916)"
    }
}
