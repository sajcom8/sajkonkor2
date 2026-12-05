package com.example.studystreak

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/** نوتیف‌های رنگی و صدادار کنکوریار */
object Notifier {
    const val CH_STUDY = "study2"
    const val CH_EXAM = "exam2"
    const val CH_RESULT = "result2"
    const val CH_MEMO = "memo2"

    private fun sound(c: Context, res: Int) = Uri.parse("android.resource://${c.packageName}/$res")

    fun canNotify(c: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun ensureChannels(c: Context) {
        val nm = c.getSystemService(NotificationManager::class.java)
        val attr = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()
        fun ch(id: String, name: String, snd: Int, color: Int, vib: LongArray, imp: Int = NotificationManager.IMPORTANCE_HIGH) =
            NotificationChannel(id, name, imp).apply {
                setSound(sound(c, snd), attr); enableVibration(true); vibrationPattern = vib
                enableLights(true); lightColor = color
            }
        nm.createNotificationChannel(ch(CH_STUDY, "یادآوری درس 📚", R.raw.snd_study, 0xFF1B4FD8.toInt(), longArrayOf(0, 180, 90, 180)))
        nm.createNotificationChannel(ch(CH_EXAM, "یادآوری آزمون 📝", R.raw.snd_exam, 0xFF7C4DFF.toInt(), longArrayOf(0, 250, 100, 250, 100, 400)))
        nm.createNotificationChannel(ch(CH_MEMO, "نکته‌ی حفظی 🧠", R.raw.snd_study, 0xFF00B894.toInt(), longArrayOf(0, 120, 80, 120), NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(ch(CH_RESULT, "نتیجه‌ی آزمون 📊", R.raw.snd_result, 0xFFEC407A.toInt(), longArrayOf(0, 120, 80, 120, 80, 120)))
    }

    /** @return true اگه نوتیف ارسال شد */
    fun send(
        c: Context, id: Int, channel: String, bgRes: Int, accent: Int, emoji: String,
        title: String, text: String, tap: PendingIntent, actions: List<NotificationCompat.Action> = emptyList(),
        mood: Mood.Kind? = null, timerMs: Long? = null
    ): Boolean {
        if (!canNotify(c)) return false
        ensureChannels(c)
        val first = text.lineSequence().first()
        fun views(layout: Int, full: Boolean) = RemoteViews(c.packageName, layout).apply {
            setTextViewText(R.id.n_emoji, emoji)
            setTextViewText(R.id.n_title, title)
            setTextViewText(R.id.n_text, if (full) text else first)
            setInt(R.id.n_root, "setBackgroundResource", bgRes)
            if (mood != null) {
                setImageViewResource(R.id.n_mascot, Mood.frames(mood)[0])
                setViewVisibility(R.id.n_mascot, View.VISIBLE); setViewVisibility(R.id.n_emoji, View.GONE)
            } else {
                setViewVisibility(R.id.n_mascot, View.GONE); setViewVisibility(R.id.n_emoji, View.VISIBLE)
            }
            if (timerMs != null) {
                setChronometer(R.id.n_timer, SystemClock.elapsedRealtime() + timerMs, "⏳ %s تا پایان امروز", true)
                setChronometerCountDown(R.id.n_timer, true)
                setViewVisibility(R.id.n_timer, View.VISIBLE)
            } else setViewVisibility(R.id.n_timer, View.GONE)
        }
        val b = NotificationCompat.Builder(c, channel)
            .setSmallIcon(R.drawable.ic_stat_flame).setColor(accent)
            .setContentTitle(title).setContentText(first)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(views(R.layout.notif_small, false))
            .setCustomBigContentView(views(R.layout.notif_big, true))
            .setContentIntent(tap).setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH).setCategory(NotificationCompat.CATEGORY_REMINDER)
        actions.forEach { b.addAction(it) }
        c.getSystemService(NotificationManager::class.java).notify(id, b.build())
        return true
    }
}
