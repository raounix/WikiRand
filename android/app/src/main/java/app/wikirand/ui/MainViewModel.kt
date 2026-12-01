package app.wikirand.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.wikirand.data.Article
import app.wikirand.data.Settings
import app.wikirand.data.Store
import app.wikirand.data.Strings
import app.wikirand.data.Wiki
import app.wikirand.data.WikiException
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class Screen { READER, SAVED, SETTINGS }

data class UiState(
    val history: List<Article> = emptyList(),
    val index: Int = -1,
    val loading: Boolean = false,
    val error: String? = null,
    val paused: Boolean = false,
    val screen: Screen = Screen.READER,
    val toast: String? = null,
    /** Increases on every article change, so the reader can animate in the right direction. */
    val step: Int = 0,
) {
    val current: Article? get() = history.getOrNull(index)
    val canPrev: Boolean get() = index > 0
}

data class TimerState(val fraction: Float = 0f, val remainingMs: Long = 0, val paused: Boolean = true)

class MainViewModel(app: Application) : AndroidViewModel(app) {
    companion object {
        private const val HISTORY_LIMIT = 40
        private const val RETRY_MS = 60_000L
    }

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    private val _timer = MutableStateFlow(TimerState())
    val timer: StateFlow<TimerState> = _timer.asStateFlow()

    val settings: StateFlow<Settings> = Store.settings
    val saved = Store.saved

    private var prefetch: Pair<String, Deferred<Article>>? = null
    private var fetchJob: Job? = null
    private var reloadQueued = false
    private var foreground = true
    private var totalMs = 0L
    private var remainingMs = 0L
    private var settingsKeyOnOpen: String? = null
    private var toastJob: Job? = null

    private val strings get() = Strings(settings.value.lang == "fa")

    init {
        next(manual = true)
        viewModelScope.launch {
            var last = SystemClock.elapsedRealtime()
            while (true) {
                delay(250)
                val now = SystemClock.elapsedRealtime()
                val dt = now - last
                last = now
                val paused = effectivelyPaused()
                if (!paused) {
                    remainingMs -= dt
                    if (remainingMs <= 0) next()
                }
                publishTimer()
            }
        }
    }

    // ---------- timer ----------
    private fun effectivelyPaused(): Boolean {
        val s = _state.value
        return s.paused || !foreground || s.loading || s.screen != Screen.READER ||
            !settings.value.autoAdvance || s.history.isEmpty()
    }

    private fun resetTimer(ms: Long? = null) {
        totalMs = ms ?: (settings.value.intervalMin * 60_000L)
        remainingMs = totalMs
        publishTimer()
    }

    private fun publishTimer() {
        val f = if (totalMs > 0) 1f - remainingMs.toFloat() / totalMs else 0f
        _timer.value = TimerState(f, remainingMs.coerceAtLeast(0), effectivelyPaused())
    }

    fun setForeground(fg: Boolean) { foreground = fg; publishTimer() }

    fun togglePause() {
        _state.update { it.copy(paused = !it.paused) }
        publishTimer()
    }

    // ---------- articles ----------
    private suspend fun fetchArticle(s: Settings): Article {
        val a = withContext(Dispatchers.IO) { Wiki.random(s.lang, s.activeTopics) }
        if (s.showImage && a.image != null) {
            val ctx = getApplication<Application>()
            // Warm the image cache so the article appears with its picture.
            withTimeoutOrNull(4000) { ctx.imageLoader.execute(ImageRequest.Builder(ctx).data(a.image).build()) }
        }
        return a
    }

    private fun startPrefetch() {
        val s = settings.value
        val d = viewModelScope.async { fetchArticle(s) }
        prefetch = s.topicsKey to d
    }

    private suspend fun takeArticle(): Article {
        val s = settings.value
        val pf = prefetch
        prefetch = null
        if (pf != null && pf.first == s.topicsKey) {
            try { return pf.second.await() } catch (e: CancellationException) { throw e } catch (_: Exception) { /* fetch fresh */ }
        } else {
            pf?.second?.cancel()
        }
        return fetchArticle(s)
    }

    /** Fetch a fresh article for the current language/topics (after a settings change). */
    fun reload() {
        prefetch?.second?.cancel()
        prefetch = null
        _state.update { it.copy(index = it.history.size - 1) } // a new article, not a step forward in history
        if (_state.value.loading) reloadQueued = true else next(manual = true)
    }

    fun next(manual: Boolean = false) {
        val st = _state.value
        if (st.loading) return
        // Walk forward through history first.
        if (st.index < st.history.size - 1) {
            _state.update { it.copy(index = it.index + 1, step = it.step + 1) }
            resetTimer()
            return
        }
        _state.update { it.copy(loading = true, error = if (manual) null else it.error) }
        fetchJob = viewModelScope.launch {
            try {
                val article = takeArticle()
                _state.update {
                    val h = (it.history + article).takeLast(HISTORY_LIMIT)
                    it.copy(history = h, index = h.size - 1, error = null, step = it.step + 1)
                }
                resetTimer()
                startPrefetch()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val noResults = (e as? WikiException)?.takeIf { it.code == "NO_RESULTS" }?.message?.substringAfter(": ")
                val msg = if (noResults != null) strings.noResults(noResults) else null
                if (_state.value.history.isEmpty()) {
                    _state.update { it.copy(error = msg ?: strings.error) }
                } else {
                    toast(msg ?: strings.offline)
                    resetTimer(if (noResults != null) null else RETRY_MS)
                }
            } finally {
                _state.update { it.copy(loading = false) }
                if (reloadQueued) {
                    reloadQueued = false
                    reload()
                }
            }
        }
    }

    fun prev() {
        if (_state.value.index <= 0) return
        _state.update { it.copy(index = it.index - 1, step = it.step - 1) }
        resetTimer()
    }

    /** Shows a saved article in the reader as if it were just fetched. */
    fun show(a: Article) {
        _state.update {
            val h = (it.history.filter { x -> x.id != a.id } + a).takeLast(HISTORY_LIMIT)
            it.copy(history = h, index = h.size - 1, screen = Screen.READER, error = null, step = it.step + 1)
        }
        resetTimer()
    }

    fun toggleSaved() {
        val a = _state.value.current ?: return
        val now = Store.toggleSaved(a)
        toast(if (now) strings.savedToast else strings.unsavedToast)
    }

    fun removeSaved(id: String) = Store.removeSaved(id)

    // ---------- navigation & settings ----------
    fun go(screen: Screen) {
        val prevScreen = _state.value.screen
        if (screen == Screen.SETTINGS) settingsKeyOnOpen = settings.value.topicsKey
        _state.update { it.copy(screen = screen) }
        if (prevScreen == Screen.SETTINGS && screen != Screen.SETTINGS) {
            if (settingsKeyOnOpen != settings.value.topicsKey || _state.value.history.isEmpty()) reload()
            settingsKeyOnOpen = null
        }
        publishTimer()
    }

    fun updateSettings(f: (Settings) -> Settings) {
        val before = settings.value
        val after = Store.update(f)
        if (before.intervalMin != after.intervalMin) resetTimer()
        if (before.widgetIntervalMin != after.widgetIntervalMin) {
            app.wikirand.widget.WidgetUpdater.schedule(getApplication(), replace = true)
        }
        if (before.topicsKey != after.topicsKey) {
            prefetch?.second?.cancel()
            prefetch = null
        }
        publishTimer()
    }

    fun toast(msg: String) {
        toastJob?.cancel()
        _state.update { it.copy(toast = msg) }
        toastJob = viewModelScope.launch {
            delay(3000)
            _state.update { it.copy(toast = null) }
        }
    }
}
