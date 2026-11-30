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
