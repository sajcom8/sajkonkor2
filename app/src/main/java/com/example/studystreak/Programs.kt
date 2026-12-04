package com.example.studystreak

import android.content.Context
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object Programs {
    val NAMES = listOf("آزمون اصلی", "شروع از آذر", "آزمون تشریحی")
    val ICONS = listOf("🎯", "🍂", "✍️")
    val COLORS = intArrayOf(0xFF7C4DFF.toInt(), 0xFFFF7A00.toInt(), 0xFF00B894.toInt())
    val INFO = listOf(
        "برنامه‌ی اصلی ماز برای دوازدهم تجربی ۱۴۰۵–۱۴۰۶. تعداد سؤال هر آزمون: زیست ۴۵ · فیزیک ۲۵ · شیمی ۳۰ · ریاضی ۲۵ · زمین‌شناسی ۱۰. آزمون‌های گذشته نمایش داده نمی‌شن.",
        "مسیر «شروع از آذر» (چترنجات): هر دو هفته یه آزمون آنلاین در سایت ماز، جمعه‌ها از ۸ تا ۱۳. درصد هر مرحله نشون می‌ده چقدر از بودجه رو پوشش دادی.",
        "مرحله‌ی سوم زودبیست: جمع‌بندی تشریحی دروس عمومی. روز آزمون از ۸ صبح تا ۸ شب فرصت داری؛ ۴۸ ساعت قبلش جزوه‌ی «معجزه شب آزمون» تو پنل ماز میاد."
    )

    fun fa(x: Any): String = x.toString().map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")

    fun dayName(d: LocalDate) = when (d.dayOfWeek) {
        DayOfWeek.SATURDAY -> "شنبه"; DayOfWeek.SUNDAY -> "یکشنبه"; DayOfWeek.MONDAY -> "دوشنبه"
        DayOfWeek.TUESDAY -> "سه‌شنبه"; DayOfWeek.WEDNESDAY -> "چهارشنبه"
        DayOfWeek.THURSDAY -> "پنجشنبه"; DayOfWeek.FRIDAY -> "جمعه"
    }

    fun icon(s: String) = when {
        s.startsWith("زیست") -> "🧬"; s.startsWith("فیزیک") -> "⚡"; s.startsWith("شیمی") -> "🧪"
        s.startsWith("ریاضی") -> "📐"; s.startsWith("زمین") -> "🌍"; s.startsWith("فارسی") -> "📜"
        s.startsWith("دین") -> "🕋"; s.startsWith("عربی") -> "📖"; s.startsWith("زبان") -> "🔤"
        else -> "📌"
    }

    fun msToMidnight(): Long =
        java.time.Duration.between(java.time.LocalDateTime.now(), LocalDate.now().plusDays(1).atStartOfDay()).toMillis()

    fun daysLeft(e: Exam): Long = ChronoUnit.DAYS.between(LocalDate.now(), e.date)

    fun when_(d: Long) = when {
        d == 0L -> "امروز"; d == 1L -> "فردا"; d > 1 -> "${fa(d)} روز دیگه"
        d == -1L -> "دیروز"; else -> "${fa(-d)} روز پیش"
    }

    fun fmt(f: Float): String = if (f == f.toInt().toFloat()) f.toInt().toString() else String.format(java.util.Locale.US, "%.1f", f)

    fun past(p: Int): List<Exam> = ExamData.ALL.filter { it.program == p && daysLeft(it) < 0 }.sortedByDescending { it.date }

    fun upcoming(p: Int): List<Exam> = ExamData.ALL.filter { it.program == p && daysLeft(it) >= 0 }.sortedBy { it.date }

    /** نزدیک‌ترین آزمون بین برنامه‌هایی که یادآوری‌شون روشنه */
    fun next(c: Context): Pair<Exam, Long>? =
        ExamData.ALL.filter { Store.programOn(c, it.program) && daysLeft(it) >= 0 }
            .minByOrNull { it.date }?.let { it to daysLeft(it) }

    fun widgetLine(c: Context): String {
        val (e, d) = next(c) ?: return ""
        return if (d == 0L) "🏁 امروز آزمونه: ${NAMES[e.program]} ${e.label}"
        else "📝 ${NAMES[e.program]} ${e.label} · ${when_(d)}"
    }

    fun summary(e: Exam, max: Int = 5): String =
        e.items.take(max).joinToString("\n") { "• ${it.first}: " + (if (it.second.length > 70) it.second.take(70) + "…" else it.second) }
}
