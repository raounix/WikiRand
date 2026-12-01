package app.wikirand.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import app.wikirand.data.Article
import app.wikirand.data.Settings
import app.wikirand.data.Strings
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import kotlinx.coroutines.launch
import kotlin.math.abs

fun openUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

fun shareArticle(context: Context, a: Article, title: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, a.title)
        putExtra(Intent.EXTRA_TEXT, "${a.title}\n${Uri.decode(a.url)}")
    }
    context.startActivity(Intent.createChooser(send, title))
}

@Composable
fun ReaderScreen(vm: MainViewModel, st: UiState, s: Settings, t: Strings, savedIds: Set<String>) {
    val c = Fluent.colors
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(c.canvas)) {
        Column(Modifier.fillMaxSize()) {
            ReaderTopBar(vm, s, t, savedCount = savedIds.size)
            Box(Modifier.weight(1f).fillMaxWidth()) {
                val current = st.current
                when {
                    current == null && st.error != null -> ErrorState(st.error, t) { vm.next(manual = true) }
                    current == null -> ReaderSkeleton(s.showImage)
                    else -> SwipeArea(t, onNext = { vm.next(manual = true) }, onPrev = vm::prev, canPrev = st.canPrev) {
                        AnimatedContent(
                            targetState = st.step to current,
                            transitionSpec = {
                                val forward = targetState.first >= initialState.first
                                val dir = if (forward) 1 else -1
                                (slideInHorizontally(tween(FluentMotion.SLOW, easing = FluentMotion.decelerateMid)) { it / 5 * dir } +
                                    fadeIn(tween(FluentMotion.SLOW))) togetherWith
                                    (slideOutHorizontally(tween(FluentMotion.NORMAL, easing = FluentMotion.accelerateMid)) { -it / 6 * dir } +
                                        fadeOut(tween(FluentMotion.FAST)))
                            },
                            contentKey = { it.second.id + ":" + it.first },
                            label = "article",
                        ) { (_, a) ->
                            ArticleView(
                                a, s.showImage, t,
                                saved = a.id in savedIds,
                                loading = st.loading,
                                onOpen = { openUrl(context, a.url) },
                                onSave = vm::toggleSaved,
                                onShare = { shareArticle(context, a, t.share) },
                            )
                        }
                    }
                }
            }
            CommandBar(vm, st, s, t, onOpen = { st.current?.let { openUrl(context, it.url) } })
        }
        AnimatedVisibility(
            visible = st.toast != null,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 150.dp),
            enter = slideInVertically(tween(FluentMotion.GENTLE, easing = FluentMotion.decelerateMid)) { it / 2 } + fadeIn(),
            exit = slideOutVertically(tween(FluentMotion.FAST)) { it / 2 } + fadeOut(),
        ) {
            var last by remember { mutableStateOf("") }
            if (st.toast != null) last = st.toast
            FluentToast(last)
        }
    }
}

@Composable
private fun ReaderTopBar(vm: MainViewModel, s: Settings, t: Strings, savedCount: Int) {
    val c = Fluent.colors
    Row(
        Modifier.fillMaxWidth().background(c.canvas).statusBarsPadding().padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LogoTile(32.dp)
        Spacer(Modifier.width(10.dp))
        Text(t.appName, style = FluentType.subtitle1, color = c.fg1)
        Spacer(Modifier.width(8.dp))
        Pill(s.lang.uppercase())
        val n = s.activeTopics.size
        if (n > 0) {
            Spacer(Modifier.width(6.dp))
            Pill("# ${t.topicCount(n)}", Modifier.clickable { vm.go(Screen.SETTINGS) }, brand = true)
        }
        Spacer(Modifier.weight(1f))
        Box {
            FluentIconButton(FluentIcons.BookmarkMultiple, t.saved, { vm.go(Screen.SAVED) }, size = 44.dp)
            if (savedCount > 0) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 6.dp).size(8.dp)
                        .clip(FluentShape.circular).background(c.brandBg),
                )
            }
        }
        FluentIconButton(FluentIcons.Settings, t.settings, { vm.go(Screen.SETTINGS) }, size = 44.dp)
    }
}

/** Horizontal swipes move through articles; the content follows the finger a little. */
@Composable
private fun SwipeArea(t: Strings, onNext: () -> Unit, onPrev: () -> Unit, canPrev: Boolean, content: @Composable () -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val threshold = with(LocalDensity.current) { 96.dp.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(rtl, canPrev) {
                var drag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { drag = 0f },
                    onDragEnd = {
                        // Swiping towards the reading direction's start brings the next article.
                        val towardsNext = if (rtl) drag > 0 else drag < 0
                        if (abs(drag) > threshold) { if (towardsNext) onNext() else if (canPrev) onPrev() }
                        scope.launch { offset.animateTo(0f, tween(FluentMotion.GENTLE, easing = FluentMotion.decelerateMid)) }
                    },
                    onDragCancel = { scope.launch { offset.animateTo(0f) } },
                ) { change, dx ->
                    change.consume()
                    drag += dx
                    scope.launch { offset.snapTo(drag * 0.35f) }
                }
            }
            .graphicsLayer {
                translationX = offset.value
                alpha = 1f - (abs(offset.value) / (threshold * 4)).coerceAtMost(0.4f)
            },
    ) { content() }
}

@Composable
private fun ArticleView(
    a: Article,
    showImage: Boolean,
    t: Strings,
    saved: Boolean,
    loading: Boolean,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
) {
    val c = Fluent.colors
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(top = 4.dp, bottom = 16.dp),
    ) {
        FluentCard(Modifier.fillMaxWidth(), elevation = 3.dp) {
            var imageFailed by remember(a.id) { mutableStateOf(false) }
            if (showImage && a.image != null && !imageFailed) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clickable(onClick = onOpen)) {
                    SubcomposeAsyncImage(
                        model = a.image,
                        contentDescription = a.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        loading = { Skeleton(Modifier.fillMaxSize(), shape = FluentShape.small) },
                        onError = { imageFailed = true },
                    )
                    // A soft fade into the card keeps light images from bleeding into the edges.
                    Box(
                        Modifier.fillMaxWidth().height(48.dp).align(Alignment.BottomCenter)
                            .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f)))),
                    )
                }
            }
            // The article keeps its own direction, whatever the interface language.
            CompositionLocalProvider(LocalLayoutDirection provides if (a.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)) {
                    if (a.topic != null) {
                        FluentChip("# ${a.topic}", selected = true, leading = null)
                        Spacer(Modifier.height(12.dp))
                    }
                    Text(a.title, style = FluentType.title2, color = c.fg1, modifier = Modifier.clickable(onClick = onOpen))
                    if (a.description.isNotEmpty()) {
                        Text(a.description, style = FluentType.body2, color = c.fg3, modifier = Modifier.padding(top = 4.dp))
                    }
                    Box(Modifier.padding(vertical = 16.dp).fillMaxWidth().height(1.dp).background(c.divider))
                    a.extract.split(Regex("\n+")).filter { it.isNotBlank() }.forEachIndexed { i, p ->
                        if (i > 0) Spacer(Modifier.height(12.dp))
                        Text(p, style = FluentType.reading, color = c.fg2)
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 4.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(FluentIcons.Book, null, Modifier.size(16.dp), tint = c.fg4)
                Spacer(Modifier.width(6.dp))
                Text("${a.lang}.wikipedia.org", style = FluentType.caption1, color = c.fg4, modifier = Modifier.weight(1f))
                if (loading) {
                    Skeleton(Modifier.size(40.dp, 6.dp), FluentShape.circular)
                    Spacer(Modifier.width(8.dp))
                }
                FluentIconButton(if (saved) FluentIcons.BookmarkFilled else FluentIcons.Bookmark, if (saved) t.unsave else t.save, onSave, checked = saved)
                FluentIconButton(FluentIcons.Share, t.share, onShare)
            }
        }
        Text(
            t.swipeHint, style = FluentType.caption1, color = c.fg4,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

@Composable
private fun CommandBar(vm: MainViewModel, st: UiState, s: Settings, t: Strings, onOpen: () -> Unit) {
    val c = Fluent.colors
    val timer by vm.timer.collectAsStateWithLifecycle()
    FluentCard(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
        shape = FluentShape.xxLarge,
        elevation = 12.dp,
    ) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(FluentIcons.Timer, null, Modifier.size(16.dp), tint = c.fg3)
            Spacer(Modifier.width(6.dp))
            val label = when {
                !s.autoAdvance -> t.manual
                st.paused -> t.paused
                else -> t.nextIn(formatRemaining(timer.remainingMs, t))
            }
            Text(label, style = FluentType.caption1, color = c.fg3, modifier = Modifier.weight(1f))
            if (s.autoAdvance) {
                FluentIconButton(
                    if (st.paused) FluentIcons.Play else FluentIcons.Pause,
                    if (st.paused) t.resume else t.pause,
                    vm::togglePause, size = 32.dp, checked = st.paused,
                )
            } else {
                Spacer(Modifier.height(32.dp))
            }
        }
        FluentProgressBar(
            if (s.autoAdvance) timer.fraction else 0f, timer.paused,
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Row(
            Modifier.fillMaxWidth().padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FluentIconButton(FluentIcons.ChevronStart, t.prev, vm::prev, appearance = Appearance.SECONDARY, enabled = st.canPrev, size = 48.dp)
            FluentButton(
                t.open, onOpen, Modifier.weight(1f),
                appearance = Appearance.PRIMARY, icon = FluentIcons.Open, iconAtEnd = true,
                enabled = st.current != null, large = true,
            )
            val spin = remember { Animatable(0f) }
            val scope = rememberCoroutineScope()
            FluentIconButton(
                FluentIcons.Shuffle, t.next,
                {
                    vm.next(manual = true)
                    scope.launch { spin.snapTo(0f); spin.animateTo(1f, tween(FluentMotion.SLOWER, easing = FluentMotion.decelerateMid)) }
                },
                Modifier.graphicsLayer { rotationZ = spin.value * 180f },
                appearance = Appearance.TINT, size = 48.dp,
            )
        }
    }
}

fun formatRemaining(ms: Long, t: Strings): String {
    val s = ((ms + 999) / 1000).coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = (s % 60).toString().padStart(2, '0')
    return t.digits(if (h > 0) "$h:${m.toString().padStart(2, '0')}:$sec" else "$m:$sec")
}

@Composable
private fun ReaderSkeleton(showImage: Boolean) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 4.dp)) {
        FluentCard(Modifier.fillMaxWidth(), elevation = 3.dp) {
            if (showImage) Skeleton(Modifier.fillMaxWidth().aspectRatio(16f / 10f), FluentShape.small)
            Column(Modifier.padding(20.dp)) {
                Skeleton(Modifier.fillMaxWidth(0.7f).height(28.dp))
                Spacer(Modifier.height(10.dp))
                Skeleton(Modifier.fillMaxWidth(0.45f).height(16.dp))
                Spacer(Modifier.height(22.dp))
                repeat(5) {
                    Skeleton(Modifier.fillMaxWidth(if (it == 4) 0.6f else 1f).height(14.dp))
                    Spacer(Modifier.height(10.dp))
                }
            }
        }
    }
}

@Composable
private fun ErrorState(message: String, t: Strings, onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        MessageBar(t.errorTitle, message, Modifier.fillMaxWidth()) {
            FluentButton(t.retry, onRetry, icon = FluentIcons.Sync)
        }
    }
}
