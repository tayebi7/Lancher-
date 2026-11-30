package com.tayebi.islamiclauncher.data

import android.util.Xml
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.zip.GZIPInputStream

/** اشتراك IPTV: رابط M3U أو Xtream Codes أو ملف محلي. لا توجد اشتراكات جاهزة ولا روابط مدمجة. */
data class IptvSub(
    val id: String, val name: String, val type: String /* m3u | xtream | file */,
    val url: String, val user: String = "", val pass: String = "", val epg: String = "",
    val updated: Long = 0L, val info: String = ""
) {
    fun toJson(): JSONObject = JSONObject().put("id", id).put("name", name).put("type", type).put("url", url)
        .put("user", user).put("pass", pass).put("epg", epg).put("updated", updated).put("info", info)

    companion object {
        fun from(o: JSONObject) = IptvSub(
            o.optString("id"), o.optString("name"), o.optString("type", "m3u"), o.optString("url"),
            o.optString("user"), o.optString("pass"), o.optString("epg"), o.optLong("updated"), o.optString("info")
        )
    }
}

/** عنصر محتوى: قناة مباشرة أو فيلم أو مسلسل (xid = معرّف Xtream). */
data class IptvItem(
    val name: String, val url: String, val logo: String = "", val group: String = "", val epgId: String = "",
    val kind: String = "live", val year: String = "", val rating: String = "", val plot: String = "",
    val genre: String = "", val xid: String = "", val ext: String = ""
) {
    val key: String get() = if (kind == "series" && xid.isNotBlank()) "s:$xid:$name" else url

    fun toJson(): JSONObject = JSONObject().put("n", name).put("u", url).put("l", logo).put("g", group).put("e", epgId)
        .put("k", kind).put("y", year).put("r", rating).put("p", plot).put("ge", genre).put("x", xid).put("t", ext)

    companion object {
        fun from(o: JSONObject) = IptvItem(
            o.optString("n"), o.optString("u"), o.optString("l"), o.optString("g"), o.optString("e"),
            o.optString("k", "live"), o.optString("y"), o.optString("r"), o.optString("p"),
            o.optString("ge"), o.optString("x"), o.optString("t")
        )
    }
}

data class IptvEp(val season: Int, val num: Int, val title: String, val url: String, val img: String, val plot: String)
data class Prog(val start: Long, val end: Long, val title: String, val desc: String)

class Epg(val progs: Map<String, List<Prog>>, val names: Map<String, String>) {
    fun forItem(it: IptvItem): List<Prog> {
        if (it.epgId.isNotBlank()) progs[it.epgId]?.let { p -> return p }
        names[Xmltv.norm(it.name)]?.let { id -> progs[id]?.let { p -> return p } }
        return emptyList()
    }
}

object Net {
    const val UA = "VLC/3.0.18 LibVLC/3.0.18"

    fun open(url: String, timeoutMs: Int = 60000): InputStream {
        var u = url
        repeat(6) {
            val c = URL(u).openConnection() as HttpURLConnection
            c.connectTimeout = 20000
            c.readTimeout = timeoutMs
            c.instanceFollowRedirects = false
            c.setRequestProperty("User-Agent", UA)
            c.setRequestProperty("Accept", "*/*")
            val code = c.responseCode
            if (code in 300..399) {
                val loc = c.getHeaderField("Location") ?: throw java.io.IOException("HTTP $code")
                u = URL(URL(u), loc).toString()
                c.disconnect()
                return@repeat
            }
            if (code !in 200..299) { c.disconnect(); throw java.io.IOException("HTTP $code") }
            return c.inputStream
        }
        throw java.io.IOException("redirects")
    }

    fun text(url: String, timeoutMs: Int = 60000): String =
        open(url, timeoutMs).use { it.readBytes().toString(Charsets.UTF_8) }
}

object M3u {
    private val attr = Regex("([\\w-]+)=\"([^\"]*)\"")
    private val videoExt = setOf("mp4", "mkv", "avi", "mov", "m4v", "wmv", "flv")

    fun header(text: String): String? {
        val first = text.lineSequence().firstOrNull { it.startsWith("#EXTM3U") } ?: return null
        return attr.findAll(first).firstOrNull { it.groupValues[1].equals("url-tvg", true) || it.groupValues[1].equals("x-tvg-url", true) }
            ?.groupValues?.get(2)?.split(',')?.firstOrNull()?.trim()
    }

    fun parse(text: String): List<IptvItem> {
        val out = ArrayList<IptvItem>()
        var name = ""; var logo = ""; var group = ""; var epg = ""
        var pending = false
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#EXTINF")) {
                pending = true
                val comma = line.lastIndexOf(',')
                name = if (comma >= 0) line.substring(comma + 1).trim() else ""
                val at = attr.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                logo = at["tvg-logo"].orEmpty()
                group = at["group-title"].orEmpty()
                epg = at["tvg-id"].orEmpty()
                if (name.isBlank()) name = at["tvg-name"].orEmpty()
            } else if (line.startsWith("#EXTGRP:")) {
                if (group.isBlank()) group = line.substringAfter(':').trim()
            } else if (line.startsWith("#")) {
                // EXTVLCOPT وغيرها: نتجاهلها
            } else if (pending && (line.contains("://"))) {
                out += classify(IptvItem(name.ifBlank { line.substringAfterLast('/') }, line, logo, group.ifBlank { "—" }, epg))
                pending = false; name = ""; logo = ""; group = ""; epg = ""
            }
        }
        return out
    }

    private fun classify(i: IptvItem): IptvItem {
        val path = i.url.substringBefore('?').lowercase()
        val ext = path.substringAfterLast('.', "")
        val g = i.group.lowercase()
        val seriesGroup = g.contains("series") || g.contains("مسلسل") || g.contains("séries") || g.contains("serie")
        val kind = when {
            "/series/" in path -> "series"
            "/movie/" in path -> "movie"
            ext in videoExt -> if (seriesGroup) "series" else "movie"
            else -> "live"
        }
        return i.copy(kind = kind, ext = ext)
    }
}

class XtreamApi(server: String, private val user: String, private val pass: String) {
    val base: String = server.trim().trimEnd('/').removeSuffix("/player_api.php").removeSuffix("/get.php").trimEnd('/')
        .let { if (it.startsWith("http", true)) it else "http://$it" }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private fun api(action: String?, extra: String = ""): String =
        Net.text("$base/player_api.php?username=${enc(user)}&password=${enc(pass)}" + (if (action != null) "&action=$action" else "") + extra, 90000)

    /** يتحقق من الحساب ويعيد وصفاً للحالة وتاريخ الانتهاء. */
    fun auth(): String {
        val o = JSONObject(api(null))
        val ui = o.optJSONObject("user_info") ?: throw java.io.IOException("auth")
        if (ui.optString("auth") != "1") throw java.io.IOException("auth")
        val st = ui.optString("status")
        val exp = ui.optString("exp_date").toLongOrNull()
        val expS = if (exp != null) java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(exp * 1000)) else "∞"
        return "$st · $expS"
    }

    private fun cats(action: String): Map<String, String> {
        val a = JSONArray(api(action))
        val m = HashMap<String, String>()
        for (i in 0 until a.length()) a.getJSONObject(i).let { m[it.optString("category_id")] = it.optString("category_name") }
        return m
    }

    fun live(fmt: String): List<IptvItem> {
        val c = runCatching { cats("get_live_categories") }.getOrDefault(emptyMap())
        val a = JSONArray(api("get_live_streams"))
        val out = ArrayList<IptvItem>(a.length())
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val id = o.optString("stream_id")
            if (id.isBlank()) continue
            out += IptvItem(
                o.optString("name"), "$base/live/${enc(user)}/${enc(pass)}/$id.$fmt", o.optString("stream_icon"),
                c[o.optString("category_id")] ?: "—", o.optString("epg_channel_id"), "live", xid = id, ext = fmt
            )
        }
        return out
    }

    fun vod(): List<IptvItem> {
        val c = runCatching { cats("get_vod_categories") }.getOrDefault(emptyMap())
        val a = JSONArray(api("get_vod_streams"))
        val out = ArrayList<IptvItem>(a.length())
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val id = o.optString("stream_id")
            if (id.isBlank()) continue
            val ext = o.optString("container_extension").ifBlank { "mp4" }
            out += IptvItem(
                o.optString("name"), "$base/movie/${enc(user)}/${enc(pass)}/$id.$ext", o.optString("stream_icon"),
                c[o.optString("category_id")] ?: "—", "", "movie",
                year = o.optString("year").ifBlank { o.optString("added").take(0) }, rating = o.optString("rating").take(4), xid = id, ext = ext
            )
        }
        return out
    }

    fun vodInfo(it: IptvItem): IptvItem = try {
        val o = JSONObject(api("get_vod_info", "&vod_id=${it.xid}")).optJSONObject("info")
        if (o == null) it else it.copy(
            plot = o.optString("plot").ifBlank { o.optString("description") },
            genre = o.optString("genre"),
            year = it.year.ifBlank { o.optString("releasedate").take(4) },
            rating = it.rating.ifBlank { o.optString("rating").take(4) },
            logo = it.logo.ifBlank { o.optString("movie_image") }
        )
    } catch (t: Exception) { it }

    fun series(): List<IptvItem> {
        val c = runCatching { cats("get_series_categories") }.getOrDefault(emptyMap())
        val a = JSONArray(api("get_series"))
        val out = ArrayList<IptvItem>(a.length())
        for (i in 0 until a.length()) {
            val o = a.getJSONObject(i)
            val id = o.optString("series_id")
            if (id.isBlank()) continue
            out += IptvItem(
                o.optString("name"), "xtream-series://$id", o.optString("cover"), c[o.optString("category_id")] ?: "—", "", "series",
                year = o.optString("year").ifBlank { o.optString("releaseDate").take(4) }, rating = o.optString("rating").take(4),
                plot = o.optString("plot"), genre = o.optString("genre"), xid = id
            )
        }
        return out
    }

    fun seriesInfo(it: IptvItem): Pair<IptvItem, List<IptvEp>> {
        val root = JSONObject(api("get_series_info", "&series_id=${it.xid}"))
        val inf = root.optJSONObject("info")
        val item = if (inf == null) it else it.copy(
            plot = inf.optString("plot").ifBlank { it.plot }, genre = inf.optString("genre").ifBlank { it.genre },
            year = it.year.ifBlank { inf.optString("releaseDate").take(4) }, rating = it.rating.ifBlank { inf.optString("rating").take(4) },
            logo = it.logo.ifBlank { inf.optString("cover") }
        )
        val eps = ArrayList<IptvEp>()
        fun addArr(a: JSONArray, seasonHint: Int) {
            for (i in 0 until a.length()) {
                val e = a.getJSONObject(i)
                val id = e.optString("id")
                if (id.isBlank()) continue
                val ext = e.optString("container_extension").ifBlank { "mp4" }
                val ei = e.optJSONObject("info")
                eps += IptvEp(
                    e.optInt("season", seasonHint), e.optInt("episode_num", i + 1), e.optString("title"),
                    "$base/series/${enc(user)}/${enc(pass)}/$id.$ext", ei?.optString("movie_image").orEmpty(), ei?.optString("plot").orEmpty()
                )
            }
        }
        val ep = root.opt("episodes")
        if (ep is JSONObject) {
            val keys = ep.keys()
            while (keys.hasNext()) { val k = keys.next(); ep.optJSONArray(k)?.let { addArr(it, k.toIntOrNull() ?: 1) } }
        } else if (ep is JSONArray) {
            for (i in 0 until ep.length()) ep.optJSONArray(i)?.let { addArr(it, i + 1) }
        }
        return item to eps.sortedWith(compareBy({ x -> x.season }, { x -> x.num }))
    }

    fun epgUrl() = "$base/xmltv.php?username=${enc(user)}&password=${enc(pass)}"
}

object Xmltv {
    fun norm(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")

    private fun ts(s: String?): Long {
        if (s == null || s.length < 14) return 0L
        return try {
            val t = s.trim()
            var off = 0
            if (t.length >= 20) {
                val sign = if (t[15] == '-') -1 else 1
                off = sign * (t.substring(16, 18).toInt() * 3600 + t.substring(18, 20).toInt() * 60)
            }
            LocalDateTime.of(t.substring(0, 4).toInt(), t.substring(4, 6).toInt(), t.substring(6, 8).toInt(),
                t.substring(8, 10).toInt(), t.substring(10, 12).toInt(), t.substring(12, 14).toInt())
                .toEpochSecond(ZoneOffset.ofTotalSeconds(off)) * 1000
        } catch (e: Exception) { 0L }
    }

    fun parse(raw: InputStream, now: Long): Epg {
        val bis = BufferedInputStream(raw)
        bis.mark(2)
        val b1 = bis.read(); val b2 = bis.read()
        bis.reset()
        val input: InputStream = if (b1 == 0x1f && b2 == 0x8b) GZIPInputStream(bis) else bis
        val p = Xml.newPullParser()
        p.setInput(input, null)
        val progs = HashMap<String, MutableList<Prog>>()
        val names = HashMap<String, String>()
        var chan: String? = null
        var ev = p.eventType
        while (ev != XmlPullParser.END_DOCUMENT) {
            if (ev == XmlPullParser.START_TAG) {
                when (p.name) {
                    "channel" -> chan = p.getAttributeValue(null, "id")
                    "display-name" -> { val c = chan; val n = p.nextText(); if (c != null && n.isNotBlank()) names.putIfAbsent(norm(n), c) }
                    "programme" -> {
                        val ch = p.getAttributeValue(null, "channel").orEmpty()
                        val st = ts(p.getAttributeValue(null, "start")); val en = ts(p.getAttributeValue(null, "stop"))
                        var title = ""; var desc = ""
                        while (true) {
                            val t = p.next()
                            if (t == XmlPullParser.END_DOCUMENT || (t == XmlPullParser.END_TAG && p.name == "programme")) break
                            if (t == XmlPullParser.START_TAG) when (p.name) {
                                "title" -> { val x = p.nextText(); if (title.isEmpty()) title = x }
                                "desc" -> { val x = p.nextText(); if (desc.isEmpty()) desc = x }
                            }
                        }
                        if (ch.isNotEmpty() && en > now - 3_600_000L && st < now + 48 * 3_600_000L && title.isNotBlank())
                            progs.getOrPut(ch) { ArrayList() }.add(Prog(st, en, title.trim(), desc.trim()))
                    }
                }
            } else if (ev == XmlPullParser.END_TAG && p.name == "channel") chan = null
            ev = p.next()
        }
        progs.values.forEach { l -> l.sortBy { it.start } }
        return Epg(progs, names)
    }
}
