package com.example.studystreak

import android.content.Context
import org.json.JSONObject
import kotlin.random.Random

/** نکته‌های حفظی: فعل‌های بی‌قاعده، اتحادهای مثلثاتی و فرمول‌های فیزیک (از فایل‌های assets/memo_*.json) */
object Memo {
    class Item(val subject: String, val tag: String, val where: String, val head: String, val main: String, val note: String)

    val SUBJECTS = listOf("english" to "🔤 انگلیسی", "math" to "📐 ریاضی", "physics" to "⚡ فیزیک")
    val INTERVALS = intArrayOf(1, 2, 4, 24)

    private var data: Map<String, List<Item>>? = null
    private val perms = HashMap<String, List<Int>>()

    private val EN_NOTES = mapOf(
        "هر سه شکل یکسان" to "این فعل‌ها هر سه شکلشون مثل همه؛ فقط معنی‌ش رو یادت بمونه",
        "شکل اول و سوم یکسان" to "شکل اول و سوم یکیه، فقط شکل دوم (گذشته‌ی ساده) فرق داره",
        "هر سه شکل متفاوت" to "هر سه شکل فرق دارن: شکل اول، دوم (گذشته‌ی ساده)، سوم (اسم مفعول). هر سه تا رو با هم حفظ کن",
        "شکل دوم و سوم یکسان" to "شکل دوم و سوم یکیه، فقط شکل اول فرق داره",
        "شکل اول و دوم یکسان" to "شکل اول و دوم یکیه، فقط شکل سوم (اسم مفعول) فرق داره"
    )

    private val MATH_NOTES = mapOf(
        "اتحادهای پایه" to "اتحادهای بنیادی مثلثات؛ پایه‌ی ساده‌کردن عبارت‌ها و اثبات اتحادهاست",
        "زاویه‌های قرینه و مکمل" to "برای تبدیل زاویه‌ی منفی یا π − α به یه زاویه‌ی آشنا",
        "زاویه‌های مرتبط با π/2" to "تبدیل سینوس و کسینوس به همدیگه وقتی π/2 اضافه یا کم می‌شه",
        "مجموع و تفاضل دو زاویه" to "محاسبه‌ی نسبت‌های مثلثاتی زاویه‌هایی مثل ۷۵° با شکستنشون به زاویه‌های آشنا",
        "زاویه دوبرابر" to "ساده‌کردن عبارت‌ها و حل معادله وقتی زاویه 2α شده",
        "کاهش توان" to "پایین‌آوردن توان سینوس و کسینوس برای ساده‌سازی و حل معادله"
    )

    /** فرمول‌ها همیشه چپ‌به‌راست نمایش داده بشن */
    fun ltr(s: String) = "\u202A$s\u202C"

    private fun load(c: Context): Map<String, List<Item>> {
        data?.let { return it }
        val out = LinkedHashMap<String, MutableList<Item>>()
        val seen = HashSet<String>()
        for (file in listOf("memo_main.json", "memo_verbs2.json", "memo_physics.json")) {
            val text = c.assets.open(file).bufferedReader(Charsets.UTF_8).use { it.readText() }
            val subs = JSONObject(text).getJSONArray("subjects")
            for (i in 0 until subs.length()) {
                val s = subs.getJSONObject(i)
                val id = s.getString("id")
                val groups = s.getJSONArray("groups")
                for (g in 0 until groups.length()) {
                    val gj = groups.getJSONObject(g)
                    val gt = gj.getString("title")
                    val grade = gj.optString("grade", "")
                    val items = gj.getJSONArray("items")
                    for (k in 0 until items.length()) {
                        val o = items.getJSONObject(k)
                        val item = when (id) {
                            "english" -> Item(id, "🔤 فعل بی‌قاعده", gt, o.getString("fa"),
                                "${o.getString("v1")}  →  ${o.getString("v2")}  →  ${o.getString("v3")}",
                                EN_NOTES[gt] ?: "قسمت اول، دوم و سوم فعل به‌همراه معنی")
                            "math" -> Item(id, "📐 اتحاد مثلثاتی", gt, "", o.getString("formula"),
                                MATH_NOTES[gt] ?: "اتحاد مثلثاتی حفظی")
                            else -> Item(id, "⚡ فیزیک $grade", gt, o.optString("name"), o.getString("formula"),
                                "فرمول حفظی پایه‌ی $grade؛ برای حل سریع تست‌های کنکور باید از حفظ باشه")
                        }
                        if (seen.add("$id|${item.main}")) out.getOrPut(id) { mutableListOf() }.add(item)
                    }
                }
            }
        }
        data = out
        return out
    }

    private fun enabled(c: Context): List<Pair<String, List<Item>>> =
        load(c).filter { Store.memoSubject(c, it.key) && it.value.isNotEmpty() }.toList()

    /** شماره‌ی نوبت: با گذشت هر بازه (۱، ۲، ۴ ساعت یا روزانه) یکی بالا می‌ره + دکمه‌ی قبلی/بعدی */
    fun counter(c: Context): Int =
        (System.currentTimeMillis() / 3_600_000L / Store.memoHours(c)).toInt() + Store.memoOffset(c)

    fun at(c: Context, n: Int): Item? {
        val subs = enabled(c)
        if (subs.isEmpty()) return null
        val (id, list) = subs[Math.floorMod(n, subs.size)]
        val perm = perms.getOrPut(id) { (0 until list.size).shuffled(Random(id.hashCode().toLong())) }
        return list[perm[Math.floorMod(n / subs.size, list.size)]]
    }

    fun current(c: Context): Item? = at(c, counter(c))

    /** متن نوتیف: خط اول فرمول (برای حالت جمع‌شده) و بعدش توضیح */
    fun lines(it: Item): String {
        val where = if (it.head.isNotEmpty()) "${it.head} · ${it.where}" else it.where
        return "${ltr(it.main)}\n$where\n${it.note}"
    }

    fun sizeFor(len: Int, big: Boolean): Float = when {
        len <= 18 -> if (big) 28f else 21f
        len <= 30 -> if (big) 22f else 17f
        len <= 48 -> if (big) 17f else 14f
        else -> if (big) 14f else 12f
    }

    fun bgRes(subject: String) = when (subject) {
        "english" -> R.drawable.memo_bg_english
        "math" -> R.drawable.memo_bg_math
        else -> R.drawable.memo_bg_physics
    }
}
