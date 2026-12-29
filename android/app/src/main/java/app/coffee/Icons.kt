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

private const val ARROW_UP = "M12 3 21 13h-5v8H8v-8H3z"
private const val ARROW_DOWN = "M12 21 3 11h5V3h8v8h5z"

private fun circle(cx: Number, cy: Number, r: Number): String {
    val x = cx.toFloat(); val y = cy.toFloat(); val k = r.toFloat()
    return "M${x - k} ${y}a$k $k 0 1 0 ${2 * k} 0a$k $k 0 1 0 ${-2 * k} 0Z"
}

private fun rect(x: Number, y: Number, w: Number, h: Number, r: Number = 1.5): String {
    val a = x.toFloat(); val b = y.toFloat(); val c = w.toFloat(); val d = h.toFloat(); val k = r.toFloat()
    return "M${a + k} ${b}h${c - 2 * k}a$k $k 0 0 1 $k $k" + "v${d - 2 * k}a$k $k 0 0 1 ${-k} $k" + "h${-(c - 2 * k)}a$k $k 0 0 1 ${-k} ${-k}v${-(d - 2 * k)}a$k $k 0 0 1 $k ${-k}Z"
}

object Icons {
    val MapPin = icon("mapPin", "M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0", circle(12, 10, 3))
    val BrewFilter = icon("brewFilter", "M4 4h16l-6 8v5h-4v-5z", "M7 21h10")
    val BrewEspresso = icon("brewEspresso", "M4 9h13v4a6 6 0 0 1-6 6h-1a6 6 0 0 1-6-6z", "M17 11h1a2.5 2.5 0 0 1 0 5h-2M8 3v3M12 3v3")
    val BrewIce = icon("brewIce", "M5 4h14l-2 17H7z", "m8.5 11 4-1 1 4-4 1z")
    val BrewMoka = icon("brewMoka", "M8 3h8l-2 8h-4zM10 13h4l2 8H8zM9 12h6M16 5l4 1-3 5")
    val Heart = icon("heart", "M20.6 5.7a5.3 5.3 0 0 0-7.5 0L12 6.8l-1.1-1.1a5.3 5.3 0 0 0-7.5 7.5L12 21l8.6-7.8a5.3 5.3 0 0 0 0-7.5Z", width = 1.65f)
    val HeartFilled = icon("heartFilled", "M20.6 5.7a5.3 5.3 0 0 0-7.5 0L12 6.8l-1.1-1.1a5.3 5.3 0 0 0-7.5 7.5L12 21l8.6-7.8a5.3 5.3 0 0 0 0-7.5Z", fill = true, width = 1.65f)
    val Gear = icon(
        "gear", circle(12, 12, 3),
        "M19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1Z",
        width = 1.5f,
    )
    // Three sliders: each track stops short of its knob, so no line runs through another shape.
    val Filters = icon("filters", "M21 4h-7M10 4H3M21 12h-9M8 12H3M21 20h-5M12 20H3M14 2v4M8 10v4M16 18v4", width = 1.8f)
    val Back = icon("back", "M15 5l-7 7 7 7", width = 2f)
    val Forward = icon("forward", "M9 5l7 7-7 7", width = 2f)
    val Down = icon("down", "M6 9l6 6 6-6", width = 2f)
    val Plus = icon("plus", "M12 5v14M5 12h14", width = 2f)
    val VoteUp = icon("voteUp", ARROW_UP)
    val VoteUpFilled = icon("voteUpFilled", ARROW_UP, fill = true)
    val VoteDown = icon("voteDown", ARROW_DOWN)
    val VoteDownFilled = icon("voteDownFilled", ARROW_DOWN, fill = true)
    val Bag = icon("bag", "M5 8h14l1 13H4z", "M8.5 11V7a3.5 3.5 0 0 1 7 0v4")
    val BagFilled = icon("bagFilled", "M5 8h14l1 13H4z", "M8.5 8V7a3.5 3.5 0 0 1 7 0v1", fill = true)
    val Shuffle = icon("shuffle", "M3 7h3c5 0 6 10 11 10h4M3 17h3c2 0 3.3-1.5 4.4-3.5M13.5 9C14.5 7.7 15.6 7 17 7h4M18 4l3 3-3 3M18 14l3 3-3 3")
    val Person = icon("person", circle(12, 8, 4), "M4 21a8 8 0 0 1 16 0")
    val Dice = icon("dice", rect(4, 4, 16, 16, 3), "M9 9h.01M15 15h.01M15 9h.01M9 15h.01", width = 2.2f)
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

    // Flavour families (Lucide: cherry, grape, banana, apple, citrus, wine, wheat, flame, nut, candy, flower-2).
    val Berry = icon("berry", "M2 17a5 5 0 0 0 10 0c0-2.76-2.5-5-5-3-2.5-2-5 .24-5 3Z", "M12 17a5 5 0 0 0 10 0c0-2.76-2.5-5-5-3-2.5-2-5 .24-5 3Z", "M7 14c3.22-2.91 4.29-8.75 5-12 1.66 2.38 4.94 9 5 12", "M22 9c-4.29 0-7.14-2.33-10-7 5.71 0 10 4.67 10 7Z", width = 1.8f)
    val DriedFruit = icon("driedFruit", "M22 5V2l-5.89 5.89", circle(16.6, 15.89, 3), circle(8.11, 7.4, 3), circle(12.35, 11.65, 3), circle(13.91, 5.85, 3), circle(18.15, 10.09, 3), circle(6.56, 13.2, 3), circle(10.8, 17.44, 3), circle(5, 19, 3), width = 1.8f)
    val OtherFruit = icon("otherFruit", "M4 13c3.5-2 8-2 10 2a5.5 5.5 0 0 1 8 5", "M5.15 17.89c5.52-1.52 8.65-6.89 7-12C11.55 4 11.5 2 13 2c3.22 0 5 5.5 5 8 0 6.5-4.2 12-10.49 12C5.11 22 2 22 2 20c0-1.5 1.14-1.55 3.15-2.11Z", width = 1.8f)
    val Fruity = icon("fruity", "M12 6.528V3a1 1 0 0 1 1-1h0", "M18.237 21A15 15 0 0 0 22 11a6 6 0 0 0-10-4.472A6 6 0 0 0 2 11a15.1 15.1 0 0 0 3.763 10 3 3 0 0 0 3.648.648 5.5 5.5 0 0 1 5.178 0A3 3 0 0 0 18.237 21", width = 1.8f)
    val Citrus = icon("citrus", "M21.66 17.67a1.08 1.08 0 0 1-.04 1.6A12 12 0 0 1 4.73 2.38a1.1 1.1 0 0 1 1.61-.04z", "M19.65 15.66A8 8 0 0 1 8.35 4.34", "m14 10-5.5 5.5", "M14 17.85V10H6.15", width = 1.8f)
    val Fermented = icon("fermented", "M8 22h8", "M7 10h10", "M12 15v7", "M12 15a5 5 0 0 0 5-5c0-2-.5-4-2-8H9c-1.5 4-2 6-2 8a5 5 0 0 0 5 5Z", width = 1.8f)
    val Roasted = icon("roasted", "M2 22 16 8", "M3.47 12.53 5 11l1.53 1.53a3.5 3.5 0 0 1 0 4.94L5 19l-1.53-1.53a3.5 3.5 0 0 1 0-4.94Z", "M7.47 8.53 9 7l1.53 1.53a3.5 3.5 0 0 1 0 4.94L9 15l-1.53-1.53a3.5 3.5 0 0 1 0-4.94Z", "M11.47 4.53 13 3l1.53 1.53a3.5 3.5 0 0 1 0 4.94L13 11l-1.53-1.53a3.5 3.5 0 0 1 0-4.94Z", "M20 2h2v2a4 4 0 0 1-4 4h-2V6a4 4 0 0 1 4-4Z", "M11.47 17.47 13 19l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L5 19l1.53-1.53a3.5 3.5 0 0 1 4.94 0Z", "M15.47 13.47 17 15l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L9 15l1.53-1.53a3.5 3.5 0 0 1 4.94 0Z", "M19.47 9.47 21 11l-1.53 1.53a3.5 3.5 0 0 1-4.94 0L13 11l1.53-1.53a3.5 3.5 0 0 1 4.94 0Z", width = 1.8f)
    val Spice = icon("spice", "M12 3q1 4 4 6.5t3 5.5a1 1 0 0 1-14 0 5 5 0 0 1 1-3 1 1 0 0 0 5 0c0-2-1.5-3-1.5-5q0-2 2.5-4", width = 1.8f)
    val NuttyCocoa = icon("nuttyCocoa", "M12 4V2", "M5 10v4a7.004 7.004 0 0 0 5.277 6.787c.412.104.802.292 1.102.592L12 22l.621-.621c.3-.3.69-.488 1.102-.592A7.003 7.003 0 0 0 19 14v-4", "M12 4C8 4 4.5 6 4 8c-.243.97-.919 1.952-2 3 1.31-.082 1.972-.29 3-1 .54.92.982 1.356 2 2 1.452-.647 1.954-1.098 2.5-2 .595.995 1.151 1.427 2.5 2 1.31-.621 1.862-1.058 2.5-2 .629.977 1.162 1.423 2.5 2 1.209-.548 1.68-.967 2-2 1.032.916 1.683 1.157 3 1-1.297-1.036-1.758-2.03-2-3-.5-2-4-4-8-4Z", width = 1.8f)
    val Sweet = icon("sweet", "M10 7v10.9", "M14 6.1V17", "M16 7V3a1 1 0 0 1 1.707-.707 2.5 2.5 0 0 0 2.152.717 1 1 0 0 1 1.131 1.131 2.5 2.5 0 0 0 .717 2.152A1 1 0 0 1 21 8h-4", "M16.536 7.465a5 5 0 0 0-7.072 0l-2 2a5 5 0 0 0 0 7.07 5 5 0 0 0 7.072 0l2-2a5 5 0 0 0 0-7.07", "M8 17v4a1 1 0 0 1-1.707.707 2.5 2.5 0 0 0-2.152-.717 1 1 0 0 1-1.131-1.131 2.5 2.5 0 0 0-.717-2.152A1 1 0 0 1 3 16h4", width = 1.8f)
    val Floral = icon("floral", "M12 5a3 3 0 1 1 3 3m-3-3a3 3 0 1 0-3 3m3-3v1M9 8a3 3 0 1 0 3 3M9 8h1m5 0a3 3 0 1 1-3 3m3-3h-1m-2 3v-1", circle(12, 8, 2), "M12 10v12", "M12 22c4.2 0 7-1.667 7-5-4.2 0-7 1.667-7 5Z", "M12 22c-4.2 0-7-1.667-7-5 4.2 0 7 1.667 7 5Z", width = 1.8f)

    // Bottom navigation: a body drawn as a filled shape when selected, and details drawn on top in the paper color.
    val NavBrowse = icon("navBrowse", rect(3, 3, 7, 7), rect(14, 3, 7, 7), rect(3, 14, 7, 7), rect(14, 14, 7, 7), width = 1.8f)
    val NavBrowseFill = icon("navBrowseFill", rect(3, 3, 7, 7), rect(14, 3, 7, 7), rect(3, 14, 7, 7), rect(14, 14, 7, 7), fill = true, width = 1.8f)
    val NavShelf = icon("navShelf", "M3 10.5h18M3 20.5h18", "M5.5 10.5V4.5h4v6M13 10.5V3h5v7.500", "M6 20.5v-6h5v6M14.500 20.5v-5h4v5", width = 1.8f)
    val NavShelfFill = icon("navShelfFill", "M3 10.5h18M3 20.5h18", "M5.5 10.5V4.5h4v6zM13 10.5V3h5v7.500z", "M6 20.5v-6h5v6zM14.500 20.5v-5h4v5z", fill = true, width = 1.8f)
    val NavActivity = icon("navActivity", circle(12, 12, 9), "M12 6.5V12l3.7 2.3", width = 1.8f)
    val NavActivityFill = icon("navActivityFill", circle(12, 12, 9), fill = true, width = 1.8f)
    val NavActivityHands = icon("navActivityHands", "M12 6.5V12l3.7 2.3", width = 1.8f)
    val NavFarms = icon("navFarms", "M3 6l6-3 6 3 6-3v15l-6 3-6-3-6 3Z", "M9 3v15M15 6v15", width = 1.8f)
    val NavFarmsFill = icon("navFarmsFill", "M3 6l6-3 6 3 6-3v15l-6 3-6-3-6 3Z", fill = true, width = 1.8f)
    val NavFarmsFolds = icon("navFarmsFolds", "M9 3v15M15 6v15", width = 1.8f)
    val NavBacklog = icon("navBacklog", rect(3, 3, 7, 6), rect(14, 3, 7, 6), rect(8.5, 15, 7, 6), "M6.5 9v3h11V9M12 12v3", width = 1.8f)
    val NavBacklogFill = icon("navBacklogFill", rect(3, 3, 7, 6), rect(14, 3, 7, 6), rect(8.5, 15, 7, 6), fill = true, width = 1.8f)
    val NavBacklogLinks = icon("navBacklogLinks", "M6.5 9v3h11V9M12 12v3", width = 1.8f)
}
