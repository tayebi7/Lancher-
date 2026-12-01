package com.tayebi.islamiclauncher.data

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL

data class FeedItem(val title: String, val link: String, val desc: String, val img: String, val date: String)

/** قارئ RSS / Atom (جرائد، منظمة الصحة، يوتيوب) — مصادر رسمية عامة فقط. */
object Feeds {
    private const val UA = "Mozilla/5.0 (Linux; Android 11; TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120 Safari/537.36"

    fun fetch(url: String, max: Int = 30): List<FeedItem> {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000; c.readTimeout = 20000; c.instanceFollowRedirects = true
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml, */*")
        val xml = try {
            if (c.responseCode !in 200..299) throw java.io.IOException("HTTP ${c.responseCode}")
            c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally { c.disconnect() }
        return parse(xml, max)
    }

    private fun strip(h: String): String =
        android.text.Html.fromHtml(h.replace(Regex("<[^>]+>"), " "), android.text.Html.FROM_HTML_MODE_LEGACY).toString().replace('\uFFFC', ' ').replace(Regex("\\s+"), " ").trim()

    fun parse(xml: String, max: Int): List<FeedItem> {
        val p = XmlPullParserFactory.newInstance().newPullParser()
        p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        p.setInput(StringReader(xml))
        val out = ArrayList<FeedItem>()
        var inItem = false
        var t = ""; var l = ""; var d = ""; var im = ""; var dt = ""; var vid = ""
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT && out.size < max) {
            when (ev) {
                XmlPullParser.START_TAG -> {
                    val n = p.name
                    if (n == "item" || n == "entry") { inItem = true; t = ""; l = ""; d = ""; im = ""; dt = ""; vid = "" }
                    else if (inItem) when (n) {
                        "title" -> t = p.nextText().trim()
                        "link" -> { val h = p.getAttributeValue(null, "href"); if (h != null) { if (l.isEmpty()) l = h } else l = p.nextText().trim() }
                        "description", "summary", "content:encoded" -> { val raw = p.nextText(); if (n == "description" || d.isEmpty()) { if (im.isEmpty()) Regex("src=['\"]([^'\"]+)['\"]").find(raw)?.let { im = it.groupValues[1] }; d = strip(raw) } }
                        "pubDate", "published", "updated" -> if (dt.isEmpty()) dt = p.nextText().trim().take(16)
                        "enclosure", "media:content", "media:thumbnail" -> p.getAttributeValue(null, "url")?.let { if (im.isEmpty() && (n != "enclosure" || (p.getAttributeValue(null, "type") ?: "").startsWith("image"))) im = it }
                        "yt:videoId" -> vid = p.nextText().trim()
                    }
                }
                XmlPullParser.END_TAG -> if (p.name == "item" || p.name == "entry") {
                    inItem = false
                    if (vid.isNotEmpty()) { l = "https://youtu.be/$vid"; if (im.isEmpty()) im = "https://i.ytimg.com/vi/$vid/hqdefault.jpg" }
                    if (t.isNotEmpty() && l.isNotEmpty()) out.add(FeedItem(strip(t), l, d.take(400), im, dt))
                }
            }
            ev = p.next()
        }
        return out
    }
}
