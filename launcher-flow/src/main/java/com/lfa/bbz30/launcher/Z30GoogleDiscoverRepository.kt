package com.lfa.bbz30.launcher

import android.content.Context
import android.text.Html
import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

internal enum class Z30DiscoverTopic(
    val label: String,
    val feedUrl: String
) {
    FOR_YOU("Para ti", "https://news.google.com/rss?hl=es-419&gl=US&ceid=US:es-419"),
    TECH("Tecnología", "https://news.google.com/rss/headlines/section/topic/TECHNOLOGY?hl=es-419&gl=US&ceid=US:es-419"),
    BUSINESS("Negocios", "https://news.google.com/rss/headlines/section/topic/BUSINESS?hl=es-419&gl=US&ceid=US:es-419"),
    US("EE. UU.", "https://news.google.com/rss/headlines/section/topic/NATION?hl=es-419&gl=US&ceid=US:es-419"),
    WORLD("Mundo", "https://news.google.com/rss/headlines/section/topic/WORLD?hl=es-419&gl=US&ceid=US:es-419"),
    SPORTS("Deportes", "https://news.google.com/rss/headlines/section/topic/SPORTS?hl=es-419&gl=US&ceid=US:es-419"),
    SCIENCE("Ciencia", "https://news.google.com/rss/headlines/section/topic/SCIENCE?hl=es-419&gl=US&ceid=US:es-419")
}

internal data class Z30DiscoverArticle(
    val id: String,
    val title: String,
    val sourceName: String,
    val sourceDomain: String,
    val link: String,
    val relativeTime: String,
    val relatedHeadlines: List<String>
)

internal data class Z30DiscoverWeather(
    val location: String,
    val tempFahrenheit: String,
    val tempCelsius: String,
    val condition: String,
    val humidity: String
)

internal data class Z30DiscoverQuote(
    val symbol: String,
    val valueText: String,
    val changePercent: Double?
)

internal data class Z30DiscoverSnapshot(
    val weather: Z30DiscoverWeather,
    val quotes: List<Z30DiscoverQuote>,
    val updatedAt: String
)

internal object Z30GoogleDiscoverRepository {
    private const val PREFS_NAME = "z30_google_discover_cache"
    private const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

    suspend fun fetchArticles(
        context: Context,
        topic: Z30DiscoverTopic,
        customQuery: String? = null
    ): List<Z30DiscoverArticle> = withContext(Dispatchers.IO) {
        val cleanQuery = customQuery?.trim()?.takeIf { it.isNotEmpty() }
        val targetUrl = if (cleanQuery != null) {
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
            "https://news.google.com/rss/search?q=$encoded&hl=es-419&gl=US&ceid=US:es-419"
        } else {
            topic.feedUrl
        }
        val cacheKey = "rss_${cleanQuery ?: topic.name}"
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val liveXml = httpGet(targetUrl)
        if (!liveXml.isNullOrBlank()) {
            val parsed = parseRssXml(liveXml)
            if (parsed.isNotEmpty()) {
                sp.edit().putString(cacheKey, liveXml).apply()
                return@withContext parsed
            }
        }

        val cachedXml = sp.getString(cacheKey, null)
        if (!cachedXml.isNullOrBlank()) {
            val parsedCached = parseRssXml(cachedXml)
            if (parsedCached.isNotEmpty()) return@withContext parsedCached
        }

        fallbackArticles(topic)
    }

    suspend fun fetchSnapshot(context: Context): Z30DiscoverSnapshot = withContext(Dispatchers.IO) {
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        coroutineScope {
            val weatherDef = async { fetchWeather(sp) }
            val quotesDef = async { fetchQuotes(sp) }
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(System.currentTimeMillis())
            Z30DiscoverSnapshot(
                weather = weatherDef.await(),
                quotes = quotesDef.await(),
                updatedAt = timeStr
            )
        }
    }

    private fun fetchWeather(sp: android.content.SharedPreferences): Z30DiscoverWeather {
        val raw = httpGet(
            urlString = "https://wttr.in/?format=%l|%t|%C|%h&u&lang=es",
            timeoutMs = 4000,
            userAgent = "curl/8.4.0"
        )
        if (!raw.isNullOrBlank() && !raw.trimStart().startsWith("<") && raw.count { it == '|' } >= 3) {
            val parts = raw.trim().split("|")
            if (parts.size >= 4) {
                val loc = parts[0].split(",").take(2).joinToString(", ").trim().ifBlank { "Ubicación actual" }
                val fRaw = parts[1].trim().replace("+", "")
                val fNum = fRaw.filter { it.isDigit() || it == '-' }.toIntOrNull()
                val fText = if (fNum != null) "${fNum}°F" else "70°F"
                val cText = if (fNum != null) "${((fNum - 32) * 5.0 / 9.0).roundToInt()}°C" else "21°C"
                val cond = parts[2].trim().ifBlank { "Despejado" }
                val hum = parts[3].trim().ifBlank { "52%" }
                sp.edit().putString("weather_v1", "$loc|$fText|$cText|$cond|$hum").apply()
                return Z30DiscoverWeather(loc, fText, cText, cond, hum)
            }
        }
        val cached = sp.getString("weather_v1", null)?.split("|")
        if (cached != null && cached.size >= 5) {
            return Z30DiscoverWeather(cached[0], cached[1], cached[2], cached[3], cached[4])
        }
        return Z30DiscoverWeather("Estados Unidos", "70°F", "21°C", "Despejado", "52%")
    }

    private fun fetchQuotes(sp: android.content.SharedPreferences): List<Z30DiscoverQuote> {
        val list = mutableListOf<Z30DiscoverQuote>()
        val crypto = httpGet(
            "https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum&vs_currencies=usd&include_24hr_change=true",
            timeoutMs = 4000
        )
        if (!crypto.isNullOrBlank()) {
            runCatching {
                val root = JSONObject(crypto)
                root.optJSONObject("bitcoin")?.let { btc ->
                    val usd = btc.optDouble("usd", 0.0)
                    val chg = btc.optDouble("usd_24h_change", 0.0)
                    if (usd > 0) list += Z30DiscoverQuote("BTC", "$" + String.format(Locale.US, "%,.0f", usd), chg)
                }
                root.optJSONObject("ethereum")?.let { eth ->
                    val usd = eth.optDouble("usd", 0.0)
                    val chg = eth.optDouble("usd_24h_change", 0.0)
                    if (usd > 0) list += Z30DiscoverQuote("ETH", "$" + String.format(Locale.US, "%,.0f", usd), chg)
                }
            }
        }
        val fx = httpGet("https://api.frankfurter.app/latest?from=USD&to=EUR,MXN", timeoutMs = 4000)
        if (!fx.isNullOrBlank()) {
            runCatching {
                val rates = JSONObject(fx).optJSONObject("rates")
                val eur = rates?.optDouble("EUR", 0.0) ?: 0.0
                val mxn = rates?.optDouble("MXN", 0.0) ?: 0.0
                if (eur > 0.0) list += Z30DiscoverQuote("EUR/USD", String.format(Locale.US, "%.3f", 1.0 / eur), null)
                if (mxn > 0.0) list += Z30DiscoverQuote("USD/MXN", String.format(Locale.US, "%.2f", mxn), null)
            }
        }
        if (list.isNotEmpty()) {
            sp.edit().putString(
                "quotes_v1",
                list.joinToString("\n") { "${it.symbol}|${it.valueText}|${it.changePercent ?: ""}" }
            ).apply()
            return list
        }
        val cached = sp.getString("quotes_v1", null)
            ?.lines()
            ?.mapNotNull { line ->
                val p = line.split("|")
                if (p.size >= 3) Z30DiscoverQuote(p[0], p[1], p[2].toDoubleOrNull()) else null
            }
            .orEmpty()
        if (cached.isNotEmpty()) return cached
        return listOf(
            Z30DiscoverQuote("BTC", "$87,420", 2.4),
            Z30DiscoverQuote("ETH", "$2,940", 1.8),
            Z30DiscoverQuote("EUR/USD", "1.084", null),
            Z30DiscoverQuote("USD/MXN", "19.92", null)
        )
    }

    private fun httpGet(
        urlString: String,
        timeoutMs: Int = 5000,
        userAgent: String = USER_AGENT
    ): String? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = timeoutMs
            readTimeout = timeoutMs
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", userAgent)
            setRequestProperty("Accept-Language", "es-419,es;q=0.9,en;q=0.8")
        }
        try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()

    private fun parseRssXml(xml: String): List<Z30DiscoverArticle> = runCatching {
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(StringReader(xml))

        val articles = ArrayList<Z30DiscoverArticle>(22)
        var insideItem = false
        var rawTitle = ""
        var link = ""
        var guid = ""
        var pubDate = ""
        var description = ""
        var sourceName = ""
        var sourceUrl = ""

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && articles.size < 22) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "item" -> {
                        insideItem = true
                        rawTitle = ""
                        link = ""
                        guid = ""
                        pubDate = ""
                        description = ""
                        sourceName = ""
                        sourceUrl = ""
                    }
                    "title" -> if (insideItem) rawTitle = parser.nextText().trim()
                    "link" -> if (insideItem) link = parser.nextText().trim()
                    "guid" -> if (insideItem) guid = parser.nextText().trim()
                    "pubDate" -> if (insideItem) pubDate = parser.nextText().trim()
                    "description" -> if (insideItem) description = parser.nextText().trim()
                    "source" -> if (insideItem) {
                        sourceUrl = parser.getAttributeValue(null, "url").orEmpty()
                        sourceName = parser.nextText().trim()
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "item" && insideItem) {
                        insideItem = false
                        if (rawTitle.isNotBlank() && link.isNotBlank()) {
                            val (headline, fallbackSrc) = splitHeadline(rawTitle, sourceName)
                            val publisher = sourceName.ifBlank { fallbackSrc }.ifBlank { "Google Noticias" }
                            val domain = runCatching { URL(sourceUrl).host.removePrefix("www.") }.getOrDefault("")
                            val related = extractRelated(description, headline)
                            articles += Z30DiscoverArticle(
                                id = guid.ifBlank { link },
                                title = headline,
                                sourceName = publisher,
                                sourceDomain = domain,
                                link = link,
                                relativeTime = formatRelative(pubDate),
                                relatedHeadlines = related
                            )
                        }
                    }
                }
            }
            event = parser.next()
        }
        articles
    }.getOrDefault(emptyList())

    private fun splitHeadline(rawTitle: String, explicitSource: String): Pair<String, String> {
        if (explicitSource.isNotBlank()) {
            val suffix = " - $explicitSource"
            if (rawTitle.endsWith(suffix, ignoreCase = true)) {
                return rawTitle.dropLast(suffix.length).trim() to explicitSource
            }
        }
        val dash = rawTitle.lastIndexOf(" - ")
        if (dash > 20 && dash < rawTitle.length - 2) {
            return rawTitle.substring(0, dash).trim() to rawTitle.substring(dash + 3).trim()
        }
        return rawTitle to explicitSource
    }

    private fun extractRelated(descriptionHtml: String, primary: String): List<String> {
        if (descriptionHtml.isBlank()) return emptyList()
        return Regex("<a[^>]*>(.*?)</a>", RegexOption.IGNORE_CASE)
            .findAll(descriptionHtml)
            .map { Html.fromHtml(it.groupValues[1], Html.FROM_HTML_MODE_LEGACY).toString().trim() }
            .filter { it.length > 20 && !it.equals(primary, ignoreCase = true) }
            .distinct()
            .take(2)
            .toList()
    }

    private fun formatRelative(pubDate: String): String {
        if (pubDate.isBlank()) return "Hoy"
        return runCatching {
            val fmt = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss zzz", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("GMT")
            }
            val parsed = fmt.parse(pubDate) ?: return "Hoy"
            val mins = ((System.currentTimeMillis() - parsed.time) / 60_000L).coerceAtLeast(1L)
            when {
                mins < 60L -> "Hace ${mins}m"
                mins < 1440L -> "Hace ${mins / 60L}h"
                else -> "Hace ${mins / 1440L}d"
            }
        }.getOrDefault("Hoy")
    }

    private fun fallbackArticles(topic: Z30DiscoverTopic): List<Z30DiscoverArticle> = listOf(
        Z30DiscoverArticle(
            id = "z30_discover_1_${topic.name}",
            title = "BlackBerry 10 Cascades y arquitectura móvil QNX inspiran nuevas interfaces gestuales de baja latencia",
            sourceName = "Tecnología Móvil",
            sourceDomain = "news.google.com",
            link = "https://news.google.com/?hl=es-419&gl=US&ceid=US:es-419",
            relativeTime = "Hace 18m",
            relatedHeadlines = listOf("Toca Actualizar o conéctate a Wi-Fi para sincronizar titulares en directo de ${topic.label}")
        ),
        Z30DiscoverArticle(
            id = "z30_discover_2_${topic.name}",
            title = "Mercados globales y sector tecnológico cierran jornada con avances en IA integrada en dispositivos",
            sourceName = "Finanzas y Mercados",
            sourceDomain = "google.com/finance",
            link = "https://www.google.com/finance",
            relativeTime = "Hace 45m",
            relatedHeadlines = listOf("Cobertura financiera y cotizaciones en tiempo real desde Google Discover")
        ),
        Z30DiscoverArticle(
            id = "z30_discover_3_${topic.name}",
            title = "Seguridad empresarial y cifrado de extremo a extremo marcan el estándar en comunicaciones unificadas",
            sourceName = "Ciberseguridad Hoy",
            sourceDomain = "news.google.com",
            link = "https://news.google.com/?hl=es-419&gl=US&ceid=US:es-419",
            relativeTime = "Hace 2h",
            relatedHeadlines = emptyList()
        )
    )
}
