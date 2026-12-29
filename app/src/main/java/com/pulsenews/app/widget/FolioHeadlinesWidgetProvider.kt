package com.pulsenews.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.pulsenews.app.MainActivity
import com.pulsenews.app.PulseNewsApplication
import com.pulsenews.app.R
import com.pulsenews.app.data.local.PulseDatabase
import com.pulsenews.app.ui.util.Formatters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Lightweight, zero-bloat Material 3 Home Screen Headlines Widget displaying the top 4 cached
 * stories from Folio with 1-tap open into the app and instant refresh support.
 */
class FolioHeadlinesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        scope.launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_REFRESH) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastManualRefreshElapsedMs < REFRESH_COOLDOWN_MS) return
            lastManualRefreshElapsedMs = now

            val pendingResult = goAsync()
            scope.launch {
                try {
                    val app = context.applicationContext as? PulseNewsApplication
                    runCatching { app?.repository?.refreshAllFeeds() }
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(ComponentName(context, FolioHeadlinesWidgetProvider::class.java))
                    if (ids.isNotEmpty()) {
                        updateWidgets(context, mgr, ids)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_REFRESH = "com.pulsenews.app.ACTION_WIDGET_REFRESH"
        private const val REFRESH_COOLDOWN_MS = 10_000L
        @Volatile
        private var lastManualRefreshElapsedMs = 0L
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        private val ROW_IDS = intArrayOf(
            R.id.widget_story_1,
            R.id.widget_story_2,
            R.id.widget_story_3,
            R.id.widget_story_4
        )
        private val TITLE_IDS = intArrayOf(
            R.id.widget_title_1,
            R.id.widget_title_2,
            R.id.widget_title_3,
            R.id.widget_title_4
        )
        private val META_IDS = intArrayOf(
            R.id.widget_meta_1,
            R.id.widget_meta_2,
            R.id.widget_meta_3,
            R.id.widget_meta_4
        )

        fun requestUpdateAll(context: Context) {
            scope.launch {
                runCatching {
                    val mgr = AppWidgetManager.getInstance(context)
                    val ids = mgr.getAppWidgetIds(ComponentName(context, FolioHeadlinesWidgetProvider::class.java))
                    if (ids.isNotEmpty()) {
                        updateWidgets(context, mgr, ids)
                    }
                }
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val dao = PulseDatabase.getInstance(context).articleDao()
            val topArticles = runCatching {
                dao.observeAllArticles().first().take(4)
            }.getOrDefault(emptyList())

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_folio_headlines)

                // Tap header to launch Folio Today
                val openAppIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val openAppPending = PendingIntent.getActivity(
                    context,
                    100 + widgetId,
                    openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_header, openAppPending)

                // Tap Flip button on widget header to jump straight to Flip Mode
                val openFlipIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(MainActivity.EXTRA_START_ROUTE, "flip")
                }
                val openFlipPending = PendingIntent.getActivity(
                    context,
                    200 + widgetId,
                    openFlipIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_flip_btn, openFlipPending)

                // Tap Refresh button to sync live feeds
                val refreshIntent = Intent(context, FolioHeadlinesWidgetProvider::class.java).apply {
                    action = ACTION_WIDGET_REFRESH
                }
                val refreshPending = PendingIntent.getBroadcast(
                    context,
                    300 + widgetId,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

                if (topArticles.isEmpty()) {
                    views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    ROW_IDS.forEach { views.setViewVisibility(it, View.GONE) }
                } else {
                    views.setViewVisibility(R.id.widget_empty, View.GONE)
                    for (i in ROW_IDS.indices) {
                        val article = topArticles.getOrNull(i)
                        if (article != null) {
                            views.setViewVisibility(ROW_IDS[i], View.VISIBLE)
                            views.setTextViewText(TITLE_IDS[i], article.title)
                            views.setTextViewText(
                                META_IDS[i],
                                "${article.sourceTitle} · ${Formatters.relativeTime(article.publishedAt)}"
                            )
                            val storyIntent = Intent(context, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(MainActivity.EXTRA_ARTICLE_ID, article.id)
                            }
                            val storyPending = PendingIntent.getActivity(
                                context,
                                1000 + widgetId * 10 + i,
                                storyIntent,
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                            )
                            views.setOnClickPendingIntent(ROW_IDS[i], storyPending)
                        } else {
                            views.setViewVisibility(ROW_IDS[i], View.GONE)
                        }
                    }
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
