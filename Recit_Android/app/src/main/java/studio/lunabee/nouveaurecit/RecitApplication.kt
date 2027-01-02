package studio.lunabee.nouveaurecit

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader

class RecitApplication : Application(), SingletonImageLoader.Factory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.donations.start()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader = container.imageLoader(context)
}
