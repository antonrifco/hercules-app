package com.hercules.mobile.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.hercules.shared.cognitive.ReadinessBand
import com.hercules.shared.cognitive.Tone
import com.hercules.shared.readiness.AssessmentWindow
import com.hercules.shared.readiness.PrepStatus
import com.hercules.shared.readiness.ReadinessConfidence
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

// ------------------------------------------------------------------ palette: an instrument, not a toy

val Ink = Color(0xFF05050E)          // background (matches illustrations + splash)
val Panel = Color(0xFF10111B)        // raised surfaces
val Hairline = Color(0xFF22243A)     // 1dp rules and borders
val Text1 = Color(0xFFE9EBF5)
val Text2 = Color(0xFF8B90A8)

/** Rules, tracks and secondary text for the current surface; lighter panels provide brighter ones so they stay visible. */
val LocalRule = staticCompositionLocalOf { Hairline }
val LocalSubtle = staticCompositionLocalOf { Text2 }
val Cyan = Color(0xFF3FE0FF)
val Brand = Color(0xFF6E6BFF)        // indigo

private val Prima = Color(0xFF2EE6A0)
private val Baik = Color(0xFF9BE35A)
private val Cukup = Color(0xFFFFC857)
private val Rendah = Color(0xFFFF8C4C)
private val Terkuras = Color(0xFFFF4D6D)

val ReadinessBand.color: Color
    get() = when (this) {
        ReadinessBand.PRIMA -> Prima
        ReadinessBand.BAIK -> Baik
        ReadinessBand.CUKUP -> Cukup
        ReadinessBand.RENDAH -> Rendah
        ReadinessBand.TERKURAS -> Terkuras
    }

fun scoreColor(score: Int): Color = ReadinessBand.of(score.coerceIn(0, 100)).color

/** Preparation status of a Moment: green on track, amber needs attention, grey when there isn't enough data. */
val PrepStatus.color: Color
    get() = when (this) {
        PrepStatus.ON_TRACK -> Prima
        PrepStatus.NEEDS_ATTENTION -> Cukup
        PrepStatus.INSUFFICIENT_DATA -> Text2
    }

/** Confidence in today's score: brighter is more certain. */
val ReadinessConfidence.color: Color
    get() = when (this) {
        ReadinessConfidence.HIGH -> Prima
        ReadinessConfidence.MEDIUM -> Baik
        ReadinessConfidence.LOW -> Cukup
        ReadinessConfidence.INSUFFICIENT -> Text2
    }

val Tone.color: Color
    get() = when (this) {
        Tone.POSITIVE -> Prima
        Tone.CAUTION -> Cukup
        Tone.ACTION -> Cyan
    }

/** One hue per Reaction Test window on the day strip. */
val AssessmentWindow.color: Color
    get() = when (this) {
        AssessmentWindow.MORNING -> Color(0xFFFFD166)   // sunrise yellow
        AssessmentWindow.AFTERNOON -> Color(0xFF3D7BFF) // blue
        AssessmentWindow.EVENING -> Color(0xFFE2557F)   // rose
    }

/** Grey for "not enough data": never a score colour. */
val InsufficientColor = Text2

/** The "now" marker: white, so it never looks like a part of the day. */
val NowColor = Color(0xFFFFFFFF)

/** Numerals: monospace = instrument readout. */
val Mono = FontFamily.Monospace

@Composable
fun HerculesTheme(@Suppress("UNUSED_PARAMETER") dark: Boolean, content: @Composable () -> Unit) {
    // Always dark: the product reads like an instrument panel, and matches icon and splash.
    val base = Typography()
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Cyan, onPrimary = Ink, secondary = Brand,
            background = Ink, surface = Ink, surfaceContainer = Panel, surfaceContainerLowest = Panel,
            surfaceVariant = Hairline, onSurface = Text1, onSurfaceVariant = Text2,
            outline = Text2, outlineVariant = Hairline, secondaryContainer = Color(0xFF16263A), onSecondaryContainer = Cyan,
            // Time inputs, chips and selections: deep cyan instead of Material's default purple.
            primaryContainer = Color(0xFF0D2A33), onPrimaryContainer = Cyan, tertiaryContainer = Color(0xFF16263A), onTertiaryContainer = Cyan,
        ),
        typography = base.copy(
            headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Light, letterSpacing = (-0.5).sp),
            titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Normal),
        ),
        content = content,
    )
}

// ------------------------------------------------------------------ formatting

/** Shortens to at most [max] characters, ending with "…" when anything was cut. */
fun String.clip(max: Int): String = if (length <= max) this else take(max - 1).trimEnd() + "…"

val UiLocale: Locale = Locale.ENGLISH
private val zone get() = ZoneId.systemDefault()
private fun fmt(pattern: String, ms: Long) = DateTimeFormatter.ofPattern(pattern, UiLocale).format(Instant.ofEpochMilli(ms).atZone(zone))

fun clockOf(ms: Long) = fmt("HH:mm", ms)
/** "Tue 18 Nov, 21:10": when a reading was taken. */
fun stampOf(ms: Long) = fmt("EEE, d MMM, HH:mm", ms)
fun longDate(ms: Long) = fmt("EEEE, d MMMM", ms)
fun shortDate(ms: Long) = fmt("EEE, d MMM", ms)
fun weekdayShort(ms: Long) = fmt("EEE", ms)
fun dayOfMonth(ms: Long) = fmt("d", ms)

fun dayTag(daysUntil: Int): String = when {
    daysUntil < 0 -> "Done"
    daysUntil == 0 -> "Today"
    else -> "D-$daysUntil"
}

fun countdownLabel(daysUntil: Int, startMs: Long): String = when {
    daysUntil < 0 -> "Done · ${shortDate(startMs)}"
    daysUntil == 0 -> "Today · ${clockOf(startMs)}"
    daysUntil == 1 -> "Tomorrow · ${clockOf(startMs)}"
    else -> "In $daysUntil days · ${shortDate(startMs)}"
}

// ------------------------------------------------------------------ building blocks

/** Small uppercase, letter-spaced label: the voice of every section. */
@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = LocalSubtle.current) {
    Text(text.uppercase(UiLocale), modifier = modifier, color = color, fontSize = 11.sp, letterSpacing = 1.8.sp, fontWeight = FontWeight.Medium)
}

/** Section = a cyan tick, an eyebrow title and a hairline. No card. */
@Composable
fun Section(
    title: String, modifier: Modifier = Modifier, info: String? = null,
    trailing: @Composable (() -> Unit)? = null, content: @Composable () -> Unit,
) {
    Column(modifier.fillMaxWidth().padding(top = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(width = 3.dp, height = 12.dp).background(Cyan))
            HSpace(10.dp)
            Eyebrow(title, color = Text1)
            info?.let { InfoDot(it) }
            Spacer(Modifier.weight(1f))
            trailing?.invoke()
        }
        VSpace(10.dp)
        Box(Modifier.fillMaxWidth().height(1.dp).background(LocalRule.current))
        VSpace(14.dp)
        content()
    }
}

/**
 * A small (i) that opens a bubble with [text] on tap; tap anywhere to close. Keeps explanations one tap away
 * instead of always on screen.
 */
@Composable
fun InfoDot(text: String, modifier: Modifier = Modifier, tint: Color = Text2) {
    var open by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    Box(modifier) {
        Icon(
            androidx.compose.material.icons.Icons.Outlined.Info, "More info", tint = tint,
            modifier = Modifier.size(30.dp).clip(CircleShape).clickable { open = !open }.padding(7.dp),
        )
        if (open) {
            androidx.compose.ui.window.Popup(
                popupPositionProvider = BelowAnchor,
                onDismissRequest = { open = false },
                properties = androidx.compose.ui.window.PopupProperties(focusable = true),
            ) {
                Box(
                    Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF2A3350))
                        .border(1.dp, Cyan.copy(alpha = 0.5f), RoundedCornerShape(10.dp)).clickable { open = false }.padding(12.dp),
                ) { Text(text, style = MaterialTheme.typography.bodyMedium, color = Text1) }
            }
        }
    }
}

/** Under the anchor, centred on it and kept 12dp inside the screen; above it if there is no room below. */
private object BelowAnchor : androidx.compose.ui.window.PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: androidx.compose.ui.unit.IntRect, windowSize: androidx.compose.ui.unit.IntSize,
        layoutDirection: androidx.compose.ui.unit.LayoutDirection, popupContentSize: androidx.compose.ui.unit.IntSize,
    ): androidx.compose.ui.unit.IntOffset {
        val margin = 36
        val x = (anchorBounds.center.x - popupContentSize.width / 2)
            .coerceIn(margin, (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin))
        val below = anchorBounds.bottom + 4
        val y = if (below + popupContentSize.height <= windowSize.height) below else (anchorBounds.top - popupContentSize.height - 4).coerceAtLeast(0)
        return androidx.compose.ui.unit.IntOffset(x, y)
    }
}

/** A bordered panel with sharp corners, optionally with an accent edge on the left. */
@Composable
fun PanelBox(modifier: Modifier = Modifier, accent: Color? = null, content: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min).clip(RoundedCornerShape(6.dp)).background(Panel)
            .border(BorderStroke(1.dp, Hairline), RoundedCornerShape(6.dp)),
    ) {
        if (accent != null) Box(Modifier.width(3.dp).fillMaxHeight().background(accent))
        Box(Modifier.weight(1f).padding(16.dp)) { content() }
    }
}

/** "Last sync", "Last data", "Last: …": when something last arrived. One look everywhere: small, pale white. */
@Composable
fun LastText(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = Text1, modifier = modifier)
}

@Composable
fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier, style = MaterialTheme.typography.bodySmall, color = LocalSubtle.current)
}

/** Outlined tag; reads like a status light rather than a candy pill. */
@Composable
fun Pill(text: String, color: Color, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier.border(BorderStroke(1.dp, color.copy(alpha = 0.55f)), RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = color, modifier = Modifier.size(13.dp))
            HSpace(5.dp)
        } else {
            Box(Modifier.size(6.dp).clip(CircleShape).background(color))
            HSpace(6.dp)
        }
        Text(text.uppercase(UiLocale), color = color, fontSize = 10.sp, letterSpacing = 1.2.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun Dot(color: Color, size: Dp = 10.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

/**
 * The signature bezel: 100 ticks like a watch bezel. Ticks up to the score glow in the band colour,
 * every tenth tick is longer. Thin numerals in the middle.
 */
@Composable
fun ScoreGauge(score: Int, color: Color, size: Dp = 260.dp, caption: String = "Your cognitive state") {
    val p by animateFloatAsState(score / 100f, tween(1100), label = "dial")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val r = this.size.minDimension / 2
            val start = 135.0
            val sweep = 270.0
            for (i in 0..100) {
                val a = Math.toRadians(start + sweep * i / 100)
                val major = i % 10 == 0
                val on = i <= (p * 100).toInt()
                val r0 = r - if (major) 22.dp.toPx() else 14.dp.toPx()
                val r1 = r - 4.dp.toPx()
                drawLine(
                    color = if (on) color else Hairline,
                    start = Offset(c.x + (r0 * cos(a)).toFloat(), c.y + (r0 * sin(a)).toFloat()),
                    end = Offset(c.x + (r1 * cos(a)).toFloat(), c.y + (r1 * sin(a)).toFloat()),
                    strokeWidth = if (major) 2.5.dp.toPx() else 1.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
            // needle dot at the current value
            val a = Math.toRadians(start + sweep * p)
            val rn = r - 34.dp.toPx()
            drawCircle(color, 4.dp.toPx(), Offset(c.x + (rn * cos(a)).toFloat(), c.y + (rn * sin(a)).toFloat()))
            drawCircle(color.copy(alpha = 0.06f), r * 0.62f, c)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$score", fontSize = 88.sp, fontWeight = FontWeight.Thin, color = Text1, letterSpacing = (-4).sp)
            // Kept inside the inner disc: wraps to two centred lines on the smaller gauge.
            Text(
                caption.uppercase(UiLocale), color = Text2, fontSize = 10.sp, letterSpacing = 1.4.sp, lineHeight = 14.sp,
                fontWeight = FontWeight.Medium, textAlign = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 2,
                modifier = Modifier.width(size * 0.58f).offset(y = (-6).dp),
            )
        }
    }
}

@Composable
fun ScoreBar(score: Int, color: Color = scoreColor(score), height: Dp = 4.dp) {
    val p by animateFloatAsState(score / 100f, tween(700), label = "bar")
    val track = LocalRule.current
    Canvas(Modifier.fillMaxWidth().height(height)) {
        drawRect(track)
        drawRect(color, size = Size(this.size.width * p, this.size.height))
    }
}

/** Thin vertical bars (nights of sleep, days of readiness). Null = no data. */
@Composable
fun MiniBars(
    values: List<Float?>,
    max: Float,
    labels: List<String>,
    colorOf: (Float) -> Color,
    target: Float? = null,
    barHeight: Dp = 84.dp,
    /** Optional second line under each label (e.g. the month under the date). */
    subLabels: List<String>? = null,
    /** The number written above each bar. Null = no numbers. */
    valueLabel: ((Float) -> String)? = null,
) {
    val measurer = rememberTextMeasurer()
    val valueStyle = TextStyle(fontFamily = Mono, fontSize = 9.sp, color = Text1)
    Column {
        Canvas(Modifier.fillMaxWidth().height(if (valueLabel != null) barHeight + 14.dp else barHeight)) {
            val n = values.size.coerceAtLeast(1)
            val slot = size.width / n
            val w = (slot * 0.34f).coerceAtMost(10.dp.toPx())
            // Room above the tallest bar for its number.
            val top = if (valueLabel != null) 14.dp.toPx() else 0f
            val full = size.height - top
            values.forEachIndexed { i, v ->
                val x = i * slot + (slot - w) / 2
                drawRect(Hairline, Offset(x + w / 2 - 0.5f, top), Size(1f, full))
                if (v != null) {
                    val h = (v / max).coerceIn(0.03f, 1f) * full
                    drawRoundRect(colorOf(v), Offset(x, size.height - h), Size(w, h), CornerRadius(w / 2))
                    if (valueLabel != null) {
                        val t = measurer.measure(valueLabel(v), valueStyle, maxLines = 1, softWrap = false)
                        drawText(t, topLeft = Offset(i * slot + (slot - t.size.width) / 2, size.height - h - t.size.height - 2.dp.toPx()))
                    }
                }
            }
            target?.let {
                val y = size.height - (it / max).coerceIn(0f, 1f) * full
                drawLine(Text2.copy(alpha = 0.6f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f)))
            }
        }
        VSpace(6.dp)
        Row(Modifier.fillMaxWidth()) {
            labels.forEach { Text(it.uppercase(UiLocale), Modifier.weight(1f), fontSize = 10.sp, lineHeight = if (subLabels != null) 12.sp else TextUnit.Unspecified, letterSpacing = 1.sp, color = Text2, textAlign = TextAlign.Center) }
        }
        if (subLabels != null) {
            Row(Modifier.fillMaxWidth()) {
                subLabels.forEach { Text(it.uppercase(UiLocale), Modifier.weight(1f), fontSize = 9.sp, lineHeight = 11.sp, letterSpacing = 0.5.sp, color = Text2.copy(alpha = 0.7f), textAlign = TextAlign.Center, maxLines = 1, softWrap = false) }
            }
        }
    }
}

/** A labelled reading: eyebrow on top, monospace value below. */
@Composable
fun LabeledValue(label: String, value: String, modifier: Modifier = Modifier, color: Color = Text1) {
    Column(modifier) {
        Eyebrow(label)
        VSpace(4.dp)
        Text(value, fontFamily = Mono, fontSize = 18.sp, color = color)
    }
}

@Composable
fun HSpace(w: Dp) = Spacer(Modifier.width(w))

@Composable
fun VSpace(h: Dp) = Spacer(Modifier.height(h))

val CardGap = Arrangement.spacedBy(22.dp)

/** Small dial for secondary scores (prep, forecast, event-time). */
@Composable
fun ScoreRing(score: Int, label: String, size: Dp = 68.dp, color: Color = scoreColor(score)) {
    val p by animateFloatAsState(score / 100f, tween(800), label = "ring")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val st = 2.dp.toPx()
                val sz = Size(this.size.width - st * 4, this.size.height - st * 4)
                val o = Offset(st * 2, st * 2)
                drawArc(Hairline, -90f, 360f, false, o, sz, style = Stroke(st))
                drawArc(color, -90f, 360f * p, false, o, sz, style = Stroke(st * 1.6f, cap = StrokeCap.Round))
            }
            Text("$score", fontFamily = Mono, fontSize = (size.value * 0.28f).sp, color = Text1)
        }
        VSpace(4.dp)
        Eyebrow(label)
    }
}

/** Icon + monospace value + eyebrow label. */
@Composable
fun FactTile(icon: ImageVector, value: String, label: String, modifier: Modifier = Modifier, tint: Color = Cyan) {
    Column(modifier.padding(end = 6.dp)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
        VSpace(8.dp)
        Text(value, fontFamily = Mono, fontSize = 17.sp, color = Text1, maxLines = 1)
        VSpace(2.dp)
        // Wraps instead of running into the next tile on narrow screens and large font sizes.
        Text(label.uppercase(UiLocale), color = Text2, fontSize = 10.sp, letterSpacing = 1.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium, maxLines = 2, modifier = Modifier.fillMaxWidth())
    }
}

/** Faint glow used behind hero elements. */
fun glow(color: Color) = Brush.radialGradient(listOf(color.copy(alpha = 0.16f), Color.Transparent))

/** Journey illustration (generated artwork on the brand black, so it blends into the page). */
@Composable
fun Illustration(res: Int, modifier: Modifier = Modifier) {
    androidx.compose.foundation.Image(
        androidx.compose.ui.res.painterResource(res),
        contentDescription = null,
        modifier = modifier,
        contentScale = androidx.compose.ui.layout.ContentScale.Fit,
    )
}

/**
 * The app's backdrop behind every page: still black, with a faint dot grid and two soft glows (cyan top right,
 * green lower left), so pages don't feel flat without fighting the cards. The Reaction Test stays plain.
 */
fun androidx.compose.ui.graphics.drawscope.DrawScope.appBackdrop() {
    val w = size.width
    val h = size.height
    drawRect(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Cyan.copy(alpha = 0.10f), androidx.compose.ui.graphics.Color.Transparent), center = androidx.compose.ui.geometry.Offset(w * 0.9f, h * 0.05f), radius = w * 0.9f))
    drawRect(androidx.compose.ui.graphics.Brush.radialGradient(listOf(Prima.copy(alpha = 0.07f), androidx.compose.ui.graphics.Color.Transparent), center = androidx.compose.ui.geometry.Offset(w * 0.05f, h * 0.7f), radius = w * 0.8f))
    val step = 22.dp.toPx()
    val dot = 1.dp.toPx()
    var y = step / 2
    while (y < h) {
        var x = step / 2
        while (x < w) { drawCircle(Hairline, dot, androidx.compose.ui.geometry.Offset(x, y)); x += step }
        y += step
    }
}
