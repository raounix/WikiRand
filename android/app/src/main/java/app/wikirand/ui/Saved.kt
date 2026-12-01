package app.wikirand.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.wikirand.data.Article
import app.wikirand.data.Strings
import coil.compose.AsyncImage

@Composable
fun PageTopBar(title: String, t: Strings, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    val c = Fluent.colors
    Row(
        Modifier.fillMaxWidth().background(c.canvas).statusBarsPadding().padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FluentIconButton(FluentIcons.ArrowBack, t.back, onBack, size = 44.dp)
        Spacer(Modifier.width(6.dp))
        Text(title, style = FluentType.title3, color = c.fg1, modifier = Modifier.weight(1f))
        trailing()
    }
}

@Composable
fun SavedScreen(vm: MainViewModel, saved: List<Article>, t: Strings) {
    val c = Fluent.colors
    Column(Modifier.fillMaxSize().background(c.canvas)) {
        PageTopBar(t.saved, t, { vm.go(Screen.READER) }) {
            if (saved.isNotEmpty()) Pill(t.digits("${saved.size}"), Modifier.padding(end = 14.dp), brand = true)
        }
        if (saved.isEmpty()) {
            Box(Modifier.fillMaxSize()) { EmptyState(FluentIcons.Bookmark, t.savedEmptyTitle, t.savedEmpty) }
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
            ) {
                items(saved, key = { it.id }) { a ->
                    SavedRow(a, t, onOpen = { vm.show(a) }, onDelete = { vm.removeSaved(a.id) }, Modifier.animateItem())
                    Spacer(Modifier.size(10.dp))
                }
                item { Spacer(Modifier.navigationBarsPadding()) }
            }
        }
    }
}

@Composable
private fun SavedRow(a: Article, t: Strings, onOpen: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val c = Fluent.colors
    FluentCard(modifier.fillMaxWidth(), elevation = 1.dp) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen).padding(start = 12.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(64.dp).clip(FluentShape.large).background(c.brandBg2), contentAlignment = Alignment.Center) {
                if (a.image != null) {
                    AsyncImage(a.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Icon(FluentIcons.Book, null, Modifier.size(26.dp), tint = c.brandFg1)
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(a.title, style = FluentType.subtitle2, color = c.fg1, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val sub = a.description.ifEmpty { a.extract }
                if (sub.isNotEmpty()) {
                    Text(sub, style = FluentType.caption1, color = c.fg3, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
                }
                Row(Modifier.padding(top = 6.dp)) {
                    Pill(a.lang.uppercase())
                    if (a.topic != null) {
                        Spacer(Modifier.width(6.dp))
                        Pill("# ${a.topic}", brand = true)
                    }
                }
            }
            FluentIconButton(FluentIcons.Delete, t.remove(a.title), onDelete, tint = c.fg3)
        }
    }
}
