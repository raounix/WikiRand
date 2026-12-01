package app.wikirand.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.wikirand.data.LANGUAGES
import app.wikirand.data.SUGGESTED_TOPICS
import app.wikirand.data.Settings
import app.wikirand.data.Strings
import app.wikirand.data.Wiki
import app.wikirand.widget.WikiWidgetProvider

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(vm: MainViewModel, s: Settings, t: Strings) {
    val c = Fluent.colors
    val context = LocalContext.current
    var langSheet by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(c.canvas)) {
        PageTopBar(t.settings, t, { vm.go(Screen.READER) })
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(bottom = 24.dp)) {
            // ---- language ----
            SectionHeader(t.lang)
            ListGroup {
                val name = LANGUAGES.firstOrNull { it.first == s.lang }?.second ?: s.lang
                ListItem(name, subtitle = "${s.lang}.wikipedia.org", icon = FluentIcons.Globe, onClick = { langSheet = true }) {
                    Icon(FluentIcons.ChevronEnd, null, Modifier.size(18.dp), tint = c.fg3)
                }
            }

            // ---- topics ----
            SectionHeader(t.topics)
            ListGroup {
                SwitchItem(t.topicsOnly, s.topicsEnabled, { on -> vm.updateSettings { it.copy(topicsEnabled = on) } }, icon = FluentIcons.Tag)
                ListDivider(0.dp)
                Column(Modifier.padding(16.dp)) {
                    val list = s.topics[s.lang].orEmpty()
                    fun setTopics(l: List<String>) = vm.updateSettings { it.copy(topics = it.topics + (it.lang to l)) }
                    if (list.isEmpty()) {
                        Text(t.noTopics, style = FluentType.body1, color = c.fg3)
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (topic in list) {
                                FluentChip(
                                    topic, selected = s.topicsEnabled, dimmed = !s.topicsEnabled,
                                    onDismiss = { setTopics(list - topic) }, dismissLabel = t.remove(topic),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    var input by remember(s.lang) { mutableStateOf("") }
                    val submit = {
                        val topic = input.trim().replace(Regex("\\s+"), " ")
                        if (topic.isNotEmpty() && topic !in list) setTopics(list + topic)
                        input = ""
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FluentTextField(input, { input = it.take(100) }, t.topicPlaceholder, Modifier.weight(1f), onSubmit = submit)
                        Spacer(Modifier.width(8.dp))
                        FluentButton(t.add, submit, appearance = Appearance.PRIMARY, icon = FluentIcons.Add, enabled = input.isNotBlank())
                    }
                    val suggestions = SUGGESTED_TOPICS[s.lang].orEmpty().filter { it !in list }
                    if (suggestions.isNotEmpty()) {
                        Text(t.suggestions, style = FluentType.caption1Strong, color = c.fg3, modifier = Modifier.padding(top = 16.dp, bottom = 8.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (topic in suggestions) {
                                FluentChip(topic, dashed = true, leading = FluentIcons.Add, onClick = { setTopics(list + topic) })
                            }
                        }
                    }
                    Text(t.topicsHint, style = FluentType.caption1, color = c.fg3, modifier = Modifier.padding(top = 14.dp))
                }
            }

            // ---- reading ----
            SectionHeader(t.reading)
            ListGroup {
                SwitchItem(
                    t.autoAdvance, s.autoAdvance, { on -> vm.updateSettings { it.copy(autoAdvance = on) } },
                    icon = FluentIcons.Timer, subtitle = t.autoAdvanceHint,
                )
                if (s.autoAdvance) {
                    Column(Modifier.padding(start = 52.dp, end = 16.dp, bottom = 14.dp)) {
                        Text("${t.interval}: ${t.every(s.intervalMin)}", style = FluentType.caption1Strong, color = c.fg2)
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (m in listOf(1, 5, 10, 15, 30, 60)) {
                                FluentChip(t.short(m), selected = s.intervalMin == m, onClick = { vm.updateSettings { it.copy(intervalMin = m) } })
                            }
                        }
                    }
                }
                ListDivider()
                SwitchItem(t.showImage, s.showImage, { on -> vm.updateSettings { it.copy(showImage = on) } }, icon = FluentIcons.Image)
            }

            // ---- appearance ----
            SectionHeader(t.appearance)
            ListGroup {
                ListItem(t.theme, icon = FluentIcons.DarkTheme)
                Segmented(
                    listOf("auto" to t.themeAuto, "light" to t.themeLight, "dark" to t.themeDark),
                    s.theme, { v -> vm.updateSettings { it.copy(theme = v) } },
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                )
            }

            // ---- widget ----
            SectionHeader(t.widget)
            ListGroup {
                ListItem(t.widgetInterval, subtitle = t.every(s.widgetIntervalMin), icon = FluentIcons.Apps)
                FlowRow(
                    Modifier.padding(start = 52.dp, end = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (m in listOf(15, 30, 60, 180, 360, 720)) {
                        FluentChip(t.short(m), selected = s.widgetIntervalMin == m, onClick = { vm.updateSettings { it.copy(widgetIntervalMin = m) } })
                    }
                }
                Text(t.widgetHint, style = FluentType.caption1, color = c.fg3, modifier = Modifier.padding(start = 52.dp, end = 16.dp, top = 12.dp, bottom = 12.dp))
                val mgr = remember { AppWidgetManager.getInstance(context) }
                if (Build.VERSION.SDK_INT >= 26 && mgr.isRequestPinAppWidgetSupported) {
                    FluentButton(
                        t.widget, {
                            mgr.requestPinAppWidget(ComponentName(context, WikiWidgetProvider::class.java), null, null)
                        },
                        Modifier.padding(start = 52.dp, end = 16.dp, bottom = 16.dp),
                        appearance = Appearance.TINT, icon = FluentIcons.Add,
                    )
                }
            }

            // ---- about ----
            SectionHeader(t.about)
            ListGroup {
                ListItem("WikiRand 2.0", subtitle = t.aboutText, icon = FluentIcons.Info)
            }
        }
    }
    if (langSheet) LanguageSheet(s, t, onDismiss = { langSheet = false }) { code ->
        vm.updateSettings { it.copy(lang = code) }
        langSheet = false
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSheet(s: Settings, t: Strings, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val c = Fluent.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.bg1,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        dragHandle = {
            Box(Modifier.padding(vertical = 10.dp).size(36.dp, 4.dp).background(c.stroke1, FluentShape.circular))
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).imePadding().navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(t.lang, style = FluentType.subtitle1, color = c.fg1, modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 8.dp))
            val all = if (LANGUAGES.any { it.first == s.lang }) LANGUAGES else LANGUAGES + (s.lang to s.lang)
            for ((code, name) in all) {
                val on = code == s.lang
                Row(
                    Modifier.fillMaxWidth().clickable { onPick(code) }
                        .background(if (on) c.brandBg2 else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(name, style = if (on) FluentType.body1Strong.copy(fontSize = FluentType.body2.fontSize) else FluentType.body2, color = if (on) c.brandFg2 else c.fg1, modifier = Modifier.weight(1f))
                    Text(code, style = FluentType.caption1, color = c.fg3)
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.size(20.dp)) {
                        if (on) Icon(FluentIcons.Checkmark, null, Modifier.size(20.dp), tint = c.brandFg1)
                    }
                }
            }
            var custom by remember { mutableStateOf("") }
            val valid = Wiki.LANG_RE.matches(custom.trim().lowercase())
            Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                FluentTextField(custom, { custom = it.take(16) }, t.langCustom, Modifier.weight(1f), onSubmit = { if (valid) onPick(custom.trim().lowercase()) })
                Spacer(Modifier.width(8.dp))
                FluentButton(t.done, { onPick(custom.trim().lowercase()) }, appearance = Appearance.PRIMARY, enabled = valid)
            }
        }
    }
}
