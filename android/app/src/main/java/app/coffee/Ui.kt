package app.coffee

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import kotlin.math.roundToInt

/** A tap with a quiet press state (it dims), instead of a stock ripple. */
fun Modifier.tap(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    this.alpha(if (pressed) .55f else 1f).clickable(source, null, enabled = enabled, onClick = onClick)
}

@Composable
fun Txt(
    text: String, modifier: Modifier = Modifier, size: Float = 14f, weight: Int = 400, color: Color = LocalPalette.current.text,
    font: FontFamily = BodyFont, italic: Boolean = false, spacing: Float = 0f, maxLines: Int = Int.MAX_VALUE,
    align: TextAlign = TextAlign.Unspecified, lineHeight: Float = size * 1.42f, strike: Boolean = false,
) {
    BasicText(
        text, modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            color = color, fontSize = size.sp, fontWeight = FontWeight(weight), fontFamily = font,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal, letterSpacing = spacing.sp,
            textAlign = align, lineHeight = lineHeight.sp, textDecoration = if (strike) TextDecoration.LineThrough else TextDecoration.None,
        ),
    )
}

@Composable
fun TxtA(
    text: AnnotatedString, modifier: Modifier = Modifier, size: Float = 14f, weight: Int = 400, color: Color = LocalPalette.current.text,
    font: FontFamily = BodyFont, maxLines: Int = Int.MAX_VALUE, lineHeight: Float = size * 1.42f,
) {
    BasicText(
        text, modifier, maxLines = maxLines, overflow = TextOverflow.Ellipsis,
        style = TextStyle(color = color, fontSize = size.sp, fontWeight = FontWeight(weight), fontFamily = font, lineHeight = lineHeight.sp),
    )
}

/** Small caps label used for section titles. */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = LocalPalette.current.muted) =
    Txt(text.uppercase(), modifier, size = 10.5f, weight = 700, color = color, spacing = 0.9f)

@Composable
fun Heading(text: String, modifier: Modifier = Modifier, size: Float = 26f) =
    Txt(text, modifier, size = size, weight = 600, font = HeadFont, spacing = -0.4f, lineHeight = size * 1.2f)

@Composable
fun Muted(text: String, modifier: Modifier = Modifier, size: Float = 13f, maxLines: Int = Int.MAX_VALUE) =
    Txt(text, modifier, size = size, color = LocalPalette.current.muted, maxLines = maxLines)

@Composable
fun Glyph(icon: ImageVector, tint: Color, size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Image(icon, null, modifier.size(size), colorFilter = ColorFilter.tint(tint))
}

@Composable
fun IconBtn(
    icon: ImageVector, desc: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = LocalPalette.current.muted,
    boxed: Boolean = false, enabled: Boolean = true, size: Dp = 40.dp, iconSize: Dp = 20.dp, badge: Boolean = false, glyphScale: Float = 1f,
) {
    val p = LocalPalette.current
    Box(
        modifier.size(size)
            .then(if (boxed) Modifier.border(1.dp, p.line, RoundedCornerShape(4.dp)) else Modifier)
            .alpha(if (enabled) 1f else .4f)
            .tap(enabled, onClick).semantics { contentDescription = desc; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        Glyph(icon, tint, iconSize, Modifier.graphicsLayer { scaleX = glyphScale; scaleY = glyphScale })
        if (badge) Box(Modifier.align(Alignment.TopEnd).padding(7.dp).size(7.dp).background(p.accent, CircleShape))
    }
}

@Composable
fun Btn(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false, enabled: Boolean = true, danger: Boolean = false, icon: ImageVector? = null) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(4.dp)
    val fill = if (danger) p.no else p.accent
    Row(
        modifier.height(42.dp).alpha(if (enabled) 1f else .4f).clip(shape)
            .background(if (primary || danger) fill else Color.Transparent)
            .border(1.dp, if (primary || danger) fill else p.line, shape)
            .tap(enabled, onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Glyph(icon, if (primary || danger) p.onAccent else p.text, 17.dp); Spacer(Modifier.width(8.dp)) }
        Txt(label, size = 13.5f, weight = 600, color = if (primary || danger) p.onAccent else p.text, maxLines = 1)
    }
}

/** A small outlined pill button for filters. mode is "on" (selected), "yes", "no" or "" (off). */
@Composable
fun Chip(label: String, mode: String, onClick: () -> Unit, modifier: Modifier = Modifier, count: String? = null, icon: ImageVector? = null) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(3.dp)
    val color = when (mode) { "yes" -> p.yes; "no" -> p.no; "on" -> p.accent; else -> p.text }
    val fill = when (mode) { "yes" -> p.yesBg; "no" -> p.noBg; "on" -> p.accent.copy(alpha = .09f); else -> Color.Transparent }
    Row(
        modifier.height(34.dp).clip(shape).background(fill).border(1.dp, if (mode.isEmpty()) p.line else color, shape)
            .tap(true, onClick).padding(horizontal = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Glyph(icon, color, 15.dp); Spacer(Modifier.width(6.dp)) }
        Txt(label, size = 12.5f, weight = 550, color = color, strike = mode == "no", maxLines = 1)
        if (count != null) { Spacer(Modifier.width(6.dp)); Txt(count, size = 11.5f, weight = 700, color = if (mode.isEmpty()) p.muted else color) }
    }
}

@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val x by animateDpAsState(if (on) 14.dp else 0.dp, label = "toggle")
    Box(
        Modifier.size(34.dp, 20.dp).clip(CircleShape).background(if (on) p.accent else p.line)
            .tap(true) { onChange(!on) }.padding(3.dp),
    ) { Box(Modifier.offset(x = x).size(14.dp).background(if (on) p.onAccent else p.panel, CircleShape)) }
}

@Composable
fun Check(on: Boolean, size: Dp = 20.dp) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(4.dp)
    Box(
        Modifier.size(size).clip(shape).background(if (on) p.accent else Color.Transparent).border(1.5.dp, if (on) p.accent else p.line, shape),
        contentAlignment = Alignment.Center,
    ) { if (on) Glyph(Icons.Check, p.onAccent, size - 6.dp) }
}

@Composable
fun CheckRow(label: String, on: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier, count: String? = null) {
    Row(modifier.fillMaxWidth().tap(true) { onChange(!on) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Check(on)
        Spacer(Modifier.width(12.dp))
        Txt(label, Modifier.weight(1f), size = 14.5f)
        if (count != null) Muted(count, size = 12f)
    }
}

@Composable
fun SwitchRow(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(label, Modifier.weight(1f), size = 14.5f)
        Toggle(on, onChange)
    }
}

/** A thin slider: hairline track, filled up to the thumb. */
@Composable
fun HairSlider(value: Float, onValue: (Float) -> Unit, from: Float, to: Float) {
    val p = LocalPalette.current
    val latest by rememberUpdatedState(onValue)
    var width by remember { mutableIntStateOf(1) }
    val thumb = 22.dp
    val thumbPx = with(LocalDensity.current) { thumb.toPx() }
    fun at(x: Float): Float {
        val share = ((x - thumbPx / 2) / (width - thumbPx)).coerceIn(0f, 1f)
        return (from + share * (to - from)).roundToInt().toFloat()
    }
    val share = ((value - from) / (to - from)).coerceIn(0f, 1f)
    Box(
        Modifier.fillMaxWidth().height(40.dp).onSizeChanged { width = it.width }
            .pointerInput(Unit) { detectTapGestures { latest(at(it.x)) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume(); latest(at(change.position.x)) } },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(Modifier.fillMaxWidth().height(3.dp).background(p.line, CircleShape))
        val position = with(LocalDensity.current) { (share * (width - thumbPx)).toDp() }
        Box(Modifier.width(position + thumb / 2).height(3.dp).background(p.accent, CircleShape))
        Box(Modifier.offset(x = position).size(thumb).shadow(2.dp, CircleShape).background(p.panel, CircleShape).border(1.5.dp, p.accent, CircleShape))
    }
}

@Composable
fun Field(
    value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier, placeholder: String = "", singleLine: Boolean = true,
    minLines: Int = 1, keyboard: androidx.compose.ui.text.input.KeyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
    size: Float = 15f, plain: Boolean = false, weight: Int = 400, font: FontFamily = BodyFont, readOnly: Boolean = false,
    transform: androidx.compose.ui.text.input.VisualTransformation = androidx.compose.ui.text.input.VisualTransformation.None,
) {
    val p = LocalPalette.current
    var focused by remember { mutableStateOf(false) }
    BasicTextField(
        value, onValue, modifier.onFocusChanged { focused = it.isFocused },
        textStyle = TextStyle(color = p.text, fontSize = size.sp, fontFamily = font, fontWeight = FontWeight(weight), lineHeight = (size * 1.45f).sp),
        cursorBrush = SolidColor(p.accent), singleLine = singleLine, minLines = minLines, readOnly = readOnly, visualTransformation = transform,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        decorationBox = { inner ->
            Box(
                if (plain) Modifier.fillMaxWidth() else Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)).background(p.panel)
                    .border(1.dp, if (focused) p.accent else p.line, RoundedCornerShape(4.dp)).padding(horizontal = 12.dp, vertical = 11.dp),
            ) {
                if (value.isEmpty()) Txt(placeholder, size = size, color = p.muted)
                inner()
            }
        },
    )
}

/**
 * Card surface. Three layers make its edge unmistakable even on a white page: a hard offset block in the
 * bean's quadrant color (like a misregistered print), a soft diffuse shadow above it, and a hairline outline.
 * A quadrant also draws a 3dp bar on the card's left edge. `flat` cards (list rows) get only the hairline.
 */
@Composable
fun Surface(modifier: Modifier = Modifier, bar: Color? = null, stale: Boolean = false, flat: Boolean = false, tint: Color? = null, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(6.dp)
    val ink = tint ?: p.text
    Box(
        modifier
            .then(
                if (flat) Modifier else Modifier.drawBehind {
                    val shift = 5.dp.toPx()
                    drawRoundRect(
                        ink.copy(alpha = if (p.dark) .5f else .3f), topLeft = Offset(shift, shift + 1.dp.toPx()), size = size,
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx()),
                    )
                },
            )
            .then(if (flat || p.dark) Modifier else Modifier.shadow(12.dp, shape, ambientColor = Color(0x30000000), spotColor = Color(0x55000000)))
            .clip(shape).background(p.panel)
            .border(1.dp, if (stale) p.no.copy(alpha = .5f) else lerp(p.line, p.text, if (p.dark) .1f else .28f), shape)
            .drawBehind {
                if (stale) {
                    val gap = 20.dp.toPx()
                    var x = -size.height
                    while (x < size.width) {
                        drawLine(p.no.copy(alpha = .07f), Offset(x, size.height), Offset(x + size.height, 0f), 10.dp.toPx())
                        x += gap
                    }
                }
                if (bar != null) drawRect(bar, size = androidx.compose.ui.geometry.Size(3.dp.toPx(), size.height))
            },
    ) { content() }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(LocalPalette.current.line))
}

/** A bottom sheet inside a full-screen Box: a dimmed backdrop and a panel that slides up. */
@Composable
fun BoxScope.BottomSheet(visible: Boolean, onClose: () -> Unit, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val p = LocalPalette.current
    BackHandler(visible) { onClose() }
    AnimatedVisibility(visible, Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0xB021180F)).pointerInput(Unit) { detectTapGestures { onClose() } })
    }
    AnimatedVisibility(
        visible, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it },
    ) {
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(.94f).clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)).background(p.panel)
                .pointerInput(Unit) { detectTapGestures { } }.navigationBarsPadding().imePadding(),
        ) { content() }
    }
}

/** A small centered question with two buttons. */
@Composable
fun BoxScope.Confirm(visible: Boolean, message: String, confirm: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val p = LocalPalette.current
    BackHandler(visible) { onCancel() }
    AnimatedVisibility(visible, Modifier.fillMaxSize(), enter = fadeIn(), exit = fadeOut()) {
        Box(Modifier.fillMaxSize().background(Color(0xB021180F)).pointerInput(Unit) { detectTapGestures { onCancel() } }, contentAlignment = Alignment.Center) {
            Column(
                Modifier.padding(32.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(p.panel).border(1.dp, p.line, RoundedCornerShape(8.dp))
                    .pointerInput(Unit) { detectTapGestures { } }.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Txt(message, size = 17f, weight = 600, font = HeadFont)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Btn("Cancel", onCancel, Modifier.weight(1f))
                    Btn(confirm, onConfirm, Modifier.weight(1f), danger = true)
                }
            }
        }
    }
}

/** A boxed trigger that opens a small list. */
@Composable
fun <T> DropMenu(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier, prefix: String = "") {
    val p = LocalPalette.current
    var open by remember { mutableStateOf(false) }
    var height by remember { mutableIntStateOf(0) }
    val shape = RoundedCornerShape(4.dp)
    Box(modifier.onSizeChanged { height = it.height }) {
        Row(
            Modifier.height(36.dp).clip(shape).border(1.dp, if (open) p.accent else p.line, shape).tap(true) { open = true }.padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Txt(prefix + (options.firstOrNull { it.first == selected }?.second ?: ""), size = 13f, weight = 600, maxLines = 1)
            Spacer(Modifier.width(6.dp))
            Glyph(Icons.Down, p.muted, 15.dp)
        }
        if (open) Popup(alignment = Alignment.TopEnd, offset = IntOffset(0, height + 8), onDismissRequest = { open = false }) {
            Column(
                Modifier.shadow(10.dp, shape).clip(shape).background(p.panel).border(1.dp, p.line, shape).width(IntrinsicSize.Max).padding(4.dp),
            ) {
                for ((value, text) in options) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).tap(true) { onSelect(value); open = false }.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Txt(text, Modifier.weight(1f), size = 14f, weight = if (value == selected) 700 else 400)
                        if (value == selected) { Spacer(Modifier.width(16.dp)); Glyph(Icons.Check, p.text, 15.dp) }
                    }
                }
            }
        }
    }
}

/** Text with #tags shown as quiet colored pills. */
fun tagged(text: String, tag: Color) = buildAnnotatedString {
    text.split(" ").forEachIndexed { index, word ->
        if (index > 0) append(" ")
        if (word.startsWith("#") && word.length > 1) withStyle(SpanStyle(color = tag, background = tag.copy(alpha = .13f), fontWeight = FontWeight.SemiBold)) { append(word) }
        else append(word)
    }
}


/** Tells the app that a bean was just added to the Wish list, from where its heart is on screen. */
val LocalFlight = androidx.compose.runtime.staticCompositionLocalOf<(Offset) -> Unit> { {} }

/** A heart that flies in an arc from a bean's heart to the Wish list tab, shrinking as it lands. */
@Composable
fun FlyingHeart(from: Offset, to: Offset, onLanded: () -> Unit) {
    val p = LocalPalette.current
    val progress = remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        progress.animateTo(1f, androidx.compose.animation.core.tween(620, easing = androidx.compose.animation.core.FastOutSlowInEasing))
        onLanded()
    }
    val t = progress.value
    val arc = with(LocalDensity.current) { 120.dp.toPx() }
    val half = with(LocalDensity.current) { 13.dp.toPx() }
    Glyph(
        Icons.HeartFilled, p.no, 26.dp,
        Modifier.offset {
            IntOffset(
                (from.x + (to.x - from.x) * t - half).roundToInt(),
                (from.y + (to.y - from.y) * t - 4f * arc * t * (1f - t) - half).roundToInt(),
            )
        }.graphicsLayer {
            val scale = 1.25f - 0.6f * t
            scaleX = scale; scaleY = scale
            alpha = if (t > .85f) (1f - t) / .15f else 1f
        },
    )
}
