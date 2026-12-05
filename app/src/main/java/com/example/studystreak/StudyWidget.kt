package com.example.studystreak

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime

/** kind: ۰ = فشرده، ۱ = کامل (با نکته‌ی حفظی)، ۲ = فقط نکته‌ی حفظی */
object WidgetCore {
    const val ACTION_DONE = "com.example.studystreak.DONE"
    const val ACTION_MEMO_NEXT = "com.example.studystreak.MEMO_NEXT"
    private val DAY_IDS = intArrayOf(R.id.d0, R.id.d1, R.id.d2, R.id.d3, R.id.d4, R.id.d5, R.id.d6)
    private val FRAME_IDS = intArrayOf(R.id.mf0, R.id.mf1, R.id.mf2, R.id.mf3, R.id.mf4, R.id.mf5, R.id.mf6, R.id.mf7)

    private fun cls(kind: Int): Class<*> = when (kind) {
        0 -> StudyWidgetCompact::class.java
        1 -> StudyWidget::class.java
        else -> StudyWidgetMemo::class.java
    }

    fun refreshAll(c: Context) {
        val m = AppWidgetManager.getInstance(c)
        for (k in 0..2) m.getAppWidgetIds(ComponentName(c, cls(k))).forEach { m.updateAppWidget(it, build(c, k)) }
    }

    private fun letter(d: DayOfWeek) = when (d) {
        DayOfWeek.SATURDAY -> "ش"; DayOfWeek.SUNDAY -> "ی"; DayOfWeek.MONDAY -> "د"
        DayOfWeek.TUESDAY -> "س"; DayOfWeek.WEDNESDAY -> "چ"; DayOfWeek.THURSDAY -> "پ"
        DayOfWeek.FRIDAY -> "ج"
    }

    private fun bindMemo(c: Context, v: RemoteViews, kind: Int) {
        val m = Memo.current(c)
        if (m == null) { v.setViewVisibility(R.id.memo_box, View.GONE); return }
        v.setViewVisibility(R.id.memo_box, View.VISIBLE)
        v.setTextViewText(R.id.memo_tag, "${m.tag} · ${m.where}")
        v.setTextViewText(R.id.memo_head, m.head)
        v.setViewVisibility(R.id.memo_head, if (m.head.isEmpty()) View.GONE else View.VISIBLE)
        v.setTextViewText(R.id.memo_main, Memo.ltr(m.main))
        v.setTextViewTextSize(R.id.memo_main, TypedValue.COMPLEX_UNIT_SP, Memo.sizeFor(m.main.length, kind == 2))
        v.setTextViewText(R.id.memo_note, m.note)
        val next = PendingIntent.getBroadcast(c, 10 + kind, Intent(c, cls(kind)).setAction(ACTION_MEMO_NEXT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        v.setOnClickPendingIntent(R.id.memo_box, next)
        if (kind == 2) {
            v.setInt(R.id.root, "setBackgroundResource", Memo.bgRes(m.subject))
            v.setOnClickPendingIntent(R.id.root, next)
        }
    }

    fun build(c: Context, kind: Int): RemoteViews {
        if (kind == 2) {
            val v = RemoteViews(c.packageName, R.layout.widget_memo)
            bindMemo(c, v, 2)
            return v
        }
        val full = kind == 1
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
            // وقتی تایمر هست، خط «بعدش» کنار می‌ره تا ویجت توی ۳ خونه جا بشه
            val line2 = Programs.widgetLine2(c)
            v.setTextViewText(R.id.exam2, line2)
            v.setViewVisibility(R.id.exam2, if (line2.isEmpty() || showTimer) View.GONE else View.VISIBLE)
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
            bindMemo(c, v, 1)
        }

        v.setViewVisibility(R.id.done, if (done) View.GONE else View.VISIBLE)
        val doneIntent = Intent(c, cls(kind)).setAction(ACTION_DONE)
        v.setOnClickPendingIntent(R.id.done,
            PendingIntent.getBroadcast(c, kind * 2, doneIntent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        v.setOnClickPendingIntent(R.id.root,
            PendingIntent.getActivity(c, 1, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE))
        return v
    }
}

open class BaseWidget(private val kind: Int) : AppWidgetProvider() {
    override fun onUpdate(c: Context, m: AppWidgetManager, ids: IntArray) {
        ids.forEach { m.updateAppWidget(it, WidgetCore.build(c, kind)) }
    }

    override fun onReceive(c: Context, i: Intent) {
        super.onReceive(c, i)
        when (i.action) {
            WidgetCore.ACTION_DONE -> { Store.markDone(c); WidgetCore.refreshAll(c) }
            WidgetCore.ACTION_MEMO_NEXT -> { Store.memoBump(c, 1); WidgetCore.refreshAll(c) }
        }
    }
}

/** ویجت کامل (۴×۳) با نکته‌ی حفظی پایین */
class StudyWidget : BaseWidget(1) {
    companion object { fun refresh(c: Context) = WidgetCore.refreshAll(c) }
}

/** ویجت فشرده (۴×۲) */
class StudyWidgetCompact : BaseWidget(0)

/** ویجت نکته‌ی حفظی (۴×۲): فرمول بزرگ، ضربه بزن برای نکته‌ی بعدی */
class StudyWidgetMemo : BaseWidget(2)
