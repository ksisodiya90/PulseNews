package com.pulsenews.app

import android.app.Application
import com.pulsenews.app.data.local.PulseDatabase
import com.pulsenews.app.data.remote.ArticleExtractor
import com.pulsenews.app.data.remote.FeedDiscoveryService
import com.pulsenews.app.data.remote.RssNetworkService
import com.pulsenews.app.data.repository.NewsRepository

class PulseNewsApplication : Application() {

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
}
