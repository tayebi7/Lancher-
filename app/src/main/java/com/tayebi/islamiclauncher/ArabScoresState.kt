package com.tayebi.islamiclauncher

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.tayebi.islamiclauncher.data.*
import kotlinx.coroutines.launch

data class Country(val key: String, val query: String, val ar: String, val fr: String, val en: String, val flag: String)

enum class AView { Countries, Leagues, League, Teams, Team }

/** الدوريات العربية والشرق أوسطية عبر TheSportsDB: الدول بترتيب الأولوية المطلوب. */
class ArabScoresState(private val e: Engine) {
    companion object {
        val COUNTRIES = listOf(
            Country("dz", "Algeria", "الجزائر", "Algérie", "Algeria", "🇩🇿"),
            Country("eg", "Egypt", "مصر", "Égypte", "Egypt", "🇪🇬"),
            Country("sa", "Saudi Arabia", "السعودية", "Arabie saoudite", "Saudi Arabia", "🇸🇦"),
            Country("ma", "Morocco", "المغرب", "Maroc", "Morocco", "🇲🇦"),
            Country("tn", "Tunisia", "تونس", "Tunisie", "Tunisia", "🇹🇳"),
            Country("iq", "Iraq", "العراق", "Irak", "Iraq", "🇮🇶"),
            Country("ae", "United Arab Emirates", "الإمارات", "Émirats", "UAE", "🇦🇪"),
            Country("qa", "Qatar", "قطر", "Qatar", "Qatar", "🇶🇦"),
            Country("kw", "Kuwait", "الكويت", "Koweït", "Kuwait", "🇰🇼"),
            Country("bh", "Bahrain", "البحرين", "Bahreïn", "Bahrain", "🇧🇭"),
            Country("om", "Oman", "عُمان", "Oman", "Oman", "🇴🇲"),
            Country("jo", "Jordan", "الأردن", "Jordanie", "Jordan", "🇯🇴"),
            Country("lb", "Lebanon", "لبنان", "Liban", "Lebanon", "🇱🇧"),
            Country("sy", "Syria", "سوريا", "Syrie", "Syria", "🇸🇾"),
            Country("ps", "Palestine", "فلسطين", "Palestine", "Palestine", "🇵🇸"),
            Country("ye", "Yemen", "اليمن", "Yémen", "Yemen", "🇾🇪"),
            Country("ly", "Libya", "ليبيا", "Libye", "Libya", "🇱🇾"),
            Country("mr", "Mauritania", "موريتانيا", "Mauritanie", "Mauritania", "🇲🇷"),
            Country("ir", "Iran", "إيران", "Iran", "Iran", "🇮🇷"),
            Country("tr", "Turkey", "تركيا", "Turquie", "Turkey", "🇹🇷"),
            Country("il", "Israel", "إسرائيل", "Israël", "Israel", "🏳"),
            Country("reg", "", "بطولات عربية وإقليمية", "Compétitions régionales", "Regional competitions", "🌍")
        )
        private val REGIONAL = listOf("arab cup", "arab club", "arabian gulf", "gulf cup", "caf ", "afc ", "african", "asian", "arab champions", "afcon", "africa cup")
    }

    var view by mutableStateOf(AView.Countries)
    var country by mutableStateOf<Country?>(null)
    var leagues by mutableStateOf<List<SdbLeague>>(emptyList())
    var league by mutableStateOf<SdbLeague?>(null)
    var team by mutableStateOf<SdbTeam?>(null)
    var tab by mutableStateOf(0)                 // 0 قادمة 1 نتائج 2 ترتيب
    var upcoming by mutableStateOf<List<SdbEvent>>(emptyList())
    var results by mutableStateOf<List<SdbEvent>>(emptyList())
    var table by mutableStateOf<List<SdbRow>>(emptyList())
    var tableSeason by mutableStateOf("")
    var loading by mutableStateOf(false)
    var failed by mutableStateOf(false)
    var query by mutableStateOf("")
    var teams by mutableStateOf<List<SdbTeam>>(emptyList())
    var searchLeagues by mutableStateOf<List<SdbLeague>>(emptyList())
    var favs by mutableStateOf(readFavs())

    private fun readFavs(): List<SdbLeague> = e.s.sp.getString("arab_favs", "").orEmpty().split("\n").filter { it.contains("|") }.map {
        val p = it.split("|"); SdbLeague(p[0], p.getOrElse(1) { "" }, "", p.getOrElse(2) { "" }, p.getOrElse(3) { "" }, p.getOrElse(4) { "" }, false)
    }
    fun isFav(l: SdbLeague) = favs.any { it.id == l.id }
    fun toggleFav(l: SdbLeague) {
        favs = if (isFav(l)) favs.filterNot { it.id == l.id } else favs + l
        e.s.sp.edit().putString("arab_favs", favs.joinToString("\n") { "${it.id}|${it.name}|${it.country}|${it.badge}|${it.season}" }).apply()
    }

    fun openCountry(c: Country) {
        country = c; view = AView.Leagues; loading = true; failed = false; leagues = emptyList()
        e.scope.launch {
            try {
                leagues = if (c.key == "reg") {
                    SportsDb.allSoccer().filter { l -> REGIONAL.any { l.name.lowercase().contains(it) || l.alt.lowercase().contains(it) } }
                } else {
                    var r = SportsDb.leaguesOf(c.query)
                    if (r.isEmpty() && c.key == "ae") r = SportsDb.leaguesOf("UAE")
                    r
                }
            } catch (t: Exception) { failed = true }
            loading = false
        }
    }

    fun openLeague(l: SdbLeague) {
        league = l; team = null; view = AView.League; tab = 0
        upcoming = emptyList(); results = emptyList(); table = emptyList(); tableSeason = ""; failed = false; loading = true
        e.scope.launch {
            try {
                upcoming = SportsDb.events(l.id, false).sortedBy { it.startMs }
                results = SportsDb.events(l.id, true).sortedByDescending { it.startMs }
                // بعض الدوريات لا تتوفر لها حالياً قائمة ترتيب للموسم الجاري: نجرّب الموسم الحالي ثم السابق
                val cur = l.season.ifBlank { results.firstOrNull()?.let { "" } ?: "" }
                if (cur.isNotBlank()) {
                    var t = SportsDb.table(l.id, cur); var used = cur
                    if (t.isEmpty()) { used = SportsDb.previousSeason(cur); t = SportsDb.table(l.id, used) }
                    table = t; tableSeason = used
                }
            } catch (t: Exception) { failed = true }
            loading = false
        }
    }

    fun search() {
        val q = query.trim()
        if (q.length < 2) return
        view = AView.Teams; loading = true; failed = false; teams = emptyList(); searchLeagues = emptyList()
        e.scope.launch {
            try {
                teams = SportsDb.searchTeams(q).take(30)
                val ql = q.lowercase()
                searchLeagues = SportsDb.allSoccer().filter { it.name.lowercase().contains(ql) || it.alt.lowercase().contains(ql) }.take(30)
            } catch (t: Exception) { failed = true }
            loading = false
        }
    }

    fun openTeam(t: SdbTeam) {
        team = t; view = AView.Team; loading = true; failed = false; upcoming = emptyList(); results = emptyList(); tab = 0
        e.scope.launch {
            try {
                upcoming = SportsDb.teamEvents(t.id, false).sortedBy { it.startMs }
                results = SportsDb.teamEvents(t.id, true).sortedByDescending { it.startMs }
            } catch (x: Exception) { failed = true }
            loading = false
        }
    }

    /** true إذا استهلك الرجوع. */
    fun back(): Boolean = when (view) {
        AView.Countries -> false
        AView.Leagues -> { view = AView.Countries; true }
        AView.League -> { view = if (country != null) AView.Leagues else AView.Countries; true }
        AView.Teams -> { view = AView.Countries; true }
        AView.Team -> { view = AView.Teams; true }
    }
}
