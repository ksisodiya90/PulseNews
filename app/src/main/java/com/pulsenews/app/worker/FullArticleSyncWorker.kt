package com.pulsenews.app.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.pulsenews.app.PulseNewsApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/**
 * Background WorkManager worker that pre-downloads full readable articles for offline reading
 * and commutes. Respects the user's Wi-Fi-only preference (NetworkType.UNMETERED) and supports
 * deeper on-demand Commute Pack downloads.
 */
class FullArticleSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = coroutineScope {
        val app = applicationContext as? PulseNewsApplication ?: return@coroutineScope Result.success()
        val repository = app.repository
        val limit = inputData.getInt(KEY_LIMIT, DEFAULT_LIMIT).coerceIn(6, 40)
        val pending = repository.getArticlesNeedingFullContent(limit = limit)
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
        private const val KEY_LIMIT = "extract_limit"
        private const val DEFAULT_LIMIT = 18

        fun enqueue(
            context: Context,
            wifiOnly: Boolean = false,
            limit: Int = DEFAULT_LIMIT,
            replaceExisting: Boolean = false
        ) {
            val networkType = if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(networkType)
                .build()

            val request = OneTimeWorkRequestBuilder<FullArticleSyncWorker>()
                .setConstraints(constraints)
                .setInputData(workDataOf(KEY_LIMIT to limit))
                .build()

            WorkManager.getInstance(context.applicationContext)
                .enqueueUniqueWork(
                    UNIQUE_WORK_NAME,
                    if (replaceExisting) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
                    request
                )
        }
    }
}
