package com.example.screentimerbar

import android.app.AppOpsManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Process
import android.widget.RemoteViews
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class ScreenTimeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateOne(context, manager, it) }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            updateAll(context)
        }
    }

    companion object {
        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScreenTimeWidgetProvider::class.java))
            ids.forEach { updateOne(context, manager, it) }
        }

        private fun hasUsageAccess(context: Context): Boolean {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            return appOps.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS,
                Process.myUid(),
                context.packageName
            ) == AppOpsManager.MODE_ALLOWED
        }

        private fun todayUsageMillis(context: Context): Long {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            val start = calendar.timeInMillis
            val end = System.currentTimeMillis()
            val usageManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val stats = usageManager.queryAndAggregateUsageStats(start, end)
            return stats.values.sumOf { it.totalTimeInForeground.coerceAtLeast(0L) }
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val prefs = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
            val goalHours = prefs.getFloat(MainActivity.KEY_GOAL_HOURS, 4f).coerceIn(0.1f, 24f)
            val goalMs = (goalHours * 60f * 60f * 1000f).toLong()
            val usageAllowed = hasUsageAccess(context)
            val used = if (usageAllowed) todayUsageMillis(context) else 0L
            val percent = if (usageAllowed) ((used.toDouble() / goalMs.toDouble()) * 100.0).roundToInt() else 0
            val layout = when {
                !usageAllowed -> R.layout.screen_time_widget_green
                percent >= 100 -> R.layout.screen_time_widget_red
                percent >= 75 -> R.layout.screen_time_widget_yellow
                else -> R.layout.screen_time_widget_green
            }
            val views = RemoteViews(context.packageName, layout)

            val openApp = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)

            if (!usageAllowed) {
                views.setTextViewText(R.id.usage_text, "Tap to enable usage access")
                views.setProgressBar(R.id.usage_progress, 100, 0, false)
            } else {
                views.setTextViewText(
                    R.id.usage_text,
                    "${formatDuration(used)} / ${formatGoal(goalHours)}"
                )
                views.setProgressBar(R.id.usage_progress, 100, percent.coerceIn(0, 100), false)
            }
            manager.updateAppWidget(widgetId, views)
        }

        private fun formatDuration(ms: Long): String {
            val minutes = TimeUnit.MILLISECONDS.toMinutes(ms)
            val hours = minutes / 60
            val remainder = minutes % 60
            return if (hours > 0) "${hours}h ${remainder}m" else "${remainder}m"
        }

        private fun formatGoal(hours: Float): String {
            val totalMinutes = (hours * 60).roundToInt()
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            return if (m == 0) "${h}h" else "${h}h ${m}m"
        }
    }
}
