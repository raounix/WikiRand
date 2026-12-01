package app.wikirand.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class Article(
    val id: String,
    val lang: String,
    val topic: String?,
    val rtl: Boolean,
    val title: String,
    val description: String,
    val extract: String,
    val image: String?,
    val url: String,
    val fetchedAt: Long,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id).put("lang", lang).put("topic", topic ?: JSONObject.NULL).put("rtl", rtl)
        .put("title", title).put("description", description).put("extract", extract)
        .put("image", image ?: JSONObject.NULL).put("url", url).put("fetchedAt", fetchedAt)

    companion object {
        private fun JSONObject.str(k: String) = if (isNull(k)) null else optString(k).ifEmpty { null }
        fun fromJson(o: JSONObject) = Article(
            id = o.optString("id"), lang = o.optString("lang"), topic = o.str("topic"),
            rtl = o.optBoolean("rtl"), title = o.optString("title"), description = o.optString("description"),
            extract = o.optString("extract"), image = o.str("image"), url = o.optString("url"),
            fetchedAt = o.optLong("fetchedAt"),
        )
    }
}

data class Settings(
    val lang: String = "fa",           // Wikipedia language edition
    val intervalMin: Int = 10,         // minutes between new articles while the app is open
    val autoAdvance: Boolean = true,   // swap articles on a timer in the app
    val showImage: Boolean = true,
    val theme: String = "auto",        // auto | light | dark
    val topicsEnabled: Boolean = true, // pick articles only from the topics below (when there are any)
    val topics: Map<String, List<String>> = emptyMap(), // per language
    val widgetIntervalMin: Int = 60,   // home-screen widget refresh; Android allows 15 min at most often
) {
    val activeTopics: List<String> get() = if (topicsEnabled) topics[lang].orEmpty() else emptyList()
    val topicsKey: String get() = "$lang|${activeTopics.joinToString("\n")}"

    fun sanitized(): Settings {
        val clean = topics.filterKeys { Wiki.LANG_RE.matches(it) }
            .mapValues { (_, l) -> l.map { it.trim().take(100) }.filter { it.isNotEmpty() }.distinct().take(30) }
            .filterValues { it.isNotEmpty() }
        return copy(
            lang = if (Wiki.LANG_RE.matches(lang)) lang else "fa",
            intervalMin = intervalMin.coerceIn(1, 1440),
            theme = if (theme in listOf("auto", "light", "dark")) theme else "auto",
            topics = clean,
            widgetIntervalMin = widgetIntervalMin.coerceIn(15, 1440),
        )
    }

    fun toJson(): JSONObject = JSONObject()
        .put("lang", lang).put("intervalMin", intervalMin).put("autoAdvance", autoAdvance)
        .put("showImage", showImage).put("theme", theme).put("topicsEnabled", topicsEnabled)
        .put("widgetIntervalMin", widgetIntervalMin)
        .put("topics", JSONObject().apply { topics.forEach { (k, v) -> put(k, JSONArray(v)) } })

    companion object {
        fun fromJson(o: JSONObject): Settings {
            val d = Settings()
            val topics = mutableMapOf<String, List<String>>()
            o.optJSONObject("topics")?.let { t ->
                t.keys().forEach { k ->
                    val arr = t.optJSONArray(k) ?: return@forEach
                    topics[k] = (0 until arr.length()).map { arr.optString(it) }
                }
            }
            return Settings(
                lang = o.optString("lang", d.lang),
                intervalMin = o.optInt("intervalMin", d.intervalMin),
                autoAdvance = o.optBoolean("autoAdvance", d.autoAdvance),
                showImage = o.optBoolean("showImage", d.showImage),
                theme = o.optString("theme", d.theme),
                topicsEnabled = o.optBoolean("topicsEnabled", d.topicsEnabled),
                topics = topics,
                widgetIntervalMin = o.optInt("widgetIntervalMin", d.widgetIntervalMin),
            ).sanitized()
        }
    }
}

/** Settings, saved articles and the widget's current article, kept in SharedPreferences. */
object Store {
    private const val SAVED_LIMIT = 500
    private lateinit var prefs: SharedPreferences

    private val _settings = MutableStateFlow(Settings())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private val _saved = MutableStateFlow<List<Article>>(emptyList())
    val saved: StateFlow<List<Article>> = _saved.asStateFlow()

    fun init(context: Context) {
        if (::prefs.isInitialized) return
        prefs = context.applicationContext.getSharedPreferences("wikirand", Context.MODE_PRIVATE)
        _settings.value = runCatching { Settings.fromJson(JSONObject(prefs.getString("settings", "{}")!!)) }
            .getOrDefault(Settings())
        _saved.value = readList("saved")
    }

    fun update(f: (Settings) -> Settings): Settings {
        val s = f(_settings.value).sanitized()
        _settings.value = s
        prefs.edit().putString("settings", s.toJson().toString()).apply()
        return s
    }

    fun isSaved(id: String) = _saved.value.any { it.id == id }

    fun toggleSaved(a: Article): Boolean {
        val now = !isSaved(a.id)
        _saved.value = if (now) (listOf(a) + _saved.value).take(SAVED_LIMIT) else _saved.value.filter { it.id != a.id }
        writeList("saved", _saved.value)
        return now
    }

    fun removeSaved(id: String) {
        _saved.value = _saved.value.filter { it.id != id }
        writeList("saved", _saved.value)
    }

    var widgetArticle: Article?
        get() = runCatching { Article.fromJson(JSONObject(prefs.getString("widget", null)!!)) }.getOrNull()
        set(v) { prefs.edit().putString("widget", v?.toJson()?.toString()).apply() }

    private fun readList(key: String): List<Article> = runCatching {
        val arr = JSONArray(prefs.getString(key, "[]"))
        (0 until arr.length()).map { Article.fromJson(arr.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun writeList(key: String, list: List<Article>) {
        prefs.edit().putString(key, JSONArray(list.map { it.toJson() }).toString()).apply()
    }
}
