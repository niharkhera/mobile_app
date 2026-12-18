package com.example.subtracker.widget

import android.content.Context
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.updateAll

class DeSubWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DeSubWidget()
}

/**
 * Called wherever subscription data changes - immediately after a save/delete (see
 * SubscriptionViewModel) and once per daily RenewalChecker run (which self-heals overdue
 * dates even with no user action). The widget has no automatic update period
 * (updatePeriodMillis="0" in desub_widget_info.xml - the OS minimum of 30 min is too coarse
 * anyway) so every refresh is one of these explicit calls, not a timer.
 */
suspend fun updateDeSubWidget(context: Context) {
    DeSubWidget().updateAll(context)
}
