package app.wikirand.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Icons drawn in the Fluent System Icons "Regular" style: a 24px grid, 1.5px strokes,
 * rounded caps and joins. ("Filled" variants fill the same outline.)
 */
object FluentIcons {
    private fun icon(name: String, stroke: String, fill: String? = null, width: Float = 1.6f, mirror: Boolean = false) =
        ImageVector.Builder(
            name = name, defaultWidth = 24.dp, defaultHeight = 24.dp,
            viewportWidth = 24f, viewportHeight = 24f, autoMirror = mirror, // flips in right-to-left layouts
        ).apply {
            if (fill != null) addPath(addPathNodes(fill), fill = SolidColor(Color.Black))
            addPath(
                addPathNodes(stroke),
                stroke = SolidColor(Color.Black), strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }.build()

    val ChevronStart = icon("chevron_start", "M15 5.5L8.5 12l6.5 6.5", mirror = true)
    val ChevronEnd = icon("chevron_end", "M9 5.5l6.5 6.5L9 18.5", mirror = true)
    val ArrowBack = icon("arrow_back", "M19.5 12H5 M11 5.5L4.5 12l6.5 6.5", mirror = true)
    val Shuffle = icon(
        "shuffle",
        "M3 7h3.5c2 0 3.2 1 4.3 2.6l2.4 3.8c1.1 1.6 2.3 2.6 4.3 2.6H20 M17 13l3 3-3 3 " +
            "M3 16h3.5c1.5 0 2.5-.6 3.4-1.6 M14.1 8.6c.9-1 1.9-1.6 3.4-1.6H20 M17 4l3 3-3 3",
    )
    val Open = icon("open", "M14 4h6v6 M20 4l-8.5 8.5 M18.5 14v3.5a2.5 2.5 0 0 1-2.5 2.5H6.5A2.5 2.5 0 0 1 4 17.5V8a2.5 2.5 0 0 1 2.5-2.5H10")
    private const val BOOKMARK = "M7 3.5h10A1.5 1.5 0 0 1 18.5 5v15.2a.5.5 0 0 1-.8.4L12 16.5l-5.7 4.1a.5.5 0 0 1-.8-.4V5A1.5 1.5 0 0 1 7 3.5z"
    val Bookmark = icon("bookmark", BOOKMARK)
    val BookmarkFilled = icon("bookmark_filled", BOOKMARK, fill = BOOKMARK)
    val BookmarkMultiple = icon(
        "bookmark_multiple",
        "M9 3h8.5A2.5 2.5 0 0 1 20 5.5V17 M6 6.5h8A1.5 1.5 0 0 1 15.5 8v12.2a.5.5 0 0 1-.8.4L10 17.2l-4.7 3.4a.5.5 0 0 1-.8-.4V8A1.5 1.5 0 0 1 6 6.5z",
    )
    val Share = icon(
        "share",
        "M15.5 5.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0 M3.5 12a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0 " +
            "M15.5 18.5a2.5 2.5 0 1 0 5 0a2.5 2.5 0 1 0 -5 0 M8.2 10.8l7.6-4.1 M8.2 13.2l7.6 4.1",
    )
    val Settings = icon(
        "settings",
        "M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0 " +
            "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z",
        width = 1.4f,
    )
    private const val PAUSE = "M6.5 4.5h3a.5.5 0 0 1 .5.5v14a.5.5 0 0 1-.5.5h-3a.5.5 0 0 1-.5-.5V5a.5.5 0 0 1 .5-.5z M14.5 4.5h3a.5.5 0 0 1 .5.5v14a.5.5 0 0 1-.5.5h-3a.5.5 0 0 1-.5-.5V5a.5.5 0 0 1 .5-.5z"
    val Pause = icon("pause", PAUSE)
    private const val PLAY = "M7 4.9v14.2a1 1 0 0 0 1.5.86l11.8-7.1a1 1 0 0 0 0-1.72L8.5 4.04A1 1 0 0 0 7 4.9z"
    val Play = icon("play", PLAY)
    val Dismiss = icon("dismiss", "M6 6l12 12 M18 6L6 18")
    val Delete = icon(
        "delete",
        "M4 6.5h16 M9.5 6.5V5A1.5 1.5 0 0 1 11 3.5h2A1.5 1.5 0 0 1 14.5 5v1.5 M6 6.5l1 12.6a2 2 0 0 0 2 1.9h6a2 2 0 0 0 2-1.9L18 6.5 M10 10.5v6 M14 10.5v6",
    )
    val Add = icon("add", "M12 5v14 M5 12h14")
    val Globe = icon(
        "globe",
        "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0 M3.6 9h16.8 M3.6 15h16.8 " +
            "M12 3c-2.4 2.5-3.5 5.5-3.5 9s1.1 6.5 3.5 9 M12 3c2.4 2.5 3.5 5.5 3.5 9s-1.1 6.5-3.5 9",
        width = 1.4f,
    )
    val Timer = icon("timer", "M5 13a7 7 0 1 0 14 0a7 7 0 1 0 -14 0 M12 9.5V13l2.5 2 M9.5 2.75h5 M18.3 5.7l1.4 1.4")
    val Image = icon(
        "image",
        "M3.5 6.5a3 3 0 0 1 3-3h11a3 3 0 0 1 3 3v11a3 3 0 0 1-3 3h-11a3 3 0 0 1-3-3z M4 17l5-5 8.5 8.5 M14 9.5a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0",
    )
    val DarkTheme = icon("dark_theme", "M3 12a9 9 0 1 0 18 0a9 9 0 1 0 -18 0", fill = "M12 3a9 9 0 0 1 0 18z")
    val Tag = icon(
        "tag",
        "M3.5 11.6V5A1.5 1.5 0 0 1 5 3.5h6.6a1.5 1.5 0 0 1 1.1.44l7.4 7.4a1.5 1.5 0 0 1 0 2.12l-6.6 6.6a1.5 1.5 0 0 1-2.12 0l-7.4-7.4a1.5 1.5 0 0 1-.48-1.06z M7 8a1 1 0 1 0 2 0a1 1 0 1 0 -2 0",
    )
    val Apps = icon(
        "apps",
        "M5 4h4.5a1 1 0 0 1 1 1v4.5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z M14.5 4H19a1 1 0 0 1 1 1v4.5a1 1 0 0 1-1 1h-4.5a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z " +
            "M5 13.5h4.5a1 1 0 0 1 1 1V19a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1v-4.5a1 1 0 0 1 1-1z M14.5 13.5H19a1 1 0 0 1 1 1V19a1 1 0 0 1-1 1h-4.5a1 1 0 0 1-1-1v-4.5a1 1 0 0 1 1-1z",
    )
    val Sync = icon("sync", "M19.5 12a7.5 7.5 0 0 1-13 5.1 M4.5 12a7.5 7.5 0 0 1 13-5.1 M17.5 3v4h-4 M6.5 21v-4h4")
    val Warning = icon("warning", "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M12 7.5v5.5 M12 16.4v.1", width = 1.7f)
    val Info = icon("info", "M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18z M12 11v5.5 M12 7.6v.1", width = 1.6f)
    val Checkmark = icon("checkmark", "M5 12.5l4.5 4.5L19 7.5", width = 1.8f)
    val Book = icon(
        "book",
        "M4 5.5A1.5 1.5 0 0 1 5.5 4H11a1 1 0 0 1 1 1v15a2 2 0 0 0-2-2H5.5A1.5 1.5 0 0 1 4 16.5z M20 5.5A1.5 1.5 0 0 0 18.5 4H13a1 1 0 0 0-1 1v15a2 2 0 0 1 2-2h4.5a1.5 1.5 0 0 0 1.5-1.5z",
    )
    val Logo = icon("logo", "M5.5 7l3.2 10L12 9.5l3.3 7.5L18.5 7", width = 2.6f)
}
