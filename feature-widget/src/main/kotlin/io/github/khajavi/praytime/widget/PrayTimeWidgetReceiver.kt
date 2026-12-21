package io.github.khajavi.praytime.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Glance App Widget Receiver for registering the PrayTime widget with the Android system.
 * Uses [FullWidgetRemoteViews] for full-height (>= 170dp) widgets on Android 12+ so all enabled
 * rows stay scrollable inside a root `ListView` with prev/next day navigation and auto-centering.
 */
class PrayTimeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayTimeWidget()

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            FullWidgetRemoteViews.ACTION_REFRESH -> {
                handleDayAction(context, intent, resetToToday = true, delta = 0)
                return
            }
            FullWidgetRemoteViews.ACTION_PREV_DAY -> {
                handleDayAction(context, intent, resetToToday = false, delta = -1)
                return
            }
            FullWidgetRemoteViews.ACTION_NEXT_DAY -> {
                handleDayAction(context, intent, resetToToday = false, delta = 1)
                return
            }
            FullWidgetRemoteViews.ACTION_LIST_ITEM_CLICK -> {
                when (intent.getStringExtra(FullWidgetRemoteViews.EXTRA_ROW_ACTION)) {
                    FullWidgetRemoteViews.ROW_ACTION_PREV_DAY ->
                        handleDayAction(context, intent, resetToToday = false, delta = -1)
                    FullWidgetRemoteViews.ROW_ACTION_NEXT_DAY ->
                        handleDayAction(context, intent, resetToToday = false, delta = 1)
                    else -> {
                        val launchIntent = context.packageManager
                            .getLaunchIntentForPackage(context.packageName)
                            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        if (launchIntent != null) {
                            context.startActivity(launchIntent)
                        }
                    }
                }
                return
            }
        }
        super.onReceive(context, intent)
    }

    private fun handleDayAction(
        context: Context,
        intent: Intent,
        resetToToday: Boolean,
        delta: Int
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    if (resetToToday) {
                        FullWidgetRemoteViews.setDayOffset(context, appWidgetId, 0)
                    } else if (delta != 0) {
                        FullWidgetRemoteViews.shiftDayOffset(context, appWidgetId, delta)
                    }
                    val manager = AppWidgetManager.getInstance(context)
                    FullWidgetRemoteViews.updateIfFull(context, manager, appWidgetId)
                } else {
                    FullWidgetRemoteViews.updateAll(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val glanceIds = appWidgetIds.filterNot { id ->
            FullWidgetRemoteViews.shouldUseNativeFullList(
                context,
                appWidgetManager.getAppWidgetOptions(id)
            )
        }.toIntArray()
        val nativeIds = appWidgetIds.filterNot { it in glanceIds }

        if (nativeIds.isNotEmpty()) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    nativeIds.forEach { id ->
                        FullWidgetRemoteViews.updateIfFull(context, appWidgetManager, id)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
        if (glanceIds.isNotEmpty()) {
            super.onUpdate(context, appWidgetManager, glanceIds)
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        if (FullWidgetRemoteViews.shouldUseNativeFullList(context, newOptions)) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    FullWidgetRemoteViews.updateIfFull(context, appWidgetManager, appWidgetId, newOptions)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        FullWidgetRemoteViews.clearWidgetState(context, appWidgetIds)
        super.onDeleted(context, appWidgetIds)
    }
}
