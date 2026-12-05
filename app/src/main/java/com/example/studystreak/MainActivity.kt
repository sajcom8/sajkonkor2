package com.example.studystreak

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.AnimationDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Button
import android.widget.CheckBox
import android.widget.Chronometer
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

class MainActivity : Activity() {
    private val BG = 0xFF0B1437.toInt()
    private val CARD = 0xFF16224F.toInt()
    private lateinit var root: LinearLayout
    private var tab = 0
    private val open = mutableSetOf<String>()
    private val autoOpened = mutableSetOf<Int>()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun bg(color: Int, r: Int = 20) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }
    private fun grad(c1: Int, c2: Int, r: Int = 24) =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(c1, c2)).apply { cornerRadius = dp(r).toFloat() }
    private fun darken(c: Int) = Color.rgb((Color.red(c) * 0.55).toInt(), (Color.green(c) * 0.55).toInt(), (Color.blue(c) * 0.55).toInt())
    private fun lighten(c: Int) = Color.rgb((Color.red(c) + 255) / 2, (Color.green(c) + 255) / 2, (Color.blue(c) + 255) / 2)

    private fun tv(t: String, size: Float, color: Int = Color.WHITE, bold: Boolean = false) = TextView(this).apply {
        text = t; textSize = size; setTextColor(color)
        if (bold) typeface = Typeface.DEFAULT_BOLD
        textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    }

    private fun box(d: Drawable, pad: Int = 16) = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; background = d
        setPadding(dp(pad), dp(pad), dp(pad), dp(pad))
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) }
    }

    /** شخصیت انیمیشنی (۸ فریم، ۱۱۰ میلی‌ثانیه) یا فقط یه فریم ثابت */
    private fun mascot(kind: Mood.Kind, sizeDp: Int, animate: Boolean): ImageView {
        val frames = Mood.frames(kind)
        return ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
            scaleType = ImageView.ScaleType.FIT_CENTER
            if (animate) {
                val ad = AnimationDrawable()
                frames.forEach { ad.addFrame(resources.getDrawable(it, theme), 110) }
                ad.isOneShot = false
                setImageDrawable(ad)
                post { ad.start() }
            } else setImageResource(frames[0])
        }
    }

    private fun timerView() = Chronometer(this).apply {
        isCountDown = true; format = "⏳ %s تا پایان امروز"
        base = SystemClock.elapsedRealtime() + Programs.msToMidnight()
        setTextColor(0xFFFFE082.toInt()); textSize = 14f; typeface = Typeface.DEFAULT_BOLD
        setPadding(0, 0, 0, dp(10)); start()
    }

    private fun pill(label: String, color: Int, textColor: Int = Color.WHITE, onClick: () -> Unit) = TextView(this).apply {
        text = label; textSize = 14f; setTextColor(textColor); typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        background = bg(color, 14); setPadding(dp(16), dp(10), dp(16), dp(10)); setOnClickListener { onClick() }
    }

    /** دیالوگ کاملاً سفارشی با رنگ‌های ثابت (مستقل از تم گوشی) تا متن‌ها همیشه خوانا باشن */
    private fun cardDialog(content: (LinearLayout, Dialog) -> Unit): Dialog {
        val d = Dialog(this)
        d.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; background = bg(CARD, 24)
            setPadding(dp(20), dp(18), dp(20), dp(16)); layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        content(card, d)
        d.setContentView(card)
        d.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout((resources.displayMetrics.widthPixels * 0.9).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        }
        return d
    }

    private fun centered(v: View): View { (v.layoutParams as LinearLayout.LayoutParams).gravity = Gravity.CENTER_HORIZONTAL; return v }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = BG
        window.navigationBarColor = BG
        val scroll = ScrollView(this).apply { setBackgroundColor(BG); layoutDirection = View.LAYOUT_DIRECTION_RTL }
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(36), dp(16), dp(32))
        }
        scroll.addView(root)
        setContentView(scroll)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "reminder", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<ReminderWorker>(1, TimeUnit.HOURS).build())
    }

    override fun onNewIntent(i: Intent) { super.onNewIntent(i); intent = i }

    override fun onResume() {
        super.onResume()
        render()
        intent?.getStringExtra("askKey")?.let { key ->
            intent.removeExtra("askKey")
            getSystemService(android.app.NotificationManager::class.java).cancel(3)
            ExamData.ALL.find { it.key == key }?.let { showResultDialog(it, true) }
        }
    }

    private fun prep(d: Long) = when {
        d == 0L -> "نفس عمیق، مدیریت زمان، اول سؤال‌های راحت 💪"
        d == 1L -> "امشب مرور سبک و خواب کافی 😴 همه‌چی خوبه"
        d <= 3 -> "وقت مرور آرومه و تست‌زنی 🔁 تو آماده‌ای"
        d <= 7 -> "مباحث این آزمون رو یه دور بخون و تست بزن 📚"
        else -> "از همین الان مباحثش رو تو برنامه‌ی هفته‌ات بچین 🗓️"
    }

    private fun render() {
        root.removeAllViews()
        val today = LocalDate.now()
        val done = Store.isDone(this)

        // عنوان و لوگو
        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(14) }
        }
        titleRow.addView(ImageView(this).apply {
            setImageResource(R.mipmap.ic_launcher_round); layoutParams = LinearLayout.LayoutParams(dp(48), dp(48))
        })
        val tcol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tcol.addView(tv("کنکوریار", 22f, Color.WHITE, true))
        tcol.addView(tv("همیار تو تا قبولی 🔥", 12f, 0xFF9AA5D6.toInt()))
        titleRow.addView(tcol, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(12) })
        root.addView(titleRow)

        // کارت زنجیره + شخصیت انیمیشنی + تایمر
        val (tc1, tc2) = DayTheme.colors(java.time.LocalTime.now().hour)
        val h = box(grad(tc1, tc2), 18)
        val hrow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        hrow.addView(mascot(Mood.current(this), 92, true))
        val hcol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        hcol.addView(tv("🔥 ${Programs.fa(Store.streak(this))} روز", 32f, 0xFFFFB300.toInt(), true))
        hcol.addView(tv(Messages.pick(this), 14f).apply { setPadding(0, dp(4), 0, 0); setLineSpacing(0f, 1.2f) })
        hrow.addView(hcol, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(10) })
        h.addView(hrow)
        if (!done) h.addView(timerView().apply { setPadding(0, dp(10), 0, dp(8)) })
        h.addView(Button(this).apply {
            text = if (done) "✔ امروز ثبت شد" else "✅ درس خوندم"
            setTextColor(Color.WHITE); typeface = Typeface.DEFAULT_BOLD; isEnabled = !done
            background = bg(if (done) 0x55FFFFFF else 0xFF58CC02.toInt(), 16)
            setOnClickListener { Store.markDone(this@MainActivity); render(); StudyWidget.refresh(this@MainActivity); showCelebrate() }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(if (done) 10 else 0) })
        root.addView(h)

        // شمارش معکوس کنکور
        val k = ChronoUnit.DAYS.between(today, Messages.KONKOOR_DATE)
        if (k >= 0) {
            val start = LocalDate.of(2026, 9, 23)
            val total = ChronoUnit.DAYS.between(start, Messages.KONKOOR_DATE).coerceAtLeast(1)
            val passed = ChronoUnit.DAYS.between(start, today).coerceIn(0, total)
            val b = box(bg(CARD), 16)
            b.addView(tv("⏳ ${Programs.fa(k)} روز تا کنکور", 15f, Color.WHITE, true))
            val bar = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; background = bg(0x33FFFFFF, 8)
                layoutParams = LinearLayout.LayoutParams(-1, dp(10)).apply { topMargin = dp(10) }
            }
            bar.addView(View(this).apply {
                background = bg(0xFFFFB300.toInt(), 8)
                layoutParams = LinearLayout.LayoutParams(0, -1, passed.toFloat().coerceAtLeast(0.01f))
            })
            bar.addView(View(this).apply { layoutParams = LinearLayout.LayoutParams(0, -1, (total - passed).toFloat().coerceAtLeast(0.01f)) })
            b.addView(bar)
            root.addView(b)
        }

        performanceCard()

        // آزمون بعدی (با شخصیت آرام و دلگرم‌کننده)
        Programs.next(this)?.let { (e, d) ->
            val col = Programs.COLORS[e.program]
            val hero = box(grad(col, darken(col)), 20)
            val hr = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val hc = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            hc.addView(tv("📝 آزمون بعدی تو", 13f, 0xCCFFFFFF.toInt()))
            hc.addView(tv(when (d) { 0L -> "امروزه! 🏁"; 1L -> "فردا! 🌙"; else -> "${Programs.fa(d)} روز مونده" }, 28f, Color.WHITE, true))
            hc.addView(tv("${Programs.ICONS[e.program]} ${Programs.NAMES[e.program]} · ${e.label} (${Programs.dayName(e.date)})", 14f, Color.WHITE, true))
            hc.addView(tv(e.title, 12f, 0xDDFFFFFF.toInt()))
            hc.addView(tv(prep(d), 13f, 0xFFFFE082.toInt()).apply { setPadding(0, dp(8), 0, 0) })
            hr.addView(hc, LinearLayout.LayoutParams(0, -2, 1f))
            hr.addView(mascot(Mood.forExam(d), 76, true))
            hero.addView(hr)
            root.addView(hero)
        }

        memoCard()

        // تب‌ها
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(8) }
        }
        for (i in 0..2) {
            val sel = i == tab
            row.addView(TextView(this).apply {
                text = "${Programs.ICONS[i]}\n${Programs.NAMES[i]}"; textSize = 13f; gravity = Gravity.CENTER
                setTextColor(if (sel) Color.WHITE else 0xFFB0B8D9.toInt()); typeface = Typeface.DEFAULT_BOLD
                setPadding(dp(4), dp(10), dp(4), dp(10))
                background = bg(if (sel) Programs.COLORS[i] else CARD, 16)
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(4); marginEnd = dp(4) }
                setOnClickListener { tab = i; render() }
            })
        }
        root.addView(row)
        root.addView(CheckBox(this).apply {
            text = "یادآوری این برنامه در ویجت و نوتیفیکیشن"; setTextColor(0xFFDDE3FF.toInt()); textSize = 13f
            isChecked = Store.programOn(this@MainActivity, tab)
            setOnCheckedChangeListener { _, on ->
                Store.setProgram(this@MainActivity, tab, on); StudyWidget.refresh(this@MainActivity)
            }
        })
        root.addView(tv(Programs.INFO[tab], 12f, 0xFF9AA5D6.toInt()).apply { setPadding(dp(4), 0, dp(4), dp(12)) })

        // لیست آزمون‌ها
        val list = Programs.upcoming(this, tab)
        if (list.isEmpty()) root.addView(tv("آزمونی باقی نمونده 🎉", 15f).apply { setPadding(0, dp(16), 0, 0) })
        list.forEachIndexed { idx, e ->
            if (idx == 0 && autoOpened.add(tab)) open.add(e.key)
            root.addView(examCard(e, e.key))
        }
        val past = Programs.past(this, tab)
        if (past.isNotEmpty()) {
            root.addView(tv("📚 آزمون‌های برگزارشده (ثبت و ویرایش نتیجه)", 14f, 0xFFDDE3FF.toInt(), true).apply { setPadding(dp(4), dp(12), 0, dp(8)) })
            past.forEach { root.addView(examCard(it, it.key)) }
        }
    }

    /** کارت «حفظی»: فعل بی‌قاعده، اتحاد مثلثاتی و فرمول فیزیک، با قبلی/بعدی و تنظیم بازه و درس‌ها */
    private fun memoCard() {
        val m = Memo.current(this)
        val b = box(grad(0xFF2A1B6B.toInt(), 0xFF4527A0.toInt()), 16)
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        head.addView(tv("🧠 حفظی", 16f, Color.WHITE, true), LinearLayout.LayoutParams(0, -2, 1f))
        val hrs = Store.memoHours(this)
        head.addView(pill(if (hrs == 24) "تغییر روزانه" else "تغییر هر ${Programs.fa(hrs)} ساعت", 0x33FFFFFF) {
            val i = Memo.INTERVALS.indexOf(hrs)
            Store.setMemoHours(this, Memo.INTERVALS[(i + 1) % Memo.INTERVALS.size]); render(); StudyWidget.refresh(this)
        }.apply { textSize = 12f; setPadding(dp(12), dp(6), dp(12), dp(6)) })
        b.addView(head)
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(0, dp(10), 0, dp(6)) }
        Memo.SUBJECTS.forEach { (id, label) ->
            val on = Store.memoSubject(this, id)
            chips.addView(TextView(this).apply {
                text = label; textSize = 12f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
                setTextColor(if (on) Color.WHITE else 0xFFB0B8D9.toInt())
                background = bg(if (on) 0xFF7C4DFF.toInt() else 0x22FFFFFF, 12); setPadding(dp(6), dp(8), dp(6), dp(8))
                layoutParams = LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(3); marginEnd = dp(3) }
                setOnClickListener {
                    val enabledCount = Memo.SUBJECTS.count { Store.memoSubject(this@MainActivity, it.first) }
                    if (on && enabledCount <= 1) return@setOnClickListener
                    Store.setMemoSubject(this@MainActivity, id, !on); render(); StudyWidget.refresh(this@MainActivity)
                }
            })
        }
        b.addView(chips)
        if (m != null) {
            b.addView(tv("${m.tag} · ${m.where}", 12f, 0xFFFFE082.toInt(), true))
            if (m.head.isNotEmpty()) b.addView(tv(m.head, 16f, Color.WHITE, true).apply { setPadding(0, dp(4), 0, 0) })
            b.addView(tv(Memo.ltr(m.main), if (m.main.length > 40) 17f else if (m.main.length > 24) 21f else 26f, Color.WHITE, true).apply {
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                textDirection = View.TEXT_DIRECTION_LTR; textAlignment = View.TEXT_ALIGNMENT_CENTER
                setPadding(0, dp(10), 0, dp(10))
            })
            b.addView(tv(m.note, 12f, 0xFFE0E4FF.toInt()).apply { setLineSpacing(0f, 1.15f) })
            val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) } }
            nav.addView(pill("◀ قبلی", 0x33FFFFFF) { Store.memoBump(this, -1); render(); StudyWidget.refresh(this) },
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
            nav.addView(pill("بعدی ▶", 0xFF7C4DFF.toInt()) { Store.memoBump(this, 1); render(); StudyWidget.refresh(this) },
                LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(6) })
            b.addView(nav)
        } else b.addView(tv("حداقل یه درس رو روشن کن", 13f, 0xFFE0E4FF.toInt()))
        root.addView(b)
    }

    private fun statusText(r: ExamResult?) = when {
        r == null -> "📝 نتیجه ثبت نشده"
        !r.attended -> "❌ شرکت نکردم"
        r.score == null -> "✅ شرکت کردم"
        else -> "✅ ${Programs.fa(Programs.fmt(r.score))}٪"
    }

    private fun performanceCard() {
        val rec = Perf.recorded(this)
        val inten = Perf.intensity(this)
        val b = box(bg(CARD), 16)
        val head = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val lastLevel = Perf.last(this)?.level
        head.addView(mascot(if (lastLevel == null) Mood.Kind.CALM else Mood.forLevel(lastLevel), 40, false))
        head.addView(tv("📊 کارنامه‌ی من", 15f, Color.WHITE, true), LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8) })
        b.addView(head)
        if (rec.isEmpty()) {
            b.addView(tv("بعد از اولین آزمون، نتیجه‌ات رو توی کارت همون آزمون ثبت کن تا پیام‌ها و شدت یادآوری‌ها با عملکردت تنظیم بشن.", 12f, 0xFF9AA5D6.toInt()).apply { setPadding(0, dp(6), 0, 0) })
        } else {
            val att = rec.count { it.second.attended }
            val avg = Perf.average(this)
            b.addView(tv("شرکت در ${Programs.fa(att)} از ${Programs.fa(rec.size)} آزمون" + (avg?.let { " · میانگین ${Programs.fa(Programs.fmt(it))}٪" } ?: ""), 12f, 0xFFDDE3FF.toInt()).apply { setPadding(0, dp(4), 0, dp(8)) })
            val bars = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.BOTTOM
                layoutParams = LinearLayout.LayoutParams(-1, dp(96))
            }
            rec.takeLast(8).forEach { (_, r) ->
                val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL }
                val lvl = Perf.levelOf(r)
                val sc = r.score
                val h = if (!r.attended || sc == null) dp(8) else dp((sc.coerceIn(0f, 100f) * 0.6f).toInt() + 6)
                col.addView(tv(if (!r.attended) "✖" else if (sc != null) Programs.fa(Programs.fmt(sc)) else "؟", 10f, Color.WHITE).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER })
                col.addView(View(this).apply { background = bg(Perf.levelColor(lvl), 6); layoutParams = LinearLayout.LayoutParams(dp(18), h).apply { topMargin = dp(2) } })
                bars.addView(col, LinearLayout.LayoutParams(0, -1, 1f))
            }
            b.addView(bars)
        }
        b.addView(tv("شدت یادآوری: ${Perf.intensityLabel(inten)} — ${Perf.reason(this)}", 12f, 0xFFFFE082.toInt()).apply { setPadding(0, dp(10), 0, 0) })
        root.addView(b)
    }

    private fun norm(t: String) = t.map { if (it in '۰'..'۹') '0' + (it - '۰') else if (it == '٫' || it == '،' || it == ',') '.' else if (it == '−') '-' else it }.joinToString("").trim()

    private fun styleChip(chip: TextView, selected: Boolean, color: Int) {
        chip.background = bg(if (selected) color else 0x22FFFFFF, 14)
        chip.setTextColor(if (selected) Color.WHITE else 0xFFC9D0F0.toInt())
    }

    private fun showResultDialog(e: Exam, presetYes: Boolean = false) {
        val cur = Store.result(this, e.key)
        var choice = when { cur != null && !cur.attended -> 2; cur != null || presetYes -> 1; else -> 0 }
        val dlg = cardDialog { card, d ->
            card.addView(centered(mascot(Mood.Kind.CALM, 72, true)))
            card.addView(tv("نتیجه‌ی ${Programs.NAMES[e.program]} ${e.label}", 17f, Color.WHITE, true).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER; setPadding(0, dp(6), 0, dp(12)) })
            val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            val yes = TextView(this).apply { text = "✅ شرکت کردم"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(dp(8), dp(12), dp(8), dp(12)) }
            val no = TextView(this).apply { text = "❌ شرکت نکردم"; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER; setPadding(dp(8), dp(12), dp(8), dp(12)) }
            chips.addView(yes, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
            chips.addView(no, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(6) })
            card.addView(chips)
            val input = EditText(this).apply {
                hint = "درصد کل آزمون (مثلاً 42.5 یا -5)"
                setHintTextColor(0xFF7A83A8.toInt()); setTextColor(0xFF16224F.toInt()); textSize = 15f
                background = bg(0xFFEEF1FF.toInt(), 12); setPadding(dp(14), dp(12), dp(14), dp(12))
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or InputType.TYPE_NUMBER_FLAG_SIGNED
                cur?.score?.let { setText(Programs.fmt(it)) }
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) }
            }
            card.addView(input)
            fun refreshChips() {
                styleChip(yes, choice == 1, 0xFF00B894.toInt()); styleChip(no, choice == 2, 0xFFE53935.toInt())
                input.visibility = if (choice == 1) View.VISIBLE else View.GONE
            }
            yes.setOnClickListener { choice = 1; refreshChips() }
            no.setOnClickListener { choice = 2; refreshChips() }
            refreshChips()
            val err = tv("", 12f, 0xFFFF8A80.toInt()).apply { setPadding(0, dp(6), 0, 0) }
            card.addView(err)
            val btns = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; layoutParams = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(14) } }
            btns.addView(pill("ذخیره", 0xFF58CC02.toInt()) {
                when (choice) {
                    1 -> {
                        val txt = norm(input.text.toString())
                        val sc = if (txt.isEmpty()) null else txt.toFloatOrNull()
                        if (txt.isNotEmpty() && (sc == null || sc < -34f || sc > 100f)) { err.text = "یه عدد بین -۳۴ تا ۱۰۰ وارد کن"; return@pill }
                        Store.setResult(this, e.key, true, sc)
                    }
                    2 -> Store.setResult(this, e.key, false, null)
                    else -> { err.text = "اول انتخاب کن شرکت کردی یا نه"; return@pill }
                }
                d.dismiss()
                val saved = Store.result(this, e.key)!!
                render(); StudyWidget.refresh(this)
                showReaction(e, saved)
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6) })
            btns.addView(pill("انصراف", 0x33FFFFFF) { d.dismiss() }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = dp(6); marginStart = dp(6) })
            if (cur != null) btns.addView(pill("حذف", 0x55E53935, 0xFFFFCDD2.toInt()) {
                Store.clearResult(this, e.key); d.dismiss(); render(); StudyWidget.refresh(this)
            }, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(6) })
            card.addView(btns)
        }
        dlg.show()
    }

    /** بعد از ثبت نتیجه: شخصیت متناسب با نتیجه + پیام انگیزشی */
    private fun showReaction(e: Exam, r: ExamResult) {
        val mood = Mood.forLevel(Perf.levelOf(r))
        cardDialog { card, d ->
            card.addView(centered(mascot(mood, 120, true)))
            card.addView(tv("نتیجه ثبت شد ✅", 17f, Color.WHITE, true).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER; setPadding(0, dp(6), 0, dp(6)) })
            card.addView(tv(Messages.reaction(this, e, r), 15f, 0xFFE8ECFF.toInt()).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER; setLineSpacing(0f, 1.2f) })
            card.addView(pill("باشه 💪", 0xFF58CC02.toInt()) { d.dismiss() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        }.show()
    }

    /** جشن کوچیک بعد از ثبت درس امروز */
    private fun showCelebrate() {
        val n = Store.streak(this)
        cardDialog { card, d ->
            card.addView(centered(mascot(Mood.current(this), 130, true)))
            card.addView(tv("🔥 ${Programs.fa(n)} روز پشت‌سرهم!", 20f, 0xFFFFB300.toInt(), true).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER; setPadding(0, dp(6), 0, dp(6)) })
            card.addView(tv(Messages.pick(this), 15f, 0xFFE8ECFF.toInt()).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER; setLineSpacing(0f, 1.2f) })
            card.addView(pill("ادامه بدیم 🚀", 0xFF58CC02.toInt()) { d.dismiss() }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(16) })
        }.show()
    }

    private fun examCard(e: Exam, key: String): View {
        val col = Programs.COLORS[e.program]
        val d = Programs.daysLeft(e)
        val card = box(bg(CARD, 20), 14)
        val top = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        val badge = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER; background = bg(col, 14)
            setPadding(dp(10), dp(8), dp(10), dp(8)); minimumWidth = dp(64)
        }
        val parts = e.label.split(" ")
        badge.addView(tv(parts[0], 20f, Color.WHITE, true).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER })
        badge.addView(tv(parts.drop(1).joinToString(" "), 12f, Color.WHITE).apply { textAlignment = View.TEXT_ALIGNMENT_CENTER })
        val mid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        mid.addView(tv(e.title, 15f, Color.WHITE, true))
        mid.addView(tv("${Programs.dayName(e.date)} · ${Programs.when_(d)}", 12f, lighten(col)))
        val arrow = tv("▼", 14f, 0xFFB0B8D9.toInt())
        top.addView(badge)
        top.addView(mid, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(12); marginEnd = dp(8) })
        top.addView(arrow)
        card.addView(top)

        if (d <= 0) {
            val r = Store.result(this, e.key)
            val srow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(10), 0, 0) }
            val lvl = r?.let { Perf.levelOf(it) }
            val chipCol = if (lvl == null) 0xFFFFB300.toInt() else Perf.levelColor(lvl)
            srow.addView(mascot(if (lvl == null) Mood.Kind.CALM else Mood.forLevel(lvl), 32, false))
            srow.addView(tv(statusText(r), 13f, Color.WHITE, true).apply {
                background = bg(chipCol and 0x00FFFFFF or 0x55000000, 12); setPadding(dp(10), dp(6), dp(10), dp(6))
            }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8) })
            srow.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
            srow.addView(Button(this).apply {
                text = if (r == null) "ثبت نتیجه" else "ویرایش"; textSize = 12f; setTextColor(Color.WHITE)
                background = bg(col, 12); setPadding(dp(14), 0, dp(14), 0); minHeight = 0; minimumHeight = dp(34)
                setOnClickListener { showResultDialog(e) }
            })
            card.addView(srow)
        }
        val details = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, dp(12), 0, 0) }
        e.items.forEach { (s, content) ->
            val r = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL; background = bg(0x14FFFFFF, 12)
                setPadding(dp(10), dp(8), dp(10), dp(8))
                layoutParams = LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(6) }
            }
            r.addView(tv("${Programs.icon(s)} $s", 13f, lighten(col), true))
            r.addView(tv(content, 13f, 0xFFE8ECFF.toInt()).apply { setLineSpacing(0f, 1.15f) })
            details.addView(r)
        }
        if (e.note.isNotEmpty()) details.addView(tv("ℹ️ ${e.note}", 12f, 0xFF9AA5D6.toInt()).apply { setPadding(dp(4), dp(4), dp(4), 0) })
        val isOpen = key in open
        details.visibility = if (isOpen) View.VISIBLE else View.GONE
        arrow.text = if (isOpen) "▲" else "▼"
        card.addView(details)
        card.setOnClickListener {
            if (key in open) { open.remove(key); details.visibility = View.GONE; arrow.text = "▼" }
            else { open.add(key); details.visibility = View.VISIBLE; arrow.text = "▲" }
        }
        return card
    }
}
