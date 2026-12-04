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

    /** پایان بازه‌ی آزمون: اصلی و شروع از آذر تا ۱۳، تشریحی تا ۲۰ */
    fun endHour(e: Exam) = if (e.program == 2) 20 else 13

    /** آزمون تموم شده: روزش گذشته، یا امروزه و ساعتش تموم شده، یا نتیجه‌ش (شرکت/غیبت) ثبت شده */
    fun isOver(c: Context, e: Exam, hour: Int = java.time.LocalTime.now().hour): Boolean {
        val d = daysLeft(e)
        return d < 0 || (d == 0L && (Store.result(c, e.key) != null || hour >= endHour(e)))
    }

    fun upcoming(c: Context, p: Int): List<Exam> =
        ExamData.ALL.filter { it.program == p && !isOver(c, it) }.sortedBy { it.date }

    fun past(c: Context, p: Int): List<Exam> =
        ExamData.ALL.filter { it.program == p && isOver(c, it) }.sortedByDescending { it.date }

    /** آزمون‌های پیش‌رو بین برنامه‌هایی که یادآوری‌شون روشنه؛ نزدیک‌ترین اول */
    fun nextList(c: Context): List<Exam> =
        ExamData.ALL.filter { Store.programOn(c, it.program) && !isOver(c, it) }.sortedWith(compareBy({ it.date }, { it.program }))

    fun next(c: Context): Pair<Exam, Long>? = nextList(c).firstOrNull()?.let { it to daysLeft(it) }

    /** آزمونی که امروز (بعد از ساعتش) یا دیروز صبح تموم شده؛ برای نکته‌های بعد از آزمون */
    fun justEnded(c: Context): Exam? {
        val hour = java.time.LocalTime.now().hour
        return ExamData.ALL.filter { Store.programOn(c, it.program) }.filter {
            val d = daysLeft(it)
            (d == 0L && isOver(c, it)) || (d == -1L && hour < 12)
        }.maxByOrNull { it.date }
    }

    fun widgetLine(c: Context): String {
        val (e, d) = next(c) ?: return ""
        return if (d == 0L) "🏁 امروز آزمونه: ${NAMES[e.program]} ${e.label}"
        else "📝 آزمون بعدی: ${NAMES[e.program]} ${e.label} · ${when_(d)}"
    }

    /** آزمونِ بعد از نزدیک‌ترین آزمون */
    fun widgetLine2(c: Context): String {
        val e = nextList(c).getOrNull(1) ?: return ""
        return "بعدش: ${NAMES[e.program]} ${e.label} · ${when_(daysLeft(e))}"
    }

    fun summary(e: Exam, max: Int = 5): String =
        e.items.take(max).joinToString("\n") { "• ${it.first}: " + (if (it.second.length > 70) it.second.take(70) + "…" else it.second) }
}
