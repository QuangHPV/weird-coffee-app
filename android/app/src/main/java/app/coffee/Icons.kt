package app.coffee

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The line icons of the web apps, drawn from their own SVG paths (24 by 24, round caps, thin strokes). */
private fun icon(name: String, vararg paths: String, fill: Boolean = false, width: Float = 1.7f): ImageVector {
    val builder = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
    for (d in paths) {
        builder.addPath(
            pathData = addPathNodes(d),
            fill = if (fill) SolidColor(Color.Black) else null,
            stroke = SolidColor(Color.Black), strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
        )
    }
    return builder.build()
}

private fun circle(cx: Number, cy: Number, r: Number): String {
    val x = cx.toFloat(); val y = cy.toFloat(); val k = r.toFloat()
    return "M${x - k} ${y}a$k $k 0 1 0 ${2 * k} 0a$k $k 0 1 0 ${-2 * k} 0Z"
}

private fun rect(x: Number, y: Number, w: Number, h: Number, r: Number = 1.5): String {
    val a = x.toFloat(); val b = y.toFloat(); val c = w.toFloat(); val d = h.toFloat(); val k = r.toFloat()
    return "M${a + k} ${b}h${c - 2 * k}a$k $k 0 0 1 $k $k" + "v${d - 2 * k}a$k $k 0 0 1 ${-k} $k" + "h${-(c - 2 * k)}a$k $k 0 0 1 ${-k} ${-k}v${-(d - 2 * k)}a$k $k 0 0 1 $k ${-k}Z"
}

object Icons {
    val Heart = icon("heart", "M20.6 5.7a5.3 5.3 0 0 0-7.5 0L12 6.8l-1.1-1.1a5.3 5.3 0 0 0-7.5 7.5L12 21l8.6-7.8a5.3 5.3 0 0 0 0-7.5Z", width = 1.65f)
    val HeartFilled = icon("heartFilled", "M20.6 5.7a5.3 5.3 0 0 0-7.5 0L12 6.8l-1.1-1.1a5.3 5.3 0 0 0-7.5 7.5L12 21l8.6-7.8a5.3 5.3 0 0 0 0-7.5Z", fill = true, width = 1.65f)
    val Archive = icon("archive", rect(2, 3, 20, 5, 1), "M4 8v11a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8m-10 4h4")
    val Unarchive = icon("unarchive", rect(2, 3, 20, 5, 1), "M4 8v11a2 2 0 0 0 2 2h2M20 8v11a2 2 0 0 1-2 2h-2m-7-6 3-3 3 3m-3-3v9")
    val Gear = icon(
        "gear", circle(12, 12, 3),
        "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1Z",
        width = 1.5f,
    )
    val Filters = icon("filters", "M4 6h16M7 12h10m-7 6h4", circle(8, 6, 2), circle(15, 12, 2), circle(12, 18, 2), width = 1.7f)
    val Back = icon("back", "M15 5l-7 7 7 7", width = 2f)
    val Forward = icon("forward", "M9 5l7 7-7 7", width = 2f)
    val Down = icon("down", "M6 9l6 6 6-6", width = 2f)
    val Plus = icon("plus", "M12 5v14M5 12h14", width = 2f)
    val Close = icon("close", "M6 6l12 12M18 6L6 18", width = 2f)
    val Check = icon("check", "M5 12.5l4.5 4.5L19 7", width = 2.2f)
    val Trash = icon("trash", "M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3", width = 1.8f)
    val Search = icon("search", circle(11, 11, 7), "M21 21l-5-5", width = 1.8f)
    val Up = icon("up", "M12 19V5m-6 6 6-6 6 6", width = 1.8f)
    val DownArrow = icon("downArrow", "M12 5v14m-6-6 6 6 6-6", width = 1.8f)
    val Grip = icon(
        "grip", circle(9, 6, 1.2), circle(15, 6, 1.2), circle(9, 12, 1.2), circle(15, 12, 1.2), circle(9, 18, 1.2), circle(15, 18, 1.2),
        fill = true, width = 0.2f,
    )
    val Refresh = icon("refresh", "M20 11a8 8 0 1 0-2.3 5.7M20 4v7h-7", width = 1.8f)
    val Scan = icon("scan", "M4 8V5a1 1 0 0 1 1-1h3M16 4h3a1 1 0 0 1 1 1v3M20 16v3a1 1 0 0 1-1 1h-3M8 20H5a1 1 0 0 1-1-1v-3M4 12h16", width = 1.8f)
    val External = icon("external", "M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5", width = 1.7f)

    // Bottom navigation: a body drawn as a filled shape when selected, and details drawn on top in the paper color.
    val NavBrowse = icon("navBrowse", rect(3, 3, 7, 7), rect(14, 3, 7, 7), rect(3, 14, 7, 7), rect(14, 14, 7, 7), width = 1.8f)
    val NavBrowseFill = icon("navBrowseFill", rect(3, 3, 7, 7), rect(14, 3, 7, 7), rect(3, 14, 7, 7), rect(14, 14, 7, 7), fill = true, width = 1.8f)
    val NavWish = icon("navWish", "M20.8 8.4c0 4.5-8.8 10.7-8.8 10.7S3.2 12.9 3.2 8.4a4.5 4.5 0 0 1 8.8-1.2 4.5 4.5 0 0 1 8.8 1.2Z", width = 1.8f)
    val NavWishFill = icon("navWishFill", "M20.8 8.4c0 4.5-8.8 10.7-8.8 10.7S3.2 12.9 3.2 8.4a4.5 4.5 0 0 1 8.8-1.2 4.5 4.5 0 0 1 8.8 1.2Z", fill = true, width = 1.8f)
    val NavActivity = icon("navActivity", circle(12, 12, 9), "M12 6.5V12l3.7 2.3", width = 1.8f)
    val NavActivityFill = icon("navActivityFill", circle(12, 12, 9), fill = true, width = 1.8f)
    val NavActivityHands = icon("navActivityHands", "M12 6.5V12l3.7 2.3", width = 1.8f)
    val NavBacklog = icon("navBacklog", rect(3, 3, 7, 6), rect(14, 3, 7, 6), rect(8.5, 15, 7, 6), "M6.5 9v3h11V9M12 12v3", width = 1.8f)
    val NavBacklogFill = icon("navBacklogFill", rect(3, 3, 7, 6), rect(14, 3, 7, 6), rect(8.5, 15, 7, 6), fill = true, width = 1.8f)
    val NavBacklogLinks = icon("navBacklogLinks", "M6.5 9v3h11V9M12 12v3", width = 1.8f)
}
