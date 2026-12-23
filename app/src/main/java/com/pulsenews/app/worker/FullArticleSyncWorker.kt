package com.pulsenews.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.pulsenews.app.PulseNewsApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Background WorkManager worker that automatically fetches and caches full readable article
 * bodies for recent RSS items so they open instantly in the in-app Reader without leaving the app.
 */
class FullArticleSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = coroutineScope {
        val app = applicationContext as? PulseNewsApplication ?: return@coroutineScope Result.success()
        val repository = app.repository
        val pending = repository.getArticlesNeedingFullContent(limit = 16)
        if (pending.isEmpty()) return@coroutineScope Result.success()

        val limiter = Semaphore(2)
        pending.map { article ->
            async(Dispatchers.IO) {
                limiter.withPermit {
                    runCatching { repository.extractFullArticle(article.id) }
                }
            }
        }.awaitAll()

        Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "pulsenews_full_article_sync"

        fun enqueue(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<FullArticleSyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    ExistingWorkPolicy.KEEP,
                    request
                )
        }
    }
}
