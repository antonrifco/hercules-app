package com.hercules.mobile.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.SyncAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hercules.shared.cognitive.ReadinessBand
import kotlin.math.PI
import kotlin.math.sin

/** Illustrations for About Hercules, one per section that benefits from a picture. Drawn, not bitmaps. */
@Composable
fun AboutArt(heading: String) {
    when (heading) {
        "What it does" -> ArtFrame { BandsArt() }
        "How the score is made" -> ArtFrame { InputsArt(); VSpace(18.dp); DayCurveArt() }
        "Privacy" -> ArtFrame { PrivacyArt() }
    }
}

@Composable
private fun ArtFrame(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp)
            .border(1.dp, Hairline, RoundedCornerShape(10.dp)).padding(14.dp),
    ) { content() }
}

/** The five bands as Herc's faces, low to high, with the score where each begins. */
@Composable
private fun BandsArt() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        ReadinessBand.entries.reversed().forEach { b ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {
                Herc(b.mood(), size = 44.dp)
                VSpace(4.dp)
                Text(b.label, fontSize = 11.sp, color = b.color, textAlign = TextAlign.Center)
                Text(if (b.minScore > 0) "${b.minScore}+" else "<40", fontFamily = Mono, fontSize = 10.sp, color = Text2)
            }
        }
    }
}

/** Sleep, body signals and the Reaction Test go in; one score comes out. */
@Composable
private fun InputsArt() {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            InputChip(Icons.Rounded.Bedtime, "Sleep + body clock", Brand)
            InputChip(Icons.Rounded.Favorite, "Body signals (can only lower)", Color(0xFFFF8C4C))
            InputChip(Icons.Rounded.Timer, "Reaction Test (60% for 2 h)", Cyan)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Text2, modifier = Modifier.padding(horizontal = 8.dp).size(20.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Herc(HercMood.GOOD, size = 52.dp)
            Text("72", fontFamily = Mono, fontSize = 20.sp, color = ReadinessBand.BAIK.color)
        }
    }
}

@Composable
private fun InputChip(icon: ImageVector, label: String, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        HSpace(8.dp)
        Text(label, fontSize = 12.sp, color = Text1)
    }
}

/**
 * One day: sleep pressure builds from waking and the body clock rises into the afternoon, so alertness is high
 * after a good night, dips after lunch a little and falls into the night. Schematic, not your data.
 */
@Composable
private fun DayCurveArt() {
    Text("A typical day", fontSize = 11.sp, color = Text2)
    VSpace(6.dp)
    Canvas(Modifier.fillMaxWidth().height(96.dp)) {
        val w = size.width
        val h = size.height
        // Night shading (00–07 and 23–24 of a 24-hour axis starting at 06:00).
        fun x(hour: Float) = (hour - 6f) / 24f * w
        drawRect(Brand.copy(alpha = 0.12f), Offset(x(23f), 0f), androidx.compose.ui.geometry.Size(x(31f) - x(23f), h))
        // Alertness: falls with hours awake, lifted by the body clock (peak mid-afternoon).
        val path = Path()
        var first = true
        var hour = 6f
        while (hour <= 30f) {
            val awake = if (hour <= 23f) hour - 7f else 16f - (hour - 23f) * 2f
            val pressure = (awake.coerceAtLeast(0f) / 16f)
            val clock = sin(2 * PI * (hour - 9.5) / 24.0).toFloat()
            val a = (0.75f - 0.45f * pressure + 0.18f * clock).coerceIn(0.05f, 0.98f)
            val px = x(hour); val py = h * (1f - a)
            if (first) { path.moveTo(px, py); first = false } else path.lineTo(px, py)
            hour += 0.25f
        }
        drawPath(path, Cyan, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
        // A dashed reference line.
        drawLine(Text2.copy(alpha = 0.5f), Offset(0f, h * 0.3f), Offset(w, h * 0.3f), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f)))
    }
    Row(Modifier.fillMaxWidth()) {
        listOf("06", "12", "18", "00", "06").forEachIndexed { i, t ->
            Text(t, fontFamily = Mono, fontSize = 10.sp, color = Text2, modifier = Modifier.weight(1f), textAlign = if (i == 4) TextAlign.End else TextAlign.Start)
        }
    }
    VSpace(4.dp)
    Text("Highest after waking and in the afternoon; lower as the hours awake add up. Shaded: night.", fontSize = 11.sp, color = Text2)
}

/** Phone and watch talk directly; nothing goes to a server. */
@Composable
private fun PrivacyArt() {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        PrivacyNode(Icons.Rounded.Smartphone, "Phone", Cyan)
        Icon(Icons.Rounded.SyncAlt, null, tint = Text2, modifier = Modifier.size(22.dp))
        PrivacyNode(Icons.Rounded.Watch, "Watch", Cyan)
        Box(Modifier.width(1.dp).height(40.dp).border(1.dp, Hairline))
        PrivacyNode(Icons.Rounded.CloudOff, "No cloud", Text2)
    }
}

@Composable
private fun PrivacyNode(icon: ImageVector, label: String, tint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(28.dp))
        VSpace(4.dp)
        Text(label, fontSize = 11.sp, color = Text2)
    }
}
