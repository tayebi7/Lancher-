package com.tayebi.islamiclauncher.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.time.LocalDateTime
import java.time.ZoneOffset

data class SdbLeague(val id: String, val name: String, val alt: String, val country: String, val badge: String, val season: String, val isCup: Boolean)
data class SdbEvent(
    val id: String, val home: String, val away: String, val homeBadge: String, val awayBadge: String,
    val homeScore: Int?, val awayScore: Int?, val startMs: Long, val round: String, val status: String, val league: String
) {
    val finished: Boolean get() = homeScore != null && awayScore != null
}
data class SdbRow(val rank: Int, val team: String, val badge: String, val played: Int, val win: Int, val draw: Int, val loss: Int, val gf: Int, val ga: Int, val gd: Int, val pts: Int, val form: String)
data class SdbTeam(val id: String, val name: String, val badge: String, val league: String, val country: String)

/**
 * TheSportsDB (free public key "123"): الدوريات الوطنية العربية والآسيوية التي لا يغطيها ESPN.
 * لا نفترض وجود أي دوري: كل قائمة تُجلب من الخادم وتُعرض كما هي. المباريات المباشرة اللحظية غير متاحة في الخطة المجانية.
 */
object SportsDb {
    private const val B = "https://www.thesportsdb.com/api/v1/json/123"
    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")
    private val cache = HashMap<String, Pair<Long, String>>()

    private suspend fun get(path: String, ttlMs: Long): JSONObject = withContext(Dispatchers.IO) {
        val hit = cache[path]
        if (hit != null && System.currentTimeMillis() - hit.first < ttlMs) return@withContext JSONObject(hit.second)
        val t = Net.text("$B/$path", 20000)
        cache[path] = System.currentTimeMillis() to t
        JSONObject(t)
    }

    private fun arr(o: JSONObject, k: String): JSONArray = o.optJSONArray(k) ?: JSONArray()

    private fun toLeague(o: JSONObject) = SdbLeague(
        o.optString("idLeague"), o.optString("strLeague"), o.optString("strLeagueAlternate"), o.optString("strCountry"),
        o.optString("strBadge").ifBlank { o.optString("strLogo") }, o.optString("strCurrentSeason"), o.optString("idCup") == "1"
    )

    suspend fun leaguesOf(country: String): List<SdbLeague> {
        val a = arr(get("search_all_leagues.php?c=${enc(country)}&s=Soccer", 12 * 3_600_000L), "countries")
        return (0 until a.length()).map { toLeague(a.getJSONObject(it)) }.filter { it.id.isNotBlank() }
    }

    /** كل دوريات كرة القدم (للبحث بالاسم وللبطولات الإقليمية). */
    suspend fun allSoccer(): List<SdbLeague> {
        val a = arr(get("all_leagues.php", 24 * 3_600_000L), "leagues")
        return (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("strSport") == "Soccer" }
            .map { SdbLeague(it.optString("idLeague"), it.optString("strLeague"), it.optString("strLeagueAlternate"), "", "", "", false) }
    }

    private fun ms(ts: String): Long = try { LocalDateTime.parse(ts.take(19)).toInstant(ZoneOffset.UTC).toEpochMilli() } catch (e: Exception) { 0L }

    private fun toEvent(o: JSONObject): SdbEvent {
        val st = o.optString("strTimestamp").ifBlank { o.optString("dateEvent") + "T" + o.optString("strTime", "00:00:00").ifBlank { "00:00:00" } }
        return SdbEvent(
            o.optString("idEvent"), o.optString("strHomeTeam"), o.optString("strAwayTeam"),
            o.optString("strHomeTeamBadge"), o.optString("strAwayTeamBadge"),
            o.optString("intHomeScore").toIntOrNull().takeIf { o.optString("intHomeScore") != "null" },
            o.optString("intAwayScore").toIntOrNull().takeIf { o.optString("intAwayScore") != "null" },
            ms(st), o.optString("intRound"), o.optString("strStatus"), o.optString("strLeague")
        )
    }

    suspend fun events(leagueId: String, past: Boolean): List<SdbEvent> {
        val a = arr(get((if (past) "eventspastleague.php" else "eventsnextleague.php") + "?id=$leagueId", 10 * 60_000L), "events")
        return (0 until a.length()).map { toEvent(a.getJSONObject(it)) }
    }

    suspend fun teamEvents(teamId: String, past: Boolean): List<SdbEvent> {
        val o = get((if (past) "eventslast.php" else "eventsnext.php") + "?id=$teamId", 10 * 60_000L)
        val a = arr(o, if (past) "results" else "events")
        return (0 until a.length()).map { toEvent(a.getJSONObject(it)) }
    }

    suspend fun table(leagueId: String, season: String): List<SdbRow> {
        val a = arr(get("lookuptable.php?l=$leagueId&s=${enc(season)}", 30 * 60_000L), "table")
        return (0 until a.length()).map { a.getJSONObject(it) }.map {
            SdbRow(it.optString("intRank").toIntOrNull() ?: 0, it.optString("strTeam"), it.optString("strBadge"),
                it.optString("intPlayed").toIntOrNull() ?: 0, it.optString("intWin").toIntOrNull() ?: 0, it.optString("intDraw").toIntOrNull() ?: 0,
                it.optString("intLoss").toIntOrNull() ?: 0, it.optString("intGoalsFor").toIntOrNull() ?: 0, it.optString("intGoalsAgainst").toIntOrNull() ?: 0,
                it.optString("intGoalDifference").toIntOrNull() ?: 0, it.optString("intPoints").toIntOrNull() ?: 0, it.optString("strForm"))
        }.sortedBy { it.rank }
    }

    suspend fun searchTeams(q: String): List<SdbTeam> {
        val a = arr(get("searchteams.php?t=${enc(q)}", 30 * 60_000L), "teams")
        return (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("strSport") == "Soccer" }.map {
            SdbTeam(it.optString("idTeam"), it.optString("strTeam"), it.optString("strBadge"), it.optString("strLeague"), it.optString("strCountry"))
        }
    }

    /** الموسم السابق بنفس الصيغة ("2025-2026" → "2024-2025"، "2026" → "2025"). */
    fun previousSeason(s: String): String {
        val m = Regex("^(\\d{4})-(\\d{4})$").find(s)
        if (m != null) return "${m.groupValues[1].toInt() - 1}-${m.groupValues[2].toInt() - 1}"
        return s.toIntOrNull()?.let { (it - 1).toString() } ?: s
    }
}
