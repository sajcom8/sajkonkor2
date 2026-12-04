package com.example.studystreak

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

class StudyWidget : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(c, m, it) }
    }

    override fun onAppWidgetOptionsChanged(c: Context, m: AppWidgetManager, id: Int, newOptions: Bundle) {
        super.onAppWidgetOptionsChanged(c, m, id, newOptions)
        update(c, m, id)
    }

    override fun onReceive(c: Context, i: Intent) {
        super.onReceive(c, i)
        if (i.action == ACTION_DONE) { Store.markDone(c); refresh(c) }
    }

    companion object {
        const val ACTION_DONE = "com.example.studystreak.DONE"
        private val DAY_IDS = intArrayOf(R.id.d0, R.id.d1, R.id.d2, R.id.d3, R.id.d4, R.id.d5, R.id.d6)
        private val FRAME_IDS = intArrayOf(R.id.mf0, R.id.mf1, R.id.mf2, R.id.mf3, R.id.mf4, R.id.mf5, R.id.mf6, R.id.mf7)

        fun update(c: Context, m: AppWidgetManager, id: Int) {
            val h = m.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            m.updateAppWidget(id, build(c, h))
        }

        fun refresh(c: Context) {
            val m = AppWidgetManager.getInstance(c)
            m.getAppWidgetIds(ComponentName(c, StudyWidget::class.java)).forEach { update(c, m, it) }
        }

        private fun letter(d: DayOfWeek) = when (d) {
            DayOfWeek.SATURDAY -> "ش"; DayOfWeek.SUNDAY -> "ی"; DayOfWeek.MONDAY -> "د"
            DayOfWeek.TUESDAY -> "س"; DayOfWeek.WEDNESDAY -> "چ"; DayOfWeek.THURSDAY -> "پ"
            DayOfWeek.FRIDAY -> "ج"
        }

        /** اگه ارتفاع ویجت کم باشه نسخه‌ی فشرده (بدون ردیف هفته) نشون داده می‌شه تا دکمه همیشه تو کادر بمونه */
        fun build(c: Context, minHeightDp: Int): RemoteViews {
            val full = minHeightDp >= 215
            val v = RemoteViews(c.packageName, if (full) R.layout.widget else R.layout.widget_compact)
            val done = Store.isDone(c)
            val hour = LocalTime.now().hour

            Mood.frames(Mood.current(c)).forEachIndexed { i, res -> v.setImageViewResource(FRAME_IDS[i], res) }
            v.setTextViewText(R.id.streak, "🔥 ${Store.streak(c)} روز")
            v.setTextViewText(R.id.msg, Store.message(c))

            val line = Programs.widgetLine(c)
            val showTimer = !done && hour >= 16
            v.setTextViewText(R.id.exam, line)
            v.setViewVisibility(R.id.exam, if (line.isEmpty() || (!full && showTimer)) View.GONE else View.VISIBLE)
            if (showTimer) {
                v.setChronometer(R.id.w_timer, SystemClock.elapsedRealtime() + Programs.msToMidnight(), "⏳ %s تا پایان امروز", true)
                v.setChronometerCountDown(R.id.w_timer, true)
                v.setViewVisibility(R.id.w_timer, View.VISIBLE)
            } else {
                v.setViewVisibility(R.id.w_timer, View.GONE)
            }

            if (full) {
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
            }
            v.setViewVisibility(R.id.done, if (done) View.GONE else View.VISIBLE)
            val doneIntent = Intent(c, StudyWidget::class.java).setAction(ACTION_DONE)
            v.setOnClickPendingIntent(R.id.done,
                PendingIntent.getBroadcast(c, 0, doneIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            v.setOnClickPendingIntent(R.id.root,
                PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
            return v
        }
    }
}
