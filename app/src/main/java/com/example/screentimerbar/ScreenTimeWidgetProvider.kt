package com.example.screentimerbar

import android.app.AppOpsManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.app.usage.UsageEvents
import android.app.usage.UsageEventsQuery
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Process
import android.os.PowerManager
import android.os.SystemClock
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class ScreenTimeWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isNotEmpty()) scheduleRefresh(context)
        ids.forEach { updateOne(context, manager, it) }
    }

    override fun onEnabled(context: Context) {
        scheduleRefresh(context)
    }

    override fun onDisabled(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = refreshIntent(context, PendingIntent.FLAG_NO_CREATE)
        if (pendingIntent != null) alarmManager.cancel(pendingIntent)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_REFRESH -> {
                val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
                if (powerManager.isInteractive) updateAll(context) else scheduleRefresh(context)
            }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> updateAll(context)
        }
    }

    companion object {
        private const val ACTION_REFRESH = "com.example.screentimerbar.REFRESH_WIDGET"
        private const val REFRESH_INTERVAL_MS = 60 * 1000L

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, ScreenTimeWidgetProvider::class.java))
            if (ids.isNotEmpty()) scheduleRefresh(context)
            ids.forEach { updateOne(context, manager, it) }
        }

        private fun refreshIntent(context: Context, flags: Int): PendingIntent? {
            val intent = Intent(context, ScreenTimeWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            return PendingIntent.getBroadcast(
                context, 1, intent, flags or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun scheduleRefresh(context: Context) {
            val widgetManager = AppWidgetManager.getInstance(context)
            val ids = widgetManager.getAppWidgetIds(ComponentName(context, ScreenTimeWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pendingIntent = refreshIntent(context, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.ELAPSED_REALTIME,
                SystemClock.elapsedRealtime() + REFRESH_INTERVAL_MS,
                pendingIntent
            )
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
            calendar.add(Calendar.DAY_OF_YEAR, -1)
            val previousMidnight = calendar.timeInMillis
            val end = System.currentTimeMillis()
            val usageManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                return usageManager.queryAndAggregateUsageStats(start, end)
                    .values.sumOf { it.totalTimeInForeground.coerceAtLeast(0L) }
            }

            // Read the previous day's last screen state so an interval spanning midnight
            // is clipped to today. Screen-off playback must not count as screen time.
            val events = if (Build.VERSION.SDK_INT >= 35) {
                val query = UsageEventsQuery.Builder(previousMidnight, end)
                    .setEventTypes(
                        UsageEvents.Event.SCREEN_INTERACTIVE,
                        UsageEvents.Event.SCREEN_NON_INTERACTIVE
                    )
                    .build()
                usageManager.queryEvents(query)
            } else {
                usageManager.queryEvents(previousMidnight, end)
            } ?: return 0L
            val changes = sequence {
                val event = UsageEvents.Event()
                while (events.hasNextEvent()) {
                    events.getNextEvent(event)
                    when (event.eventType) {
                        UsageEvents.Event.SCREEN_INTERACTIVE ->
                            yield(ScreenStateChange(event.timeStamp, true))
                        UsageEvents.Event.SCREEN_NON_INTERACTIVE ->
                            yield(ScreenStateChange(event.timeStamp, false))
                    }
                }
            }
            return screenOnMillis(start, end, changes)
        }

        private fun updateOne(context: Context, manager: AppWidgetManager, widgetId: Int) {
            val prefs = context.getSharedPreferences(MainActivity.PREFS, Context.MODE_PRIVATE)
            val goalHours = prefs.getFloat(MainActivity.KEY_GOAL_HOURS, 4f).coerceIn(0.1f, 24f)
            val goalMs = (goalHours * 60f * 60f * 1000f).toLong()
            val usageAllowed = hasUsageAccess(context)
            val used = if (usageAllowed) todayUsageMillis(context) else 0L
            val percent = if (usageAllowed) ((used.toDouble() / goalMs.toDouble()) * 100.0).roundToInt() else 0
            val displayedPercent = percent.coerceIn(0, 100)
            val layout = when {
                !usageAllowed -> R.layout.screen_time_widget_green
                percent >= 100 -> R.layout.screen_time_widget_red
                percent >= 75 -> R.layout.screen_time_widget_yellow
                else -> R.layout.screen_time_widget_green
            }
            val views = RemoteViews(context.packageName, layout)
            val backgroundOpacity = prefs.getInt(MainActivity.KEY_BACKGROUND_OPACITY, 100).coerceIn(0, 100)
            views.setFloat(R.id.widget_background, "setAlpha", backgroundOpacity / 100f)
            val trackAlpha = when {
                displayedPercent == 0 -> 0f
                prefs.getBoolean(MainActivity.KEY_GRADUAL_TRACK, false) -> {
                    val fullAt = prefs.getInt(MainActivity.KEY_FULL_TRACK_AT_PERCENT, 70).coerceIn(10, 100)
                    (displayedPercent.toFloat() / fullAt).coerceAtMost(1f)
                }
                else -> prefs.getInt(MainActivity.KEY_EMPTY_TRACK_OPACITY, 35).coerceIn(0, 100) / 100f
            }
            views.setFloat(R.id.empty_track, "setAlpha", trackAlpha)

            val openApp = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)

            val showCurrent = prefs.getBoolean(MainActivity.KEY_SHOW_CURRENT, true)
            val showTarget = prefs.getBoolean(MainActivity.KEY_SHOW_TARGET, true)
            val timeLabel = when {
                !usageAllowed -> "Grant access"
                showCurrent && showTarget -> "${formatDuration(used)} / ${formatGoal(goalHours)}"
                showCurrent -> formatDuration(used)
                showTarget -> "Goal ${formatGoal(goalHours)}"
                else -> ""
            }
            val titleLabel = if (prefs.getBoolean(MainActivity.KEY_SHOW_TITLE, false)) {
                "Total screen time"
            } else {
                ""
            }
            val textColor = prefs.getInt(MainActivity.KEY_TEXT_COLOR, MainActivity.TEXT_COLORS[0])
            val textSize = prefs.getInt(MainActivity.KEY_TEXT_SIZE, 12).coerceIn(10, 20)
            val bold = prefs.getBoolean(MainActivity.KEY_BOLD_TEXT, false)
            val shaded = prefs.getBoolean(MainActivity.KEY_SHADE_TEXT, false)
            views.setViewVisibility(
                R.id.label_row,
                if (timeLabel.isEmpty() && titleLabel.isEmpty()) View.GONE else View.VISIBLE
            )
            if (prefs.getBoolean(MainActivity.KEY_TIME_ON_RIGHT, false)) {
                setLabel(views, R.id.label_left, titleLabel, textColor, textSize + 2, bold, shaded, backgroundOpacity)
                setLabel(views, R.id.label_right, timeLabel, textColor, textSize, bold, shaded, backgroundOpacity)
            } else {
                setLabel(views, R.id.label_left, timeLabel, textColor, textSize, bold, shaded, backgroundOpacity)
                setLabel(views, R.id.label_right, titleLabel, textColor, textSize + 2, bold, shaded, backgroundOpacity)
            }
            views.setProgressBar(
                R.id.usage_progress, 100,
                displayedPercent,
                false
            )
            manager.updateAppWidget(widgetId, views)
        }

        private fun setLabel(
            views: RemoteViews,
            id: Int,
            text: String,
            color: Int,
            sizeSp: Int,
            bold: Boolean,
            shaded: Boolean,
            backgroundOpacity: Int
        ) {
            views.setViewVisibility(id, if (text.isEmpty()) View.GONE else View.VISIBLE)
            val styledText = if (bold && text.isNotEmpty()) {
                SpannableString(text).apply {
                    setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            } else {
                text
            }
            views.setTextViewText(id, styledText)
            views.setTextColor(id, color)
            views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_SP, sizeSp.toFloat())
            val shadeAlpha = if (shaded) {
                (if (color == Color.WHITE) 153 else 120) * backgroundOpacity / 100
            } else {
                0
            }
            val shadeColor = if (color == Color.WHITE) {
                Color.argb(shadeAlpha, 0, 0, 0)
            } else {
                Color.argb(shadeAlpha, 255, 255, 255)
            }
            views.setInt(id, "setBackgroundColor", shadeColor)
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
