package com.tayebi.islamiclauncher.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** تخزين آخر نتائج محلياً: تُعرض عند انقطاع الإنترنت ويحدّثها العامل الدوري (WorkManager). */
object ScoresCache {
    private fun file(c: Context) = File(c.filesDir, "scores_cache.json")

    fun save(c: Context, list: List<Match>) {
        try {
            val a = JSONArray()
            list.forEach { m ->
                a.put(JSONObject().put("id", m.id).put("ls", m.leagueSlug).put("l", m.league).put("hi", m.homeId).put("h", m.home).put("hl", m.homeLogo)
                    .put("hs", m.homeScore ?: JSONObject.NULL).put("ai", m.awayId).put("a", m.away).put("al", m.awayLogo).put("as", m.awayScore ?: JSONObject.NULL)
                    .put("st", m.state).put("s", m.status).put("t", m.startMs)
                    .put("ev", JSONArray().also { ea -> m.events.forEach { ea.put(JSONObject().put("m", it.minute).put("k", it.kind).put("t", it.teamId).put("p", it.player)) } }))
            }
            file(c).writeText(JSONObject().put("saved", System.currentTimeMillis()).put("matches", a).toString())
        } catch (t: Throwable) { }
    }

    /** يعيد (المباريات, وقت الحفظ) أو null. */
    fun load(c: Context): Pair<List<Match>, Long>? = try {
        val o = JSONObject(file(c).readText())
        val a = o.getJSONArray("matches")
        val l = (0 until a.length()).map { i ->
            val j = a.getJSONObject(i)
            val ea = j.optJSONArray("ev") ?: JSONArray()
            Match(j.optString("id"), j.optString("ls"), j.optString("l"), j.optString("hi"), j.optString("h"), j.optString("hl"),
                if (j.isNull("hs")) null else j.optInt("hs"), j.optString("ai"), j.optString("a"), j.optString("al"),
                if (j.isNull("as")) null else j.optInt("as"), j.optString("st"), j.optString("s"), j.optLong("t"),
                (0 until ea.length()).map { k -> ea.getJSONObject(k).let { MatchEv(it.optString("m"), it.optString("k"), it.optString("t"), it.optString("p")) } })
        }
        l to o.optLong("saved")
    } catch (t: Throwable) { null }
}
