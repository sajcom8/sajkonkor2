package com.example.studystreak

import android.content.Context
import java.time.LocalTime

/** حالت‌های شخصیت انیمیشنی (۸ حالت × ۸ فریم) و انتخاب حالت مناسب با وضعیت درس و آزمون */
object Mood {
    enum class Kind { CALM, HAPPY, ECSTATIC, CELEBRATE, WORRIED, SAD, ANGRY, FURIOUS }

    private val MILESTONES = setOf(3, 7, 14, 21, 30, 50, 75, 100, 150, 200, 365)

    fun frames(k: Kind): IntArray = when (k) {
        Kind.CALM -> intArrayOf(R.drawable.widget_mood_calm_0, R.drawable.widget_mood_calm_1, R.drawable.widget_mood_calm_2, R.drawable.widget_mood_calm_3, R.drawable.widget_mood_calm_4, R.drawable.widget_mood_calm_5, R.drawable.widget_mood_calm_6, R.drawable.widget_mood_calm_7)
        Kind.HAPPY -> intArrayOf(R.drawable.widget_mood_happy_0, R.drawable.widget_mood_happy_1, R.drawable.widget_mood_happy_2, R.drawable.widget_mood_happy_3, R.drawable.widget_mood_happy_4, R.drawable.widget_mood_happy_5, R.drawable.widget_mood_happy_6, R.drawable.widget_mood_happy_7)
        Kind.ECSTATIC -> intArrayOf(R.drawable.widget_mood_ecstatic_0, R.drawable.widget_mood_ecstatic_1, R.drawable.widget_mood_ecstatic_2, R.drawable.widget_mood_ecstatic_3, R.drawable.widget_mood_ecstatic_4, R.drawable.widget_mood_ecstatic_5, R.drawable.widget_mood_ecstatic_6, R.drawable.widget_mood_ecstatic_7)
        Kind.CELEBRATE -> intArrayOf(R.drawable.widget_mood_celebrate_0, R.drawable.widget_mood_celebrate_1, R.drawable.widget_mood_celebrate_2, R.drawable.widget_mood_celebrate_3, R.drawable.widget_mood_celebrate_4, R.drawable.widget_mood_celebrate_5, R.drawable.widget_mood_celebrate_6, R.drawable.widget_mood_celebrate_7)
        Kind.WORRIED -> intArrayOf(R.drawable.widget_mood_worried_0, R.drawable.widget_mood_worried_1, R.drawable.widget_mood_worried_2, R.drawable.widget_mood_worried_3, R.drawable.widget_mood_worried_4, R.drawable.widget_mood_worried_5, R.drawable.widget_mood_worried_6, R.drawable.widget_mood_worried_7)
        Kind.SAD -> intArrayOf(R.drawable.widget_mood_sad_0, R.drawable.widget_mood_sad_1, R.drawable.widget_mood_sad_2, R.drawable.widget_mood_sad_3, R.drawable.widget_mood_sad_4, R.drawable.widget_mood_sad_5, R.drawable.widget_mood_sad_6, R.drawable.widget_mood_sad_7)
        Kind.ANGRY -> intArrayOf(R.drawable.widget_mood_angry_0, R.drawable.widget_mood_angry_1, R.drawable.widget_mood_angry_2, R.drawable.widget_mood_angry_3, R.drawable.widget_mood_angry_4, R.drawable.widget_mood_angry_5, R.drawable.widget_mood_angry_6, R.drawable.widget_mood_angry_7)
        Kind.FURIOUS -> intArrayOf(R.drawable.widget_mood_furious_0, R.drawable.widget_mood_furious_1, R.drawable.widget_mood_furious_2, R.drawable.widget_mood_furious_3, R.drawable.widget_mood_furious_4, R.drawable.widget_mood_furious_5, R.drawable.widget_mood_furious_6, R.drawable.widget_mood_furious_7)
    }

    fun isNegative(k: Kind) = k == Kind.WORRIED || k == Kind.SAD || k == Kind.ANGRY || k == Kind.FURIOUS

    fun forLevel(l: Perf.Level) = when (l) {
        Perf.Level.ABSENT -> Kind.SAD
        Perf.Level.LOW -> Kind.WORRIED
        Perf.Level.MID -> Kind.CALM
        Perf.Level.GOOD -> Kind.HAPPY
        Perf.Level.GREAT -> Kind.CELEBRATE
    }

    /** برای کارت آزمون بعدی: همیشه آرام و دلگرم‌کننده، نه استرس‌زا */
    fun forExam(d: Long) = when {
        d == 0L -> Kind.HAPPY
        d == 1L -> Kind.CALM
        d <= 3L -> Kind.HAPPY
        else -> Kind.CALM
    }

    /** روز آزمون و روز قبلش هیچ حالت عصبانی/نگران/غمگینی نشون داده نمی‌شه */
    fun guard(c: Context, k: Kind): Kind {
        val d = Programs.next(c)?.second ?: return k
        if (d > 1L || !isNegative(k)) return k
        return if (d == 0L) Kind.HAPPY else Kind.CALM
    }

    fun current(c: Context, hour: Int = LocalTime.now().hour): Kind {
        val n = Store.streak(c)
        val k = if (Store.isDone(c)) {
            when { n in MILESTONES -> Kind.CELEBRATE; n >= 7 -> Kind.ECSTATIC; else -> Kind.HAPPY }
        } else {
            val big = Store.gap(c) >= 2
            when {
                hour < 12 -> if (big) Kind.WORRIED else Kind.CALM
                hour < 17 -> if (big) Kind.SAD else Kind.WORRIED
                hour < 20 -> Kind.ANGRY
                else -> Kind.FURIOUS
            }
        }
        return guard(c, k)
    }
}
