package com.example.studystreak

/** رنگ پس‌زمینه‌ی ویجت و کارت اصلی بسته به ساعت روز: صبح، ظهر، غروب، شب */
object DayTheme {
    fun period(hour: Int) = when (hour) { in 5..10 -> 0; in 11..15 -> 1; in 16..19 -> 2; else -> 3 }

    fun bgRes(hour: Int) = when (period(hour)) {
        0 -> R.drawable.widget_bg_morning
        1 -> R.drawable.widget_bg_noon
        2 -> R.drawable.widget_bg_evening
        else -> R.drawable.widget_bg_night
    }

    fun colors(hour: Int): Pair<Int, Int> = when (period(hour)) {
        0 -> 0xFF00838F.toInt() to 0xFF0288D1.toInt()
        1 -> 0xFF1B4FD8.toInt() to 0xFF0A1F8F.toInt()
        2 -> 0xFFE65100.toInt() to 0xFFAD1457.toInt()
        else -> 0xFF1A1F5C.toInt() to 0xFF4A1A7A.toInt()
    }
}
