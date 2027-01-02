package studio.lunabee.nouveaurecit.ui.common

import androidx.annotation.DrawableRes

/** iOS `FullScreenCoverSource`: what the Plein écran shows — a picture at an address, or one shipped with the app. */
sealed interface FullScreenPicture {
    /**
     * The memory-cache key the picture a Plein écran opens from is stored under, so that the Plein écran can
     * draw it on its first frame while the full-size image loads.
     */
    val memoryCacheKey: String

    data class Remote(val url: String) : FullScreenPicture {
        override val memoryCacheKey: String get() = "full-screen:$url"
    }

    data class Resource(@param:DrawableRes val id: Int) : FullScreenPicture {
        override val memoryCacheKey: String get() = "full-screen:resource:$id"
    }
}
