package com.tayebi.islamiclauncher.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.net.URLEncoder

// ───────────── الأذكار المحلية للشريط المتحرك (assets/adhkar.json) ─────────────
object LocalAdhkar {
    fun load(ctx: Context): List<String> = try {
        val a = JSONArray(ctx.assets.open("adhkar.json").bufferedReader().use { it.readText() })
        (0 until a.length()).map { a.getString(it) }
    } catch (e: Exception) {
        emptyList()
    }
}

// ───────────── القنوات التلفزيونية (iptv-org) ─────────────
data class Channel(val name: String, val url: String, val logo: String, val id: String, val referrer: String = "", val ua: String = "", val group: String = "")

class ChannelRepo(private val ctx: Context) {
    private val dir = File(ctx.filesDir, "iptv").apply { mkdirs() }
    private val base = "https://iptv-org.github.io/iptv"
    private val ttl = 12 * 3600_000L

    private fun text(name: String, url: String, force: Boolean): String? {
        val f = File(dir, name)
        val fresh = f.exists() && System.currentTimeMillis() - f.lastModified() < ttl
        if (fresh && !force) return f.readText()
        return try {
            Http.getText(url, 40000).also { f.writeText(it) }
        } catch (e: Exception) {
            if (f.exists()) f.readText() else null // عند فشل الشبكة نعرض النسخة المخزنة
        }
    }

    /** مفاتيح النتيجة: arabic, religious, dz, sports */
    suspend fun load(force: Boolean = false): Map<String, List<Channel>>? = withContext(Dispatchers.IO) {
        val ara = text("ara.m3u", "$base/languages/ara.m3u", force)
        val rel = text("religious.m3u", "$base/categories/religious.m3u", force)
        val spo = text("sports.m3u", "$base/categories/sports.m3u", force)
        val dz = text("dz.m3u", "$base/countries/dz.m3u", force)
        if (ara == null && rel == null && spo == null && dz == null) return@withContext null
        val arabic = ara?.let { parse(it) } ?: emptyList()
        val araUrls = arabic.map { it.url }.toSet()
        val relRe = Regex("(quran|qur'an|koran|makkah|mecca|madin|sunnah|sunna|islam|iqra|قرآن|القرآن|مكة|المدينة|السنة|إقرأ|اقرأ|ديني|الشارقة|الكويت|المجد|الرسالة|rissala|risala|majd|almajd|ahlulbayt|huda)", RegexOption.IGNORE_CASE)
        val religious = (rel?.let { parse(it) } ?: emptyList()).filter { it.url in araUrls || relRe.containsMatchIn(it.name) }
        val spoRe = Regex("(bein|ssc|alkass|al kass|arryadia|riyadia|ad sports|abu dhabi sport|dubai sport|sport|رياض|الكأس|echorouk|heddaf|هداف)", RegexOption.IGNORE_CASE)
        val sports = (spo?.let { parse(it) } ?: emptyList()).filter { it.url in araUrls || spoRe.containsMatchIn(it.name) }
        val dzList = (dz?.let { parse(it) } ?: emptyList()) + arabic.filter { it.id.contains(".dz", true) || it.name.contains("Algeria", true) }
        // قائمة المستخدم المضمّنة (assets/channels.m3u) تأتي أولاً في كل تبويب
        val mine = try { parse(ctx.assets.open("channels.m3u").bufferedReader(Charsets.UTF_8).readText(), true) } catch (t: Throwable) { emptyList() }
        fun g(title: String) = mine.filter { it.group == title }
        // الأيقونات الناقصة: نكمّلها من ملف iptv-org الرسمي (logos.json) بمطابقة tvg-id
        val logos: Map<String, String> = try {
            val txt = text("logos.json", "https://iptv-org.github.io/api/logos.json", force)
            val best = HashMap<String, Pair<Int, String>>()
            if (txt != null) {
                val arr = org.json.JSONArray(txt)
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val area = o.optInt("width") * o.optInt("height")
                    val ch = o.optString("channel")
                    val url = o.optString("url")
                    if (ch.isEmpty() || !url.startsWith("http") || url.endsWith(".svg")) continue
                    val cur = best[ch]
                    if (cur == null || area > cur.first) best[ch] = area to url
                }
            }
            best.mapValues { it.value.second }
        } catch (t: Throwable) { emptyMap() }
        fun fill(l: List<Channel>) = l.map { c ->
            if (c.logo.isNotBlank() || c.id.isBlank()) c else c.copy(logo = logos[c.id.substringBefore('@')] ?: "")
        }
        mapOf(
            "arabic" to fill((g("عربية") + arabic).distinctBy { it.url }),
            "religious" to fill((g("دينية") + religious).distinctBy { it.url }),
            "dz" to fill((g("الجزائرية") + dzList).distinctBy { it.url }),
            "sp_dz" to g("رياضية جزائرية"),
            "sp_ar" to fill((g("رياضية عربية") + sports).distinctBy { it.url }),
            "sp_world" to g("رياضية عالمية")
        )
    }

    private val attr = Regex("([A-Za-z0-9-]+)=\"([^\"]*)\"")

    /** تحليل ملف M3U: tvg-id و tvg-logo و group-title والاسم والرابط. */
    fun parse(src: String, keepGroup: Boolean = false): List<Channel> {
        val out = ArrayList<Channel>()
        var info: String? = null
        var ref = ""
        var ua = ""
        for (raw in src.lineSequence()) {
            val l = raw.trim()
            when {
                l.startsWith("#EXTINF") -> { info = l; ref = ""; ua = "" }
                l.startsWith("#EXTVLCOPT:http-referrer=") -> ref = l.substringAfter("=")
                l.startsWith("#EXTVLCOPT:http-user-agent=") -> ua = l.substringAfter("=")
                l.startsWith("http") && info != null -> {
                    val m = attr.findAll(info).associate { it.groupValues[1] to it.groupValues[2] }
                    val name = info.substringAfterLast(",").trim().ifBlank { m["tvg-id"] ?: "?" }
                    out.add(Channel(name, l, m["tvg-logo"] ?: "", m["tvg-id"] ?: "", m["http-referrer"] ?: ref, m["http-user-agent"] ?: ua, if (keepGroup) m["group-title"] ?: "" else ""))
                    info = null
                }
            }
        }
        return out
    }
}

// ───────────── البودكاست (iTunes Search API + RSS) ─────────────
data class Podcast(val title: String, val author: String, val feed: String, val art: String)
data class Episode(val title: String, val url: String, val duration: String, val date: String)

object PodcastRepo {
    suspend fun search(q: String, lang: String): List<Podcast> = withContext(Dispatchers.IO) {
        val country = if (lang == "ar") "&country=SA" else ""
        val body = Http.get("https://itunes.apple.com/search?term=${URLEncoder.encode(q, "UTF-8")}&media=podcast&limit=30$country")
        val arr = JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
        (0 until arr.length()).mapNotNull {
            val o = arr.getJSONObject(it)
            val feed = o.optString("feedUrl")
            if (feed.isBlank()) null
            else Podcast(o.optString("collectionName"), o.optString("artistName"), feed, o.optString("artworkUrl600").ifBlank { o.optString("artworkUrl100") })
        }
    }

    suspend fun episodes(feed: String): Pair<Podcast?, List<Episode>> = withContext(Dispatchers.IO) {
        val xml = Http.getText(feed.replace("http://", "https://"), 25000)
        val p = XmlPullParserFactory.newInstance().newPullParser()
        p.setInput(xml.reader())
        val eps = ArrayList<Episode>()
        var chTitle = ""
        var chArt = ""
        var inItem = false
        var t = ""; var u = ""; var d = ""; var dt = ""
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT && eps.size < 80) {
            when (ev) {
                XmlPullParser.START_TAG -> when (p.name) {
                    "item" -> { inItem = true; t = ""; u = ""; d = ""; dt = "" }
                    "title" -> { val x = p.nextText().trim(); if (inItem) t = x else if (chTitle.isBlank()) chTitle = x }
                    "enclosure" -> if (inItem) u = p.getAttributeValue(null, "url") ?: ""
                    "itunes:duration" -> if (inItem) d = p.nextText().trim()
                    "pubDate" -> if (inItem) dt = p.nextText().trim().take(16)
                    "itunes:image" -> if (!inItem && chArt.isBlank()) chArt = p.getAttributeValue(null, "href") ?: ""
                }
                XmlPullParser.END_TAG -> if (p.name == "item") {
                    inItem = false
                    if (u.isNotBlank()) eps.add(Episode(t, u, d, dt))
                }
            }
            ev = p.next()
        }
        Podcast(chTitle, "", feed, chArt) to eps
    }
}

// ───────────── التفسير (spa5k/tafsir_api عبر jsDelivr) ─────────────
data class TafsirItem(val ayah: Int, val text: String)

class TafsirRepo(ctx: Context) {
    private val dir = File(ctx.filesDir, "tafsir").apply { mkdirs() }

    suspend fun surah(slug: String, n: Int): List<TafsirItem> = withContext(Dispatchers.IO) {
        val f = File(dir, "$slug-$n.json")
        if (!f.exists() || f.length() < 50) Http.download("https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@main/tafsir/$slug/$n.json", f)
        val a = JSONArray(f.readText())
        (0 until a.length()).map {
            val o = a.getJSONObject(it)
            TafsirItem(o.optString("ayah").toIntOrNull() ?: 0, o.optString("text"))
        }
    }

    companion object {
        val EDITIONS = listOf(
            Triple("ar-tafsir-muyassar", "التفسير الميسر", "Al-Muyassar"),
            Triple("ar-tafsir-as-saadi", "تفسير السعدي", "As-Sa'di"),
            Triple("ar-tafsir-ibn-kathir", "تفسير ابن كثير", "Ibn Kathir"),
            Triple("ar-tafsir-al-jalalayn", "تفسير الجلالين", "Al-Jalalayn")
        )
    }
}
