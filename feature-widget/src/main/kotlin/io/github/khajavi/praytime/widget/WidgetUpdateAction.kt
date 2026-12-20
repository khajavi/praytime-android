package io.github.khajavi.praytime.widget

import android.content.ComponentName
import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.appwidget.action.ActionCallback

/**
 * Glance ActionCallback triggered by manual refresh button in widgets.
 */
class WidgetUpdateAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: androidx.glance.action.ActionParameters
    ) {
        PrayTimeWidget().update(context, glanceId)
    }
}

/**
 * Creates an [Action] to launch the companion application's [MainActivity].
 */
fun openMainActivityAction(context: Context): Action {
    return actionStartActivity(
        ComponentName(context.packageName, "io.github.khajavi.praytime.MainActivity")
    )
}
