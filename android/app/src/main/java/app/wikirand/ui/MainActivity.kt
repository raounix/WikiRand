package app.wikirand.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.wikirand.data.Strings

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val s by vm.settings.collectAsStateWithLifecycle()
            FluentTheme(s.theme) {
                val c = Fluent.colors
                DisposableEffect(c.dark) {
                    val bar = if (c.dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, c.canvas.toArgb())
                    enableEdgeToEdge(statusBarStyle = bar, navigationBarStyle = bar)
                    onDispose {}
                }
                App(vm)
            }
        }
    }

    override fun onStart() { super.onStart(); vm.setForeground(true) }
    override fun onStop() { vm.setForeground(false); super.onStop() }
}

@Composable
fun App(vm: MainViewModel) {
    val st by vm.state.collectAsStateWithLifecycle()
    val s by vm.settings.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val t = Strings(s.lang == "fa")
    BackHandler(enabled = st.screen != Screen.READER) { vm.go(Screen.READER) }
    CompositionLocalProvider(LocalLayoutDirection provides if (t.fa) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(Modifier.fillMaxSize().background(Fluent.colors.canvas)) {
            AnimatedContent(
                targetState = st.screen,
                transitionSpec = {
                    // Pages slide in from the end edge, Fluent's "enter from side" motion.
                    val enter = targetState != Screen.READER
                    val dir = if (enter) 1 else -1
                    (slideInHorizontally(tween(FluentMotion.SLOW, easing = FluentMotion.decelerateMid)) { it / 4 * dir } + fadeIn(tween(FluentMotion.NORMAL))) togetherWith
                        (slideOutHorizontally(tween(FluentMotion.NORMAL, easing = FluentMotion.accelerateMid)) { -it / 8 * dir } + fadeOut(tween(FluentMotion.FAST)))
                },
                label = "screen",
            ) { screen ->
                when (screen) {
                    Screen.READER -> ReaderScreen(vm, st, s, t, saved.map { it.id }.toSet())
                    Screen.SAVED -> SavedScreen(vm, saved, t)
                    Screen.SETTINGS -> SettingsScreen(vm, s, t)
                }
            }
        }
    }
}
