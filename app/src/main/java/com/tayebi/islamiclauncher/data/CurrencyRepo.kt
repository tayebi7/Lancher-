package com.tayebi.islamiclauncher.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

data class Rate(val code: String, val dzdPerUnit: Double)
data class ParallelNews(val title: String, val excerpt: String, val date: String, val link: String)

/** آخر مقال عن أسعار السوق الموازية من أوراس (يستند إلى تطبيق «دينار بلس») — لا يوجد API رسمي مجاني لهذه الأسعار. */
fun loadParallel(): List<ParallelNews> {
    val u = "https://www.awras.com/wp-json/wp/v2/posts?search=" + java.net.URLEncoder.encode("السوق الموازية", "UTF-8") + "&per_page=5&_fields=date,link,title,excerpt"
    val a = org.json.JSONArray(Http.get(u, 20000))
    return List(a.length()) { i ->
        val o = a.getJSONObject(i)
        fun clean(x: String) = android.text.Html.fromHtml(x, android.text.Html.FROM_HTML_MODE_LEGACY).toString().trim()
        ParallelNews(clean(o.getJSONObject("title").optString("rendered")), clean(o.getJSONObject("excerpt").optString("rendered")), o.optString("date").take(10), o.optString("link"))
    }
}

data class Rates(val list: List<Rate>, val updatedUtc: String, val fetchedMs: Long)

/** Reference exchange rates against the Algerian dinar (ExchangeRate-API open endpoint, cached). */
class CurrencyRepo(ctx: Context) {
    private val f = File(ctx.filesDir, "rates_usd.json")

    suspend fun load(force: Boolean): Rates = withContext(Dispatchers.IO) {
        val fresh = f.exists() && System.currentTimeMillis() - f.lastModified() < 30L * 60 * 1000
        val text = if (!force && fresh) f.readText() else try {
            Http.get("https://open.er-api.com/v6/latest/USD", 20000).also { f.writeText(it) }
        } catch (e: Exception) {
            if (f.exists()) f.readText() else throw e
        }
        val o = JSONObject(text)
        if (o.optString("result") != "success") throw java.io.IOException("bad result")
        val r = o.getJSONObject("rates")
        val dzd = r.getDouble("DZD")
        val list = CODES.mapNotNull { c -> if (r.has(c)) Rate(c, dzd / r.getDouble(c)) else null }
        Rates(list, o.optString("time_last_update_utc"), f.lastModified())
    }

    companion object {
        val CODES = listOf("USD", "EUR", "GBP", "SAR", "AED", "CAD", "CHF", "TRY", "MAD", "TND", "EGP", "QAR", "KWD", "JPY", "CNY")
    }
}
