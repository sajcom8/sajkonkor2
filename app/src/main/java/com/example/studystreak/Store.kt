package com.example.studystreak

import android.content.Context
import java.time.LocalDate

object Store {
    private fun p(c: Context) = c.getSharedPreferences("study", Context.MODE_PRIVATE)
    fun days(c: Context): Set<String> = p(c).getStringSet("days", emptySet()) ?: emptySet()
    fun isDone(c: Context, d: LocalDate = LocalDate.now()) = days(c).contains(d.toString())

    fun markDone(c: Context) {
        val s = days(c).toMutableSet(); s.add(LocalDate.now().toString())
        p(c).edit().putStringSet("days", s).apply()
    }

    /** تعداد روزهای پشت‌سرهم. تا آخر امروز، زنجیره‌ی دیروز هنوز زنده است. */
    fun streak(c: Context): Int {
        val s = days(c)
        var d = LocalDate.now()
        if (!s.contains(d.toString())) d = d.minusDays(1)
        var n = 0
        while (s.contains(d.toString())) { n++; d = d.minusDays(1) }
        return n
    }

    fun lastStudy(c: Context): LocalDate? = days(c).maxOfOrNull { LocalDate.parse(it) }

    /** چند روز از آخرین درس گذشته (۰ اگه امروز خوندی؛ ۳ اگه هیچ‌وقت ثبت نشده) */
    fun gap(c: Context): Int {
        if (isDone(c)) return 0
        val l = lastStudy(c) ?: return 3
        return java.time.temporal.ChronoUnit.DAYS.between(l, LocalDate.now()).toInt()
    }

    fun message(c: Context): String = Messages.pick(c)

    fun programOn(c: Context, prog: Int) = p(c).getBoolean("prog$prog", true)
    fun setProgram(c: Context, prog: Int, on: Boolean) = p(c).edit().putBoolean("prog$prog", on).apply()
    fun lastExamKey(c: Context): String = p(c).getString("lastExam", "") ?: ""
    fun setLastExamKey(c: Context, k: String) = p(c).edit().putString("lastExam", k).apply()

    fun result(c: Context, key: String): ExamResult? {
        val s = p(c).getString("res:$key", null) ?: return null
        if (s == "no") return ExamResult(false, null)
        return ExamResult(true, s.removePrefix("yes").removePrefix(":").toFloatOrNull())
    }
    fun setResult(c: Context, key: String, attended: Boolean, score: Float?) {
        val v = if (!attended) "no" else if (score == null) "yes" else "yes:$score"
        p(c).edit().putString("res:$key", v).apply()
    }
    fun clearResult(c: Context, key: String) = p(c).edit().remove("res:$key").apply()

    fun asked(c: Context, tag: String) = (p(c).getStringSet("asked", emptySet()) ?: emptySet()).contains(tag)
    fun markAsked(c: Context, tag: String) {
        val s = (p(c).getStringSet("asked", emptySet()) ?: emptySet()).toMutableSet(); s.add(tag)
        p(c).edit().putStringSet("asked", s).apply()
    }
}
