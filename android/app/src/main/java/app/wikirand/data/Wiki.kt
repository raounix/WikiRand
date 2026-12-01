package app.wikirand.data

import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.URLEncoder

class WikiException(val code: String, message: String) : Exception("$code: $message")

/**
 * Kotlin port of the desktop app's src/wiki.js: random articles from the Wikipedia REST API,
 * optionally limited to topics. All calls block; run them on Dispatchers.IO.
 */
object Wiki {
    // Wikimedia asks API clients to identify themselves.
    const val USER_AGENT = "WikiRand/2.0 (Android app; https://github.com/captainpick/WikiRand)"
    private const val MAX_TRIES = 8
    private const val MIN_EXTRACT = 220       // skip one-line stubs (e.g. bot-generated village pages)
    private const val MIN_EXTRACT_TOPIC = 120 // topic results are already relevant; be less picky
    private const val TOPIC_DEPTH = 300       // only pick from the N most relevant search results
    private const val PAGE = 30
    private const val LOOSE_TOP = 15          // fallback: trust the first N results when categories don't match
    private const val MIN_MATCHES = 5         // on-topic hits needed on the first page to use category matching

    val LANG_RE = Regex("^[a-z][a-z0-9-]{1,15}$")

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8").replace("+", "%20")
    private fun query(params: Map<String, String>) = params.entries.joinToString("&") { "${enc(it.key)}=${enc(it.value)}" }

    private fun get(url: String): JSONObject {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Api-User-Agent", USER_AGENT)
            val code = conn.responseCode
            if (code !in 200..299) throw WikiException("HTTP", "HTTP $code")
            return JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
        } finally {
            conn.disconnect()
        }
    }

    fun isNetworkError(e: Throwable) = e is IOException || e is SocketTimeoutException

    // Small originals can be used directly; otherwise ask for a 640px thumbnail (sharp on HiDPI).
    fun pickImage(d: JSONObject): String? {
        val orig = d.optJSONObject("originalimage")
        val thumb = d.optJSONObject("thumbnail")
        if (orig == null && thumb == null) return null
        if (orig != null && orig.optInt("width", Int.MAX_VALUE) <= 800) return orig.getString("source")
        val px = Regex("/\\d+px-")
        if (thumb != null && px.containsMatchIn(thumb.getString("source"))) {
            return thumb.getString("source").replaceFirst(px, "/640px-")
        }
        return (thumb ?: orig)!!.getString("source")
    }

    fun normalize(d: JSONObject, lang: String, topic: String? = null): Article {
        val rawTitle = d.optString("title")
        val title = d.optJSONObject("titles")?.optString("normalized")?.takeIf { it.isNotEmpty() }
            ?: rawTitle.replace('_', ' ')
        val urls = d.optJSONObject("content_urls")
        val url = urls?.optJSONObject("mobile")?.optString("page")?.takeIf { it.isNotEmpty() }
            ?: urls?.optJSONObject("desktop")?.optString("page")?.takeIf { it.isNotEmpty() }
            ?: "https://$lang.m.wikipedia.org/wiki/${enc(rawTitle.replace(' ', '_'))}"
        return Article(
            id = "$lang:${d.optLong("pageid")}",
            lang = lang,
            topic = topic,
            rtl = d.optString("dir") == "rtl",
            title = title,
            description = d.optString("description"),
            extract = d.optString("extract"),
            image = pickImage(d),
            url = url,
            fetchedAt = System.currentTimeMillis(),
        )
    }

    private fun isStandard(d: JSONObject) = d.optString("type") == "standard" && d.optString("extract").isNotEmpty()

    // ---------- fully random ----------
    // Some wikis (e.g. Persian) are mostly short stubs: prefer a longer article, but if none
    // turns up within MAX_TRIES, show the longest one seen rather than failing.
    private fun randomAny(lang: String): Article {
        var best: JSONObject? = null
        var lastErr: Throwable? = null
        for (i in 0 until MAX_TRIES) {
            try {
                val d = get("https://$lang.wikipedia.org/api/rest_v1/page/random/summary")
                if (!isStandard(d)) continue
                val len = d.optString("extract").length
                if (len >= MIN_EXTRACT) return normalize(d, lang)
                if (best == null || len > best.optString("extract").length) best = d
            } catch (e: Exception) {
                lastErr = e
                if (isNetworkError(e)) break
            }
        }
        best?.let { return normalize(it, lang) }
        throw lastErr ?: WikiException("NONE", "No suitable article found")
    }

    // ---------- random within a topic ----------
    // 1. The topic is resolved to Wikipedia's own article name through redirects
    //    (e.g. Persian "نجوم" -> "اخترشناسی"), which is the word its categories actually use.
    // 2. Search also ranks articles that merely mention a word, so we only keep articles whose
    //    title or categories contain the topic. If that finds too little on the first page, we
    //    fall back to the top few search results.
    // For each (lang, topic) we keep a shuffled pool of titles, fetched from random pages of the
    // top TOPIC_DEPTH results, and remember what was shown to avoid repeats.

    private class Pool {
        var depth = TOPIC_DEPTH
        val offsets = ArrayDeque<Int>()
        val dead = HashSet<Int>()
        val titles = ArrayDeque<String>()
        val seen = HashSet<String>()
        var cycles = 0
        var freshThisCycle = 0
        var query: String? = null
        var matches: ((String) -> Boolean)? = null
        var loose: Boolean? = null
    }

    private val pools = HashMap<String, Pool>()

    // Loose comparison: ignore case, spaces, ZWNJ, dashes and Arabic/Persian letter variants.
    fun fold(s: String): String = s.lowercase()
        .replace(Regex("[\\u200c\\u200d\\s_\\-–—()]+"), "")
        .replace('ي', 'ی').replace('ك', 'ک').replace('ة', 'ه')

    // Languages where the main word of a phrase comes first ("تاریخ ایران", "Histoire de l'Iran").
    private val HEAD_FIRST = setOf(
        "fa", "ar", "arz", "ur", "ps", "ckb", "azb", "mzn", "glk", "he",
        "fr", "es", "it", "pt", "ro", "ca", "gl", "id", "ms", "vi", "th",
    )

    // A phrase matches text if the whole phrase, all of its words, or its main word appear in it.
    fun phraseTest(phrase: String, lang: String): (String) -> Boolean {
        val words = phrase.split(Regex("\\s+")).map(::fold).filter { it.length >= 3 }
        val whole = fold(phrase)
        val head = if (words.size > 1) words[if (lang in HEAD_FIRST) 0 else words.size - 1] else null
        return { t ->
            t.contains(whole) ||
                (words.size > 1 && words.all { t.contains(it) }) ||
                (head != null && head.length >= 4 && t.contains(head))
        }
    }

    fun topicMatcher(lang: String, topic: String, canonical: String): (String) -> Boolean {
        val base = canonical.replace(Regex("\\s*\\([^)]*\\)\\s*$"), "") // drop "(disambiguator)"
        val tests = linkedSetOf(topic, base).map { phraseTest(it, lang) }
        return { text -> val t = fold(text); tests.any { it(t) } }
    }

    // The article title a topic redirects to, or the topic itself if there is no such article.
    private fun resolveTopic(lang: String, topic: String): String = try {
        val d = get("https://$lang.wikipedia.org/w/api.php?" + query(mapOf(
            "action" to "query", "format" to "json", "formatversion" to "2", "redirects" to "1", "titles" to topic,
        )))
        val page = d.optJSONObject("query")?.optJSONArray("pages")?.optJSONObject(0)
        if (page != null && !page.optBoolean("missing") && !page.optBoolean("invalid")) page.optString("title", topic) else topic
    } catch (e: Exception) {
        if (isNetworkError(e)) throw e
        topic
    }

    private class Item(val title: String, val index: Int, val cats: MutableList<String> = mutableListOf()) { var rank = 0 }

    // One page of search results with each article's (visible) categories.
    private fun searchPage(lang: String, q: String, offset: Int): Pair<List<Item>, Boolean> {
        val base = mapOf(
            "action" to "query", "format" to "json", "formatversion" to "2",
            "generator" to "search", "gsrsearch" to q, "gsrnamespace" to "0",
            "gsrlimit" to "$PAGE", "gsroffset" to "$offset",
            "prop" to "categories", "cllimit" to "max", "clshow" to "!hidden",
        )
        val items = LinkedHashMap<Long, Item>()
        var more = false
        var cont = emptyMap<String, String>()
        for (i in 0 until 4) { // follow category continuation
            val d = get("https://$lang.wikipedia.org/w/api.php?" + query(base + cont))
            d.optJSONObject("error")?.let { throw WikiException("SEARCH", it.optString("info", it.optString("code"))) }
            val pages = d.optJSONObject("query")?.optJSONArray("pages")
            if (pages != null) for (k in 0 until pages.length()) {
                val p = pages.getJSONObject(k)
                val it = items.getOrPut(p.optLong("pageid")) { Item(p.optString("title"), p.optInt("index")) }
                val cats = p.optJSONArray("categories")
                if (cats != null) for (c in 0 until cats.length()) {
                    it.cats += cats.getJSONObject(c).optString("title").replace(Regex("^[^:]+:"), "")
                }
            }
            val c = d.optJSONObject("continue")
            more = more || (c?.has("gsroffset") == true)
            val cl = c?.optString("clcontinue").orEmpty()
            if (cl.isEmpty()) break
            cont = mapOf("clcontinue" to cl, "continue" to c!!.optString("continue"))
        }
        val list = items.values.sortedBy { it.index }
        list.forEachIndexed { i, it -> it.rank = offset + i }
        return list to more
    }

    private fun nextTitle(lang: String, topic: String): String {
        val pool = synchronized(pools) { pools.getOrPut("$lang\n$topic") { Pool() } }
        synchronized(pool) {
            if (pool.query == null) {
                val canonical = resolveTopic(lang, topic)
                pool.query = canonical
                pool.matches = topicMatcher(lang, topic, canonical)
            }
            var fetches = 0
            while (pool.titles.isEmpty()) {
                if (fetches++ >= 6) throw WikiException("NONE", "No new results for $topic")
                if (pool.offsets.isEmpty()) {
                    // A new pass over the result pages. If the last pass found nothing new,
                    // everything has been shown: forget what was seen and start over.
                    if (pool.cycles > 0 && pool.freshThisCycle == 0) pool.seen.clear()
                    pool.cycles++
                    pool.freshThisCycle = 0
                    val all = (0 until pool.depth step PAGE).filter { it !in pool.dead }
                    val order = if (0 in all && pool.cycles == 1) all.filter { it != 0 }.shuffled() + 0 else all.shuffled()
                    pool.offsets.addAll(order) // removeLast() takes the most relevant page first
                }
                val offset = pool.offsets.removeLast()
                val (list, more) = searchPage(lang, pool.query!!, offset)
                if (offset == 0 && list.isEmpty()) throw WikiException("NO_RESULTS", topic)
                if (!more) pool.depth = minOf(pool.depth, offset + PAGE)

                val m = pool.matches!!
                val isMatch = { it: Item -> m(it.title) || it.cats.any(m) }
                if (pool.loose == null && offset == 0) pool.loose = list.count(isMatch) < MIN_MATCHES
                val onTopic = list.filter { isMatch(it) || (pool.loose == true && it.rank < LOOSE_TOP) }
                if (onTopic.isEmpty()) pool.dead += offset
                val fresh = onTopic.map { it.title }.filter { it !in pool.seen }
                pool.freshThisCycle += fresh.size
                pool.titles.addAll(fresh.shuffled())
            }
            val title = pool.titles.removeLast()
            pool.seen += title
            return title
        }
    }

    private fun randomInTopic(lang: String, topic: String): Article {
        var best: JSONObject? = null
        for (i in 0 until MAX_TRIES) {
            val title = nextTitle(lang, topic)
            val d = get("https://$lang.wikipedia.org/api/rest_v1/page/summary/${enc(title.replace(' ', '_'))}")
            if (!isStandard(d)) continue
            val len = d.optString("extract").length
            if (len >= MIN_EXTRACT_TOPIC) return normalize(d, lang, topic)
            if (best == null || len > best.optString("extract").length) best = d
        }
        best?.let { return normalize(it, lang, topic) }
        throw WikiException("NONE", "No suitable article for $topic")
    }

    // Each topic gets an equal chance; a topic only gives way to another if it fails.
    private fun randomInTopics(lang: String, topics: List<String>): Article {
        val empty = mutableListOf<String>()
        var lastErr: Throwable? = null
        for (topic in topics.shuffled()) {
            try {
                return randomInTopic(lang, topic)
            } catch (e: Exception) {
                lastErr = e
                if (isNetworkError(e)) throw e
                if (e is WikiException && e.code == "NO_RESULTS") empty += topic
            }
        }
        if (empty.size == topics.size) throw WikiException("NO_RESULTS", empty.joinToString("، "))
        throw lastErr ?: WikiException("NONE", "No suitable article found")
    }

    fun random(lang: String, topics: List<String> = emptyList()): Article {
        if (!LANG_RE.matches(lang)) throw WikiException("LANG", "Invalid language code: $lang")
        val list = topics.map { it.trim() }.filter { it.isNotEmpty() }.take(30)
        return if (list.isNotEmpty()) randomInTopics(lang, list) else randomAny(lang)
    }
}
