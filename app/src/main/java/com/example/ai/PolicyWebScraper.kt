package com.example.ai

import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

data class ScrapedPolicySource(
    val url: String,
    val title: String,
    val snippet: String,
    val fetchedLive: Boolean
)

/**
 * Real HTTPS web scraper targeting official Indian government and insurance policy portals.
 * Extracts clean readable text from HTML pages to ground Gemini responses in live portal rules.
 */
object PolicyWebScraper {

    private const val TAG = "PolicyWebScraper"
    private const val MAX_BYTES = 220_000

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(7, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    private val trustedSchemeUrls = listOf(
        Triple(listOf("crop", "pmfby", "fasal", "hail", "rain", "harvest", "फसल", "పంట", "பயிர்", "ಬೆಳೆ", "पीक"), "https://pmfby.gov.in/", "PMFBY Crop Insurance Portal"),
        Triple(listOf("pmjjby", "pmsby", "jeevan", "suraksha", "life", "accident", "death", "जीवन", "सुरक्षा", "मृत्यु", "మరణ"), "https://www.jansuraksha.gov.in/", "JanSuraksha (PMJJBY & PMSBY)"),
        Triple(listOf("ayushman", "pm-jay", "pmjay", "hospital", "health", "cashless", "आयुष्मान", "स्वास्थ्य", "ఆరోగ్య", "மருத்துவ"), "https://nha.gov.in/", "National Health Authority (Ayushman PM-JAY)"),
        Triple(listOf("livestock", "cattle", "buffalo", "cow", "goat", "पशु", "भैंस", "పశు", "கால்நடை", "ಜಾನುವಾರು", "जनावरे"), "https://dahd.gov.in/", "Dept. of Animal Husbandry (Livestock)"),
        Triple(listOf("reject", "grievance", "complaint", "ombudsman", "irdai", "bharosa", "शिकायत", "ఫిర్యాదు", "புகார்", "ದೂರು", "तक्रार"), "https://bimabharosa.irdai.gov.in/", "IRDAI Bima Bharosa Portal"),
        Triple(listOf("lic", "policy", "duplicate", "nominee", "claim"), "https://licindia.in/", "LIC Official Portal")
    )

    suspend fun scrapeRelevantPortals(query: String, maxPortals: Int = 2): List<ScrapedPolicySource> =
        withContext(Dispatchers.IO) {
            val lower = query.lowercase()
            val matched = trustedSchemeUrls.filter { (keywords, _, _) ->
                keywords.any { it in lower }
            }.ifEmpty {
                listOf(trustedSchemeUrls[1], trustedSchemeUrls[0])
            }.take(maxPortals)

            matched.map { (_, url, fallbackTitle) ->
                fetchAndParseUrl(url, fallbackTitle)
            }
        }

    fun fetchAndParseUrl(url: String, fallbackTitle: String): ScrapedPolicySource {
        return try {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) BimaSaathi/1.0")
                .header("Accept", "text/html,application/xhtml+xml")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return ScrapedPolicySource(url, fallbackTitle, "", false)
                }
                val rawHtml = resp.body?.string()?.take(MAX_BYTES).orEmpty()
                if (rawHtml.isBlank()) {
                    return ScrapedPolicySource(url, fallbackTitle, "", false)
                }
                val title = extractTitle(rawHtml).ifBlank { fallbackTitle }
                val cleanText = stripHtmlToReadableText(rawHtml).take(2600)
                ScrapedPolicySource(
                    url = url,
                    title = title,
                    snippet = cleanText,
                    fetchedLive = cleanText.isNotBlank()
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "Scrape fallback for $url: ${e.message}")
            ScrapedPolicySource(url, fallbackTitle, "", false)
        }
    }

    internal fun extractTitle(html: String): String {
        val match = Regex("(?is)<title[^>]*>(.*?)</title>").find(html)
        return match?.groupValues?.getOrNull(1)
            ?.let(::decodeEntities)
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            .orEmpty()
    }

    internal fun stripHtmlToReadableText(html: String): String {
        val noScripts = html
            .replace(Regex("(?is)<script[^>]*>.*?</script>"), " ")
            .replace(Regex("(?is)<style[^>]*>.*?</style>"), " ")
            .replace(Regex("(?is)<noscript[^>]*>.*?</noscript>"), " ")
            .replace(Regex("(?is)<!--.*?-->"), " ")
        val noTags = noScripts.replace(Regex("<[^>]+>"), " ")
        return decodeEntities(noTags)
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun decodeEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&nbsp;", " ")
}
