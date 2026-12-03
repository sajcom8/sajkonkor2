package com.example.studystreak

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.DayOfWeek
import java.time.LocalDate

class StudyWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        ids.forEach { m.updateAppWidget(it, build(c)) }
    }

    override fun onReceive(c: Context, i: Intent) {
        super.onReceive(c, i)
        when (i.action) {
            ACTION_DONE -> {
                Store.markDone(c)
                Store.celebrate(c, CELEBRATE_MS)
                refresh(c)
                scheduleRefresh(c, CELEBRATE_MS + 1_000)   // بعد از جشن، کاراکتر به حال عادی برگرده
            }
            ACTION_REFRESH -> refresh(c)
        }
    }

    companion object {
        const val ACTION_DONE = "com.example.studystreak.DONE"
        const val ACTION_REFRESH = "com.example.studystreak.REFRESH"
        private const val CELEBRATE_MS = 8_000L

        private fun scheduleRefresh(c: Context, afterMs: Long) {
            val pi = PendingIntent.getBroadcast(c, 2,
                Intent(c, StudyWidget::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            (c.getSystemService(Context.ALARM_SERVICE) as AlarmManager)
                .set(AlarmManager.RTC, System.currentTimeMillis() + afterMs, pi)
        }
        private val DAY_IDS = intArrayOf(R.id.d0, R.id.d1, R.id.d2, R.id.d3, R.id.d4, R.id.d5, R.id.d6)

        fun refresh(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            m.getAppWidgetIds(ComponentName(c, StudyWidget::class.java))
                .forEach { m.updateAppWidget(it, build(c)) }
        }

        private fun letter(d: DayOfWeek) = when (d) {
            DayOfWeek.SATURDAY -> "ش"; DayOfWeek.SUNDAY -> "ی"; DayOfWeek.MONDAY -> "د"
            DayOfWeek.TUESDAY -> "س"; DayOfWeek.WEDNESDAY -> "چ"; DayOfWeek.THURSDAY -> "پ"
            DayOfWeek.FRIDAY -> "ج"
        }

        fun build(c: Context): RemoteViews {
            val v = RemoteViews(c.packageName, R.layout.widget)
            val done = Store.isDone(c)
            Mood.apply(c, v)
            v.setTextViewText(R.id.streak, "🔥 ${Store.streak(c)} روز")
            v.setTextViewText(R.id.msg, Store.message(c))
            val line = Programs.widgetLine(c)
            v.setTextViewText(R.id.exam, line)
            v.setViewVisibility(R.id.exam, if (line.isEmpty()) android.view.View.GONE else android.view.View.VISIBLE)
            val today = LocalDate.now()
            for (k in 0..6) {
                val d = today.minusDays((6 - k).toLong())
                val mark = when {
                    Store.isDone(c, d) -> "✅"
                    d == today -> "⬜"
                    else -> "❌"
                }
                v.setTextViewText(DAY_IDS[k], "${letter(d.dayOfWeek)}\n$mark")
            }
            v.setViewVisibility(R.id.done, if (done) android.view.View.GONE else android.view.View.VISIBLE)
            val doneIntent = Intent(c, StudyWidget::class.java).setAction(ACTION_DONE)
            v.setOnClickPendingIntent(R.id.done,
                PendingIntent.getBroadcast(c, 0, doneIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            v.setOnClickPendingIntent(R.id.root,
                PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            return v
        }
    }
}
