package io.github.khajavi.praytime.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/**
 * Glance App Widget Receiver for registering the PrayTime widget with the Android system.
 */
class PrayTimeWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayTimeWidget()
}
