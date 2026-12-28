package com.pulsenews.app

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.pulsenews.app.data.local.PulseDatabase
import com.pulsenews.app.data.remote.ArticleExtractor
import com.pulsenews.app.data.remote.FeedDiscoveryService
import com.pulsenews.app.data.remote.RssNetworkService
import com.pulsenews.app.data.repository.NewsRepository
import okio.Path.Companion.toOkioPath

class PulseNewsApplication : Application(), SingletonImageLoader.Factory {

    lateinit var repository: NewsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = PulseDatabase.getInstance(this)
        val okHttp = RssNetworkService.defaultOkHttpClient()
        val networkService = RssNetworkService(okHttp)
        val discoveryService = FeedDiscoveryService(okHttp)
        val articleExtractor = ArticleExtractor(okHttp)
        repository = NewsRepository(
            appContext = this,
            sourceDao = database.rssSourceDao(),
            articleDao = database.articleDao(),
            networkService = networkService,
            discoveryService = discoveryService,
            articleExtractor = articleExtractor
        )
    }

    /**
     * Tuned Coil 3 global image cache (25% RAM + 50 MiB disk cache) so article hero images
     * and thumbnails appear instantaneously without re-decoding when scrolling or flipping cards.
     */
    override fun newImageLoader(context: PlatformContext): ImageLoader {
        return ImageLoader.Builder(context)
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("folio_image_cache").toOkioPath())
                    .maxSizeBytes(50L * 1024L * 1024L)
                    .build()
            }
            .crossfade(200)
            .build()
    }
}
