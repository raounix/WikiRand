package app.wikirand

import android.app.Application
import app.wikirand.data.Store
import app.wikirand.data.Wiki
import app.wikirand.widget.WidgetUpdater
import coil.ImageLoader
import coil.ImageLoaderFactory
import okhttp3.OkHttpClient

class WikiRandApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
        WidgetUpdater.schedule(this)
    }

    // upload.wikimedia.org answers 403 to generic clients such as OkHttp's default
    // User-Agent, so images are requested with the app's own one.
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .okHttpClient {
            OkHttpClient.Builder()
                .addInterceptor { chain ->
                    chain.proceed(chain.request().newBuilder().header("User-Agent", Wiki.USER_AGENT).build())
                }
                .build()
        }
        .crossfade(true)
        .build()
}
