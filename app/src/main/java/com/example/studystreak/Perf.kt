package com.example.studystreak

import android.content.Context
import java.time.LocalTime

/** نتیجه‌ی ثبت‌شده‌ی یه آزمون: شرکت کردی یا نه، و درصد کل (ممکنه خالی باشه) */
class ExamResult(val attended: Boolean, val score: Float?)

val Exam.key: String get() = "$program-$date"

object Perf {
    enum class Level { ABSENT, LOW, MID, GOOD, GREAT }
    class Snap(val exam: Exam, val result: ExamResult, val level: Level, val trend: Int, val daysAgo: Long)

    fun levelOf(r: ExamResult): Level {
        val s = r.score
        return when {
            !r.attended -> Level.ABSENT
            s == null -> Level.MID
            s < 30f -> Level.LOW
            s < 50f -> Level.MID
            s < 70f -> Level.GOOD
            else -> Level.GREAT
        }
    }

    fun levelColor(l: Level) = when (l) {
        Level.ABSENT -> 0xFF8A93B8.toInt()
        Level.LOW -> 0xFFF44336.toInt()
        Level.MID -> 0xFFFF9800.toInt()
        Level.GOOD -> 0xFF9CCC65.toInt()
        Level.GREAT -> 0xFF00E676.toInt()
    }

    fun askHour(e: Exam) = if (e.program == 2) 21 else 16

    /** آزمون‌های برگزارشده که نتیجه‌شون ثبت شده؛ قدیمی ← جدید */
    fun recorded(c: Context): List<Pair<Exam, ExamResult>> =
        ExamData.ALL.filter { Programs.daysLeft(it) <= 0 }.sortedBy { it.date }
            .mapNotNull { e -> Store.result(c, e.key)?.let { e to it } }

    fun last(c: Context): Snap? {
        val l = recorded(c)
        if (l.isEmpty()) return null
        val (e, r) = l.last()
        val prev = l.dropLast(1).lastOrNull { it.second.attended && it.second.score != null }
        val cur = r.score
        val before = prev?.second?.score
        val trend = if (r.attended && cur != null && before != null) {
            val diff = cur - before
            when { diff >= 5f -> 1; diff <= -5f -> -1; else -> 0 }
        } else 0
        return Snap(e, r, levelOf(r), trend, -Programs.daysLeft(e))
    }

    /** آزمونی که تازه تموم شده ولی هنوز نتیجه‌ش رو نگفتی */
    fun pending(c: Context): Exam? = ExamData.ALL.filter {
        val since = -Programs.daysLeft(it)
        Store.programOn(c, it.program) && since in 0..3 && Store.result(c, it.key) == null &&
            (since > 0 || LocalTime.now().hour >= askHour(it))
    }.maxByOrNull { it.date }

    fun average(c: Context): Float? {
        val s = recorded(c).mapNotNull { it.second.score }
        return if (s.isEmpty()) null else s.average().toFloat()
    }

    /** شدت یادآوری: ۰ آرام، ۱ معمولی، ۲ جدی */
    fun intensity(c: Context): Int {
        if (pending(c) != null) return 2
        val s = last(c) ?: return 1
        if (s.daysAgo > 21) return 1
        return when {
            s.level == Level.ABSENT || s.level == Level.LOW || s.trend < 0 -> 2
            (s.level == Level.GREAT || s.level == Level.GOOD) && s.trend >= 0 -> 0
            else -> 1
        }
    }

    fun intensityLabel(i: Int) = when (i) { 0 -> "😎 آرام"; 2 -> "🔥 جدی"; else -> "⚡ معمولی" }

    fun reason(c: Context): String {
        if (pending(c) != null) return "نتیجه‌ی آخرین آزمون رو هنوز ثبت نکردی"
        val s = last(c) ?: return "هنوز نتیجه‌ای ثبت نشده؛ با ثبت نتیجه‌ها دقیق‌تر می‌شه"
        if (s.daysAgo > 21) return "آخرین نتیجه‌ی ثبت‌شده قدیمیه"
        return when {
            s.level == Level.ABSENT -> "تو آخرین آزمون شرکت نکردی"
            s.level == Level.LOW -> "درصد آخرین آزمونت پایین بود"
            s.trend < 0 -> "درصدت نسبت به آزمون قبل افت کرده"
            s.level == Level.GREAT -> "درصد آخرین آزمونت عالی بود"
            s.level == Level.GOOD -> "درصد آخرین آزمونت خوب بود"
            else -> "درصد آخرین آزمونت متوسط بود"
        }
    }
}
