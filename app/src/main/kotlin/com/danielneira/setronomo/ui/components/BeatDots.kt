package com.danielneira.setronomo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.danielneira.setronomo.domain.Accent
import com.danielneira.setronomo.domain.Measure
import com.danielneira.setronomo.domain.accentAt
import com.danielneira.setronomo.domain.ticksPerBar
import com.danielneira.setronomo.ui.ink.Ink
import com.danielneira.setronomo.ui.strings.Strings

// Beat indicator (plan §9.2, §10 T20; R2, R3, R11). The marked dot comes from the bar position
// (`tickInBar`), never from the raw, ever-climbing beat index: that was the `0.1c` L4 defect.

/** One dot of the indicator: its one-based [position], R2's [accent] level and whether it sounds now. */
data class Dot(val position: Int, val accent: Accent, val marked: Boolean)

/** Zero-based bar position of the one-based session [beatIndex] (R11), wrapping every bar. */
fun tickInBar(measure: Measure, beatIndex: Int): Int =
    Math.floorMod(beatIndex - 1, ticksPerBar(measure))

/** The dots of [measure]; nothing is marked while stopped, otherwise the dot at the bar position. */
fun beatDots(measure: Measure, running: Boolean, beatIndex: Int): List<Dot> {
    val marked = if (running) tickInBar(measure, beatIndex) else -1
    return List(ticksPerBar(measure)) { tick ->
        Dot(position = tick + 1, accent = accentAt(measure, tick), marked = tick == marked)
    }
}

/** Accented dots are larger than plain ones, so 6/8's two accents read apart without colour. */
const val ACCENT_DOT_DP: Int = 20
const val PLAIN_DOT_DP: Int = 12

@Composable
fun BeatDots(measure: Measure, running: Boolean, beatIndex: Int, modifier: Modifier = Modifier) {
    val dots = beatDots(measure, running, beatIndex)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        dots.forEach { dot ->
            val size = if (dot.accent == Accent.ACCENT) ACCENT_DOT_DP else PLAIN_DOT_DP
            Box(
                Modifier
                    .size(size.dp)
                    .background(if (dot.marked) Color(0xFF3D3D3D) else Color.Transparent, CircleShape)
                    .background(Ink.muted.copy(alpha = if (dot.marked) 0f else 0.35f), CircleShape)
                    .semantics {
                        contentDescription =
                            Strings.BeatDots.beat(dot.position, dots.size, dot.accent, dot.marked)
                    },
            )
        }
    }
}
