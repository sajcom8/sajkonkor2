package com.example.studystreak

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

object WidgetCore {
    const val ACTION_DONE = "com.example.studystreak.DONE"
    private val DAY_IDS = intArrayOf(R.id.d0, R.id.d1, R.id.d2, R.id.d3, R.id.d4, R.id.d5, R.id.d6)
    private val FRAME_IDS = intArrayOf(R.id.mf0, R.id.mf1, R.id.mf2, R.id.mf3, R.id.mf4, R.id.mf5, R.id.mf6, R.id.mf7)

    fun refreshAll(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        m.getAppWidgetIds(ComponentName(c, StudyWidget::class.java)).forEach { m.updateAppWidget(it, build(c, true)) }
        m.getAppWidgetIds(ComponentName(c, StudyWidgetCompact::class.java)).forEach { m.updateAppWidget(it, build(c, false)) }
    }

    private fun letter(d: DayOfWeek) = when (d) {
        DayOfWeek.SATURDAY -> "ش"; DayOfWeek.SUNDAY -> "ی"; DayOfWeek.MONDAY -> "د"
        DayOfWeek.TUESDAY -> "س"; DayOfWeek.WEDNESDAY -> "چ"; DayOfWeek.THURSDAY -> "پ"
        DayOfWeek.FRIDAY -> "ج"
    }

    /** full = ویجت کامل (با ردیف هفته و دو آزمون پیش‌رو)، وگرنه ویجت فشرده */
    fun build(c: Context, full: Boolean): RemoteViews {
        val v = RemoteViews(c.packageName, if (full) R.layout.widget else R.layout.widget_compact)
        val done = Store.isDone(c)
        val hour = LocalTime.now().hour

        v.setInt(R.id.root, "setBackgroundResource", DayTheme.bgRes(hour))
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
            val line2 = Programs.widgetLine2(c)
            v.setTextViewText(R.id.exam2, line2)
            v.setViewVisibility(R.id.exam2, if (line2.isEmpty()) View.GONE else View.VISIBLE)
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
        val cls = if (full) StudyWidget::class.java else StudyWidgetCompact::class.java
        val doneIntent = Intent(c, cls).setAction(ACTION_DONE)
        v.setOnClickPendingIntent(R.id.done,
            PendingIntent.getBroadcast(c, if (full) 0 else 2, doneIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        v.setOnClickPendingIntent(R.id.root,
            PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        return v
    }
}

open class BaseWidget(private val full: Boolean) : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        ids.forEach { m.updateAppWidget(it, WidgetCore.build(c, full)) }
    }

    override fun onReceive(c: Context, i: Intent) {
        super.onReceive(c, i)
        if (i.action == WidgetCore.ACTION_DONE) { Store.markDone(c); WidgetCore.refreshAll(c) }
    }
}

/** ویجت کامل (۴×۳) */
class StudyWidget : BaseWidget(true) {
    companion object { fun refresh(c: Context) = WidgetCore.refreshAll(c) }
}

/** ویجت فشرده (۴×۲) */
class StudyWidgetCompact : BaseWidget(false)
