package com.example.studystreak

import android.content.Context
import android.widget.RemoteViews
import java.time.LocalDate

/**
 * حال و هوای کاراکتر ویجت. هرچه تاخیر در درس و آزمون بیشتر باشه، کاراکتر ناراحت‌تر و عصبانی‌تر می‌شه.
 * هر حالت ۸ فریم داره که ViewFlipper داخل ویجت پشت‌سرهم نشونشون می‌ده.
 */
object Mood {
    enum class Kind { ECSTATIC, HAPPY, CALM, WORRIED, SAD, ANGRY, FURIOUS, CELEBRATE }

    private val FRAME_IDS = intArrayOf(R.id.f0, R.id.f1, R.id.f2, R.id.f3, R.id.f4, R.id.f5, R.id.f6, R.id.f7)

    // مستقیم از R.drawable استفاده شده تا حذف منابع (shrink) فریم‌ها رو پاک نکنه
    private val FRAMES: Map<Kind, IntArray> = mapOf(
        Kind.ECSTATIC to intArrayOf(R.drawable.widget_mood_ecstatic_0, R.drawable.widget_mood_ecstatic_1, R.drawable.widget_mood_ecstatic_2, R.drawable.widget_mood_ecstatic_3, R.drawable.widget_mood_ecstatic_4, R.drawable.widget_mood_ecstatic_5, R.drawable.widget_mood_ecstatic_6, R.drawable.widget_mood_ecstatic_7),
        Kind.HAPPY to intArrayOf(R.drawable.widget_mood_happy_0, R.drawable.widget_mood_happy_1, R.drawable.widget_mood_happy_2, R.drawable.widget_mood_happy_3, R.drawable.widget_mood_happy_4, R.drawable.widget_mood_happy_5, R.drawable.widget_mood_happy_6, R.drawable.widget_mood_happy_7),
        Kind.CALM to intArrayOf(R.drawable.widget_mood_calm_0, R.drawable.widget_mood_calm_1, R.drawable.widget_mood_calm_2, R.drawable.widget_mood_calm_3, R.drawable.widget_mood_calm_4, R.drawable.widget_mood_calm_5, R.drawable.widget_mood_calm_6, R.drawable.widget_mood_calm_7),
        Kind.WORRIED to intArrayOf(R.drawable.widget_mood_worried_0, R.drawable.widget_mood_worried_1, R.drawable.widget_mood_worried_2, R.drawable.widget_mood_worried_3, R.drawable.widget_mood_worried_4, R.drawable.widget_mood_worried_5, R.drawable.widget_mood_worried_6, R.drawable.widget_mood_worried_7),
        Kind.SAD to intArrayOf(R.drawable.widget_mood_sad_0, R.drawable.widget_mood_sad_1, R.drawable.widget_mood_sad_2, R.drawable.widget_mood_sad_3, R.drawable.widget_mood_sad_4, R.drawable.widget_mood_sad_5, R.drawable.widget_mood_sad_6, R.drawable.widget_mood_sad_7),
        Kind.ANGRY to intArrayOf(R.drawable.widget_mood_angry_0, R.drawable.widget_mood_angry_1, R.drawable.widget_mood_angry_2, R.drawable.widget_mood_angry_3, R.drawable.widget_mood_angry_4, R.drawable.widget_mood_angry_5, R.drawable.widget_mood_angry_6, R.drawable.widget_mood_angry_7),
        Kind.FURIOUS to intArrayOf(R.drawable.widget_mood_furious_0, R.drawable.widget_mood_furious_1, R.drawable.widget_mood_furious_2, R.drawable.widget_mood_furious_3, R.drawable.widget_mood_furious_4, R.drawable.widget_mood_furious_5, R.drawable.widget_mood_furious_6, R.drawable.widget_mood_furious_7),
        Kind.CELEBRATE to intArrayOf(R.drawable.widget_mood_celebrate_0, R.drawable.widget_mood_celebrate_1, R.drawable.widget_mood_celebrate_2, R.drawable.widget_mood_celebrate_3, R.drawable.widget_mood_celebrate_4, R.drawable.widget_mood_celebrate_5, R.drawable.widget_mood_celebrate_6, R.drawable.widget_mood_celebrate_7)
    )

    /** تعداد روزهای پشت‌سرهمِ بدون درس، قبل از امروز (حداکثر ۷). اگه هنوز هیچ روزی ثبت نشده ۰ برمی‌گردونه. */
    fun lag(c: Context): Int {
        val s = Store.days(c)
        if (s.isEmpty() || Store.isDone(c)) return 0
        var d = LocalDate.now().minusDays(1)
        var n = 0
        while (n < 7 && !s.contains(d.toString())) { n++; d = d.minusDays(1) }
        return n
    }

    /**
     * امتیاز تاخیر:
     *  روزهای بدون درس + ۱ اگه عملکرد آزمون‌ها ضعیف/ثبت‌نشده + ۱ اگه آزمون تا ۱ روز دیگه‌ست و امروز درس نخوندی.
     *  ۰ آروم ، ۱ نگران ، ۲ ناراحت ، ۳–۴ عصبانی ، ۵+ خیلی عصبانی
     */
    fun current(c: Context): Kind {
        if (Store.celebrating(c)) return Kind.CELEBRATE
        val intensity = Perf.intensity(c)   // ۰ آرام (عملکرد خوب) ، ۱ معمولی ، ۲ جدی (ضعیف)
        if (Store.isDone(c)) {
            return when {
                intensity == 0 || Store.streak(c) >= 7 && intensity < 2 -> Kind.ECSTATIC
                intensity == 2 -> Kind.CALM
                else -> Kind.HAPPY
            }
        }
        var pts = lag(c)
        if (intensity == 2) pts += 1
        val next = Programs.next(c)
        if (next != null && next.second <= 1L) pts += 1
        return when {
            pts <= 0 -> if (intensity == 0) Kind.HAPPY else Kind.CALM
            pts == 1 -> Kind.WORRIED
            pts == 2 -> Kind.SAD
            pts <= 4 -> Kind.ANGRY
            else -> Kind.FURIOUS
        }
    }

    fun apply(c: Context, v: RemoteViews) {
        val frames = FRAMES.getValue(current(c))
        for (i in FRAME_IDS.indices) v.setImageViewResource(FRAME_IDS[i], frames[i])
    }
}
