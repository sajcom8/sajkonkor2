package com.example.studystreak

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.LocalTime

/** هر ساعت اجرا می‌شه: ویجت رو آپدیت می‌کنه و (با توجه به شدت یادآوری) نوتیف درس، آزمون و «شرکت کردی؟» می‌فرسته. */
class ReminderWorker(private val c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result {
        StudyWidget.refresh(c)
        val hour = LocalTime.now().hour
        val inten = Perf.intensity(c)
        resultAsk(hour, inten)
        if (hour in 8..23) examReminder(inten)
        if (hour >= 17) postExamTips()
        if (hour in 10..22) memoNotify(hour, inten)
        val hours = when (inten) { 0 -> setOf(9, 12, 15, 18, 21); 2 -> (7..23).toSet(); else -> (9..23).toSet() }
        if (!Store.isDone(c) && hour in hours) studyReminder(hour, inten)
        return Result.success()
    }

    private fun open(id: Int, key: String? = null): PendingIntent {
        val i = Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (key != null) i.putExtra("askKey", key)
        return PendingIntent.getActivity(c, id, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun studyReminder(hour: Int, inten: Int) {
        val mood = Mood.current(c, hour)
        val bg = when (mood) {
            Mood.Kind.ANGRY, Mood.Kind.FURIOUS -> R.drawable.notif_bg_red
            Mood.Kind.WORRIED, Mood.Kind.SAD -> R.drawable.notif_bg_orange
            Mood.Kind.CALM -> R.drawable.notif_bg_blue
            else -> R.drawable.notif_bg_purple
        }
        // مثل دولینگو: از ۱۶ به بعد، تایمر معکوس تا پایان امروز (نجات زنجیره)
        val timer = if (hour >= 16) Programs.msToMidnight() else null
        Notifier.send(c, 1, Notifier.CH_STUDY, bg, 0xFFFF7A00.toInt(), "🔥", Messages.title(), Store.message(c), open(11),
            emptyList(), mood, timer)
    }

    private fun examReminder(inten: Int) {
        val (e, d) = Programs.next(c) ?: return
        val days = when (inten) { 0 -> listOf(0L, 1L, 3L); 2 -> listOf(0L, 1L, 2L, 3L, 4L, 5L, 7L); else -> listOf(0L, 1L, 2L, 3L, 7L) }
        if (d !in days) return
        val key = "${e.program}-${e.date}-$d"
        if (Store.lastExamKey(c) == key) return
        val title = when (d) {
            0L -> "🏁 امروز روز آزمونه!"
            1L -> "⏰ فردا آزمونه!"
            else -> "📝 ${Programs.fa(d)} روز تا آزمون"
        }
        var body = "${Programs.NAMES[e.program]} ${e.label} — ${e.title}\n" + Programs.summary(e)
        if (e.program == 2 && d == 2L) body += "\n📥 جزوه‌ی «معجزه شب آزمون» تو پنل ماز قرار گرفته."
        val bg = when (e.program) { 0 -> R.drawable.notif_bg_purple; 1 -> R.drawable.notif_bg_orange; else -> R.drawable.notif_bg_green }
        if (Notifier.send(c, 2, Notifier.CH_EXAM, bg, Programs.COLORS[e.program], "📝", title, body, open(12), emptyList(), Mood.forExam(d))) Store.setLastExamKey(c, key)
    }

    /** گاهی یه نکته‌ی حفظی (فعل، اتحاد مثلثاتی، فرمول فیزیک) تو نوتیف */
    private fun memoNotify(hour: Int, inten: Int) {
        val hours = when (inten) { 0 -> setOf(12, 18); 2 -> setOf(10, 13, 16, 19, 21); else -> setOf(11, 15, 19) }
        if (hour !in hours) return
        val tag = "memo-${java.time.LocalDate.now()}-$hour"
        if (Store.asked(c, tag)) return
        val m = Memo.current(c) ?: return
        val bg = when (m.subject) { "english" -> R.drawable.notif_bg_green; "math" -> R.drawable.notif_bg_purple; else -> R.drawable.notif_bg_blue }
        if (Notifier.send(c, 5, Notifier.CH_MEMO, bg, 0xFF00B894.toInt(), "🧠", "🧠 ${m.tag}", Memo.lines(m), open(15))) Store.markAsked(c, tag)
    }

    /** عصرِ روز آزمون (بعد از تموم شدنش) چند نکته برای آزمون‌های بعدی می‌فرسته */
    private fun postExamTips() {
        val e = Programs.justEnded(c) ?: return
        if (Programs.daysLeft(e) != 0L) return
        val tag = "tips-${e.key}"
        if (Store.asked(c, tag)) return
        if (Notifier.send(c, 4, Notifier.CH_STUDY, R.drawable.notif_bg_green, 0xFF00B894.toInt(), "💡",
                "💡 نکته‌هایی برای آزمون‌های بعدی", Messages.tips(c, e), open(14), emptyList(), Mood.Kind.HAPPY)) Store.markAsked(c, tag)
    }

    /** چند ساعت بعد از آزمون می‌پرسه شرکت کردی یا نه و نمره‌ات چند شد */
    private fun resultAsk(hour: Int, inten: Int) {
        val maxRepeat = when (inten) { 0 -> 1L; 2 -> 3L; else -> 2L }
        for (e in ExamData.ALL) {
            if (!Store.programOn(c, e.program)) continue
            val since = -Programs.daysLeft(e)
            if (since < 0 || since > 5) continue
            val r = Store.result(c, e.key)
            val needsScore = r != null && r.attended && r.score == null && e.program == 2 && since == 5L
            val stage = when {
                r == null && since == 0L && hour >= Perf.askHour(e) -> "0"
                r == null && since in 1L..maxRepeat && hour >= 10 -> "$since"
                needsScore && hour >= 10 -> "score"
                else -> null
            } ?: continue
            val tag = "${e.key}-$stage"
            if (Store.asked(c, tag)) continue
            val yes = PendingIntent.getActivity(c, 31,
                Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("askKey", e.key),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val no = PendingIntent.getBroadcast(c, 32,
                Intent(c, ResultReceiver::class.java).setAction(ResultReceiver.ACTION_NO).putExtra("key", e.key),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val actions = listOf(
                NotificationCompat.Action.Builder(0, "✅ شرکت کردم", yes).build(),
                NotificationCompat.Action.Builder(0, "❌ نشدم", no).build()
            )
            val late = stage != "0"
            val title = if (stage == "score") "📊 درصد زودبیست چند شد؟" else if (late) "❓ نتیجه‌ی آزمون چی شد؟" else "📊 آزمون تموم شد!"
            if (Notifier.send(c, 3, Notifier.CH_RESULT, R.drawable.notif_bg_pink, 0xFFEC407A.toInt(), "🎯",
                    title, Messages.ask(e, late), yes, actions, Mood.Kind.CALM)) Store.markAsked(c, tag)
            return
        }
    }

    companion object { const val START_HOUR = 9 }
}
