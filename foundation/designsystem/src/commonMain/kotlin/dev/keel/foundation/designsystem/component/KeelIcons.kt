package dev.keel.foundation.designsystem.component

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/**
 * Keel line icons: 24dp, stroke 1.75, rounded caps. Whoever draws them sets the color (tint).
 * They are requested by name from SDUI (`"icon": "home"`). Provisional until there is a set of their own.
 */
object KeelIcons {
    /** A graduation cap: what you learn. */
    val Graduation by lazy { line("graduation", "M2 9l10-5 10 5-10 5z", "M6 11v5c3 2 9 2 12 0v-5", "M22 9v6") }
    val Compass by lazy { line("compass", "M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18z", "M15.5 8.5l-2 5-5 2 2-5z") }
    val Heart by lazy { line("heart", "M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.6A4 4 0 0 1 19 10c0 5.5-7 10-7 10z") }
    val Book by lazy {
        line("book", "M4 5h6a2 2 0 0 1 2 2v12a2 2 0 0 0-2-2H4z", "M20 5h-6a2 2 0 0 0-2 2v12a2 2 0 0 1 2-2h6z")
    }
    val Columns by lazy {
        line("columns", "M3 21h18", "M12 3l8 5H4z", "M4 10h16", "M6 10v8", "M10 10v8", "M14 10v8", "M18 10v8")
    }
    val People by lazy {
        line(
            "people",
            "M9 11a3 3 0 1 0 0-6a3 3 0 1 0 0 6z",
            "M3 20c0-3.3 2.7-6 6-6s6 2.7 6 6",
            "M16 5.2a3 3 0 0 1 0 5.6",
            "M18 14.6c1.8.8 3 2.6 3 4.9",
        )
    }
    val Bell by lazy { line("bell", "M6 16V11a6 6 0 0 1 12 0v5l2 2H4z", "M10 20a2 2 0 0 0 4 0") }
    val Map by lazy { line("map", "M9 4L3 6v14l6-2 6 2 6-2V4l-6 2z", "M9 4v14", "M15 6v14") }

    // Loose symbols for groups and categories.
    val Balloon by lazy { line("balloon", "M12 3c3 0 5 2.6 5 5.6S14.6 15 12 15s-5-3.4-5-6.4S9 3 12 3z", "M12 15c0 2-2 2.5-1.5 6") }
    val Backpack by lazy {
        line("backpack", "M7 9a5 5 0 0 1 10 0v10a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2z", "M10 5V4a2 2 0 0 1 4 0v1", "M9 13h6v3H9z")
    }
    val Flame by lazy { line("flame", "M12 3c1 3 5 5 5 10a5 5 0 0 1-10 0c0-2.5 1.5-4 2.5-5 .3 1.5 1 2.5 2 3 0-3-.5-5.5.5-8z") }
    val Rings by lazy { line("rings", "M14 14a5 5 0 1 1-10 0a5 5 0 1 1 10 0z", "M20 14a5 5 0 1 1-10 0a5 5 0 1 1 10 0z") }
    val Flower by lazy {
        line("flower", "M12 21v-8", "M12 13c-3 0-5-2-5-6l2.5 1.5L12 5l2.5 3.5L17 7c0 4-2 6-5 6z", "M12 18c-2 0-4-1-5-3")
    }
    val Shield by lazy { line("shield", "M12 3l7 3v5c0 5-3 8.5-7 10-4-1.5-7-5-7-10V6z") }
    val Home by lazy { line("home", "M4 11l8-7 8 7v9h-5v-6h-6v6H4z") }
    val Person by lazy { line("person", "M12 12a4 4 0 1 0 0-8a4 4 0 1 0 0 8z", "M4 21c0-4 3.6-7 8-7s8 3 8 7") }
    val Pin by lazy { line("pin", "M12 21s-6-5.6-6-11a6 6 0 0 1 12 0c0 5.4-6 11-6 11z", "M12 12.5a2.5 2.5 0 1 0 0-5a2.5 2.5 0 1 0 0 5z") }
    val Clock by lazy { line("clock", "M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18z", "M12 7v5l3 2") }
    val Lock by lazy { line("lock", "M6 11h12v10H6z", "M8.5 11V8a3.5 3.5 0 0 1 7 0v3") }
    // Profile: animations, help by email and hidden content.
    val Sliders by lazy { line("sliders", "M4 7h10", "M18 7h2", "M4 17h4", "M12 17h8", "M16 5v4", "M10 15v4") }
    val Mail by lazy { line("mail", "M4 6h16v12H4z", "M4 7l8 6 8-6") }
    val EyeOff by lazy { line("eye-off", "M4 4l16 16", "M10 5.2A9 9 0 0 1 12 5c5 0 8.5 4 10 7a15 15 0 0 1-3 3.9", "M6.5 6.8A14 14 0 0 0 2 12c1.5 3 5 7 10 7a9.5 9.5 0 0 0 4.5-1.1", "M9.9 9.9a3 3 0 0 0 4.2 4.2") }
    val Navigation by lazy { line("navigation", "M12 3l7 18-7-4-7 4z") }
    val Calendar by lazy { line("calendar", "M4 6h16v14H4z", "M4 10h16", "M8 3v4", "M16 3v4") }
    val Quote by lazy { line("quote", "M5 17h3l2-4V7H4v6h3z", "M14 17h3l2-4V7h-6v6h3z") }
    val Bookmark by lazy { line("bookmark", "M6 3h12v18l-6-4-6 4z") }
    /** Filled: what you already saved. */
    val BookmarkFilled by lazy { solid("bookmark-filled", "M6 3h12v18l-6-4-6 4z") }
    val Badge by lazy { line("badge", "M12 3l2.5 5 5.5.8-4 3.9.9 5.5L12 15.6 7.1 18.2l.9-5.5-4-3.9 5.5-.8z") }
    val Phone by lazy { line("phone", "M5 4h4l2 5-2.5 1.5a11 11 0 0 0 5 5L15 13l5 2v4a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z") }
    val Puzzle by lazy {
        line("puzzle", "M10 4a2 2 0 0 1 4 0v2h4v4h-2a2 2 0 0 0 0 4h2v4h-4v-2a2 2 0 0 0-4 0v2H6v-4h2a2 2 0 0 0 0-4H6V6h4z")
    }
    /** Ordered list. */
    val ListOrder by lazy { line("list", "M9 6h11", "M9 12h11", "M9 18h11", "M4.5 6h.01", "M4.5 12h.01", "M4.5 18h.01") }

    /** Clock with a back arrow: "go back to what you last opened". */
    val History by lazy { line("history", "M3.5 12a8.5 8.5 0 1 0 2.5-6", "M3.5 4.5V9H8", "M12 7.5V12l3 2") }

    val Music by lazy { line("music", "M9 18V5l11-2v13", "M9 18a3 3 0 1 1-6 0a3 3 0 1 1 6 0z", "M20 16a3 3 0 1 1-6 0a3 3 0 1 1 6 0z") }
    val Megaphone by lazy { line("megaphone", "M4 10v4h3l6 4V6l-6 4z", "M16 9a4 4 0 0 1 0 6", "M18.5 6.5a7.5 7.5 0 0 1 0 11") }
    /** The filled megaphone, for when it is already active (what is featured on home): filled body and line waves. */
    val MegaphoneFilled by lazy {
        ImageVector.Builder(name = "megaphone-filled", defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .addPath(pathData = PathParser().parsePathString("M4 10v4h3l6 4V6l-6 4z").toNodes(), fill = SolidColor(Color.Black))
            .apply {
                listOf("M16 9a4 4 0 0 1 0 6", "M18.5 6.5a7.5 7.5 0 0 1 0 11").forEach { d ->
                    addPath(
                        pathData = PathParser().parsePathString(d).toNodes(),
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = 2f,
                        strokeLineCap = StrokeCap.Round,
                    )
                }
            }
            .build()
    }
    val Grid by lazy { line("grid", "M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h6v6h-6z") }
    val Share by lazy { line("share", "M6 12a2 2 0 1 0 0 .01", "M18 6a2 2 0 1 0 0 .01", "M18 18a2 2 0 1 0 0 .01", "M8 11l8-4", "M8 13l8 4") }
    val Tree by lazy { line("tree", "M8 16.5a4 4 0 0 1-1.6-7.7A4.5 4.5 0 0 1 12 4a4.5 4.5 0 0 1 5.6 4.8A4 4 0 0 1 16 16.5z", "M12 21v-8", "M12 15l-2.5-2", "M12 14l2.5-2") }

    /** Play triangle. */
    val Play by lazy { line("play", "M8 5.5v13l10.5-6.5z") }
    /** Filled ▶: the one in "Watch now" on the Live card and banner. */
    val PlayFilled by lazy { solid("play-filled", "M8 5.5v13l10.5-6.5z") }

    /** A pencil: manage or edit something (Live's "Manage"). */
    val Edit by lazy { line("edit", "M4 20h4L19 9a2.8 2.8 0 0 0-4-4L4 16z", "M13.5 6.5l4 4") }

    /** A screen with a play button: watch a broadcast (Live's "Watch now"). */
    val Video by lazy { line("video", "M3 7h18v12H3z", "M10.5 10.5v5l4-2.5z", "M8 3l4 4 4-4") }

    /** Two overlapping sheets: copy a text. */
    val Copy by lazy { line("copy", "M9 9h11v11H9z", "M5 15H4V4h11v1") }

    /** A highlighter: highlight. */
    val Marker by lazy { line("marker", "M14.5 4.5l5 5L11 18H6v-5z", "M12 7l5 5", "M4 21h8") }

    /** Six dots: the handle to drag and reorder. */
    val Drag by lazy { line("drag", "M9 6h.01", "M15 6h.01", "M9 12h.01", "M15 12h.01", "M9 18h.01", "M15 18h.01") }

    /** A phone's keys: dial a number. */
    val Dialpad by lazy {
        fun key(x: Float, y: Float) = "M${x - 1.6f} ${y}a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z"
        solid("dialpad", *listOf(4f, 9.3f, 14.6f).flatMap { y -> listOf(6f, 12f, 18f).map { x -> key(x, y) } }.toTypedArray(), key(12f, 19.9f))
    }

    /** Delete the last key. */
    val Backspace by lazy { line("backspace", "M8.5 5H21v14H8.5L3 12z", "M12 9.5l5 5", "M17 9.5l-5 5") }

    /** Three dots in a row: more options. */
    val More by lazy { line("more", "M5 12h.01", "M12 12h.01", "M19 12h.01") }

    /** Gift: something new, something given to you. */
    val Gift by lazy {
        line(
            "gift",
            "M3.5 8h17v4h-17z",
            "M5 12v8h14v-8",
            "M12 8v12",
            "M12 8C10.5 5 7 4.3 7 6.3S10 8 12 8z",
            "M12 8c1.5-3 5-3.7 5-1.7S14 8 12 8z",
        )
    }

    /** Plus: add. */
    val Add by lazy { line("add", "M12 5v14", "M5 12h14") }

    /** Check mark in a circle: chosen, done. */
    /** A lone check mark (inside a filled circle: "checked"). */
    val Check by lazy { line("check", "M5 12.5l4.5 4.5L19 7.5") }
    /** To open a list that picks: "Center ▾". */
    val ChevronDown by lazy { line("chevron-down", "M6 9l6 6 6-6") }
    val Download by lazy { line("download", "M12 4v11", "M7 10l5 5 5-5", "M5 20h14") }
    val TextLines by lazy { line("text", "M4 6h16", "M4 12h16", "M4 18h10") }
    val Shuffle by lazy { line("shuffle", "M16 3h5v5", "M4 20L21 3", "M21 16v5h-5", "M15 15l6 6", "M4 4l5 5") }

    /** A game controller. */
    val Gamepad by lazy {
        line(
            "gamepad",
            "M7 7h10a5 5 0 0 1 5 5v1.5a3.5 3.5 0 0 1-6.2 2.2L14.5 14h-5l-1.3 1.7A3.5 3.5 0 0 1 2 13.5V12a5 5 0 0 1 5-5z",
            "M7 10v4", "M5 12h4", "M16 10.5h.01", "M18 13h.01",
        )
    }

    val CheckCircle by lazy { line("check-circle", "M12 3a9 9 0 1 1 0 18a9 9 0 1 1 0-18z", "M8 12.5l2.7 2.7L16 9.5") }

    /** The icon by name; null if it does not exist (whoever draws it uses the art or nothing). */
    fun named(name: String?): ImageVector? = when (name) {
        "graduation" -> Graduation
        "compass" -> Compass
        "heart" -> Heart
        "book" -> Book
        "columns" -> Columns
        "people" -> People
        "map" -> Map
        "bell" -> Bell
        "balloon" -> Balloon
        "backpack" -> Backpack
        "flame" -> Flame
        "rings" -> Rings
        "flower" -> Flower
        "shield" -> Shield
        "tree" -> Tree
        "puzzle" -> Puzzle
        "quote" -> Quote
        "pin" -> Pin
        "clock" -> Clock
        "lock" -> Lock
        "sliders" -> Sliders
        "mail" -> Mail
        "eye-off" -> EyeOff
        "navigation" -> Navigation
        "calendar" -> Calendar
        "bookmark" -> Bookmark
        "badge" -> Badge
        "phone" -> Phone
        "home" -> Home
        "person" -> Person
        "megaphone" -> Megaphone
        "music" -> Music
        "history" -> History
        "list" -> ListOrder
        "grid" -> Grid
        "share" -> Share
        "play" -> Play
        "play-filled" -> PlayFilled
        "video" -> Video
        "edit" -> Edit
        "drag" -> Drag
        "more" -> More
        "dialpad" -> Dialpad
        "backspace" -> Backspace
        "gift" -> Gift
        "add" -> Add
        "check-circle" -> CheckCircle
        "check" -> Check
        "download" -> Download
        "text" -> TextLines
        "shuffle" -> Shuffle
        "gamepad" -> Gamepad
        "copy" -> Copy
        "marker" -> Marker
        else -> null
    }

    private fun solid(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .apply { paths.forEach { d -> addPath(pathData = PathParser().parsePathString(d).toNodes(), fill = SolidColor(Color.Black)) } }
            .build()

    private fun line(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
            .apply {
                paths.forEach { d ->
                    addPath(
                        pathData = PathParser().parsePathString(d).toNodes(),
                        fill = null,
                        stroke = SolidColor(Color.Black),
                        strokeLineWidth = 1.75f,
                        strokeLineCap = StrokeCap.Round,
                        strokeLineJoin = StrokeJoin.Round,
                    )
                }
            }
            .build()
}
